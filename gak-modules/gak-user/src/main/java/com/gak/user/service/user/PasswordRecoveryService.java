package com.gak.user.service.user;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.gak.framework.exception.BusinessException;
import com.gak.framework.message.MessageAudience;
import com.gak.framework.message.MessageCategory;
import com.gak.framework.message.MessagePriority;
import com.gak.framework.message.MessagePublisher;
import com.gak.framework.message.MessageTarget;
import com.gak.framework.message.PublishMessageCommand;
import com.gak.framework.security.AttemptLimiter;
import com.gak.user.channel.SendVerificationCodeCommand;
import com.gak.user.channel.VerificationChannelSender;
import com.gak.user.config.AuthRecoveryProperties;
import com.gak.user.constant.UserSecurityConstants;
import com.gak.user.domain.user.PasswordResetChallenge;
import com.gak.user.domain.user.User;
import com.gak.user.domain.user.UserRecoveryBinding;
import com.gak.user.dto.user.AdminAssistPasswordResetRequest;
import com.gak.user.dto.user.ConfirmPasswordResetRequest;
import com.gak.user.dto.user.SendPasswordResetCodeRequest;
import com.gak.user.dto.user.SendRecoveryBindingCodeRequest;
import com.gak.user.dto.user.VerifyRecoveryBindingRequest;
import com.gak.user.enums.PasswordChallengeScene;
import com.gak.user.enums.PasswordResetNextStep;
import com.gak.user.enums.RecoveryChannelType;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.mapper.user.UserRecoveryBindingMapper;
import com.gak.user.vo.user.PasswordResetCapabilitiesVO;
import com.gak.user.vo.user.PasswordResetSendResultVO;
import com.gak.user.vo.user.RecoveryBindingItemVO;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.locks.LockSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** 自助绑定、安全找回与站内申请。 */
@Service
public class PasswordRecoveryService {
    private static final Logger LOG = LoggerFactory.getLogger(PasswordRecoveryService.class);
    private static final String MESSAGE_SOURCE = "AUTH_PASSWORD_RESET";
    private static final int BCRYPT_MAX_BYTES = 72;
    private static final Duration PUBLIC_ATTEMPT_WINDOW = Duration.ofMinutes(10);
    private static final long ASSIST_MIN_RESPONSE_NANOS = Duration.ofMillis(150).toNanos();
    private static final PasswordResetSendResultVO ASSIST_AVAILABLE = new PasswordResetSendResultVO(
            PasswordResetNextStep.ADMIN_ASSIST_AVAILABLE, null, null, 0, 0,
            "当前无法通过安全邮箱发送验证码，可向系统管理员发送站内重置申请");
    private static final PasswordResetSendResultVO ADMIN_NOTIFIED = new PasswordResetSendResultVO(
            PasswordResetNextStep.ADMIN_NOTIFIED, null, null, 0, 0,
            "已向系统管理员发送站内密码重置申请，请联系管理员获取临时密码后登录修改");

    private final AttemptLimiter sendByAddress = new AttemptLimiter(10, PUBLIC_ATTEMPT_WINDOW);
    private final AttemptLimiter verifyByAddress = new AttemptLimiter(30, PUBLIC_ATTEMPT_WINDOW);
    private final AttemptLimiter verifyByAccount = new AttemptLimiter(15, PUBLIC_ATTEMPT_WINDOW);

    private final UserMapper users;
    private final UserRecoveryBindingMapper bindings;
    private final PasswordRecoveryChallengeService challenges;
    private final LoginCaptchaService captcha;
    private final PasswordCryptoService crypto;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final List<VerificationChannelSender> senders;
    private final AuthRecoveryProperties properties;
    private final ObjectProvider<MessagePublisher> publisher;
    private final TransactionTemplate transaction;

    public PasswordRecoveryService(UserMapper users, UserRecoveryBindingMapper bindings,
                                   PasswordRecoveryChallengeService challenges, LoginCaptchaService captcha,
                                   PasswordCryptoService crypto, PasswordEncoder encoder, TokenService tokens,
                                   List<VerificationChannelSender> senders, AuthRecoveryProperties properties,
                                   ObjectProvider<MessagePublisher> publisher, PlatformTransactionManager transactions) {
        this.users = users;
        this.bindings = bindings;
        this.challenges = challenges;
        this.captcha = captcha;
        this.crypto = crypto;
        this.encoder = encoder;
        this.tokens = tokens;
        this.senders = senders;
        this.properties = properties;
        this.publisher = publisher;
        this.transaction = new TransactionTemplate(transactions);
    }

    public PasswordResetCapabilitiesVO capabilities() {
        return new PasswordResetCapabilitiesVO(senders.stream().filter(VerificationChannelSender::isEnabled)
                .map(VerificationChannelSender::channelType).toList(), publisher.getIfAvailable() != null,
                PasswordRecoveryChallengeService.CODE_LENGTH, properties.sendCooldownSeconds());
    }

    public List<RecoveryBindingItemVO> listBindings(Long userId) {
        User user = requireEnabled(users.selectById(userId));
        return senders.stream().map(sender -> describeBinding(user, sender.channelType(), sender.isEnabled())).toList();
    }

    public PasswordResetSendResultVO sendBindingCode(Long userId, SendRecoveryBindingCodeRequest request, String ip) {
        RecoveryChannelType type = resolveChannel(request.channelType());
        VerificationChannelSender sender = requireSender(type);
        String target = UserValidationSupport.normalizeEmail(request.targetIdentifier());
        PasswordResetChallenge challenge = transaction.execute(status -> {
            requireEnabled(lockUser(userId));
            requireAvailableTarget(userId, type, target);
            return challenges.reserve(userId, PasswordChallengeScene.BIND_VERIFY, type, target, ip);
        });
        return send(challenge, sender);
    }

    @Transactional(noRollbackFor = RecoveryCodeInvalidException.class)
    public RecoveryBindingItemVO verifyBinding(Long userId, VerifyRecoveryBindingRequest request) {
        RecoveryChannelType type = resolveChannel(request.channelType());
        VerificationChannelSender sender = requireSender(type);
        String target = UserValidationSupport.normalizeEmail(request.targetIdentifier());
        requireEnabled(lockUser(userId));
        PasswordResetChallenge challenge = challenges.verify(userId, PasswordChallengeScene.BIND_VERIFY, type, target,
                request.verificationCode());
        LocalDateTime now = LocalDateTime.now();
        try {
            bindings.upsertVerified(IdWorker.getId(), userId, type.name(), target, now);
        } catch (DuplicateKeyException exception) {
            throw targetAlreadyBound();
        }
        users.updateEmail(userId, target, now);
        challenges.consume(challenge, now);
        challenges.invalidatePending(userId, PasswordChallengeScene.PASSWORD_RESET, type, now);
        return new RecoveryBindingItemVO(type, sender.isEnabled(), true, true, mask(target), now);
    }

    public PasswordResetSendResultVO sendResetCode(SendPasswordResetCodeRequest request, HttpSession session, String ip) {
        verifyCaptcha(session, request.captcha(), ip);
        RecoveryChannelType type = resolveChannel(request.channelType());
        VerificationChannelSender sender = getSender(type);
        if (sender == null || !sender.isEnabled()) {
            return ASSIST_AVAILABLE;
        }
        PasswordResetChallenge challenge = transaction.execute(status -> {
            User user = lockByUsername(request.username());
            UserRecoveryBinding binding = isEnabled(user) ? verifiedBinding(user, type) : null;
            return binding == null ? null : challenges.reserve(user.getId(), PasswordChallengeScene.PASSWORD_RESET,
                    type, binding.getTargetIdentifier(), ip);
        });
        return challenge == null ? ASSIST_AVAILABLE : send(challenge, sender);
    }

    @Transactional(noRollbackFor = RecoveryCodeInvalidException.class)
    public void confirmReset(ConfirmPasswordResetRequest request, String ip) {
        verifyByAddress.acquire(ip);
        verifyByAccount.acquire(request.username().trim().toLowerCase(Locale.ROOT));
        RecoveryChannelType type = resolveChannel(request.channelType());
        User user = lockByUsername(request.username());
        UserRecoveryBinding binding = isEnabled(user) ? verifiedBinding(user, type) : null;
        if (binding == null) {
            throw new RecoveryCodeInvalidException();
        }
        PasswordResetChallenge challenge = challenges.verify(user.getId(), PasswordChallengeScene.PASSWORD_RESET, type,
                binding.getTargetIdentifier(), request.verificationCode());
        String password = crypto.decrypt(request.encryptedNewPassword());
        UserValidationSupport.validatePasswordLength(password);
        if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException("PASSWORD_TOO_LONG", "密码不能超过 72 个 UTF-8 字节");
        }
        completeReset(user, challenge, password);
    }

    private void completeReset(User user, PasswordResetChallenge challenge, String password) {
        LocalDateTime now = LocalDateTime.now();
        User updated = new User();
        updated.setId(user.getId());
        updated.setPasswordHash(encoder.encode(password));
        updated.setForceChangePassword(false);
        updated.setUpdatedAt(now);
        users.updateById(updated);
        challenges.consume(challenge, now);
        challenges.invalidatePending(user.getId(), null, null, now);
        // 先注册令牌吊销，避免消息模块的提交后推送唤醒仍可访问接口的旧会话。
        UserTokenRevocation.schedule(tokens, user.getId());
        MessagePublisher messagePublisher = publisher.getIfAvailable();
        if (messagePublisher != null) {
            messagePublisher.publish(new PublishMessageCommand(MESSAGE_SOURCE, "RESET:" + challenge.getId(), null,
                    MessageAudience.USERS, List.of(user.getId()), MessageCategory.SECURITY, MessagePriority.IMPORTANT,
                    "登录密码已重置", "你的账号已通过安全邮箱重置登录密码。如非本人操作，请联系系统管理员。", MessageTarget.HOME));
        }
    }

    public PasswordResetSendResultVO requestAdminAssist(AdminAssistPasswordResetRequest request, HttpSession session,
                                                         String ip) {
        verifyCaptcha(session, request.captcha(), ip);
        MessagePublisher messagePublisher = publisher.getIfAvailable();
        if (messagePublisher == null) {
            throw new BusinessException("ADMIN_ASSIST_UNAVAILABLE", "当前无法发送站内申请，请联系系统管理员");
        }
        long started = System.nanoTime();
        transaction.executeWithoutResult(status -> {
            User applicant = lockByUsername(request.username());
            if (isEnabled(applicant)) {
                notifyAdmins(applicant, cleanNote(request.contactNote()), ip, messagePublisher);
            }
        });
        // 对有效和无效账号使用相同回执及响应时间下限，避免随机账号触发站内消息。
        long remaining = ASSIST_MIN_RESPONSE_NANOS - (System.nanoTime() - started);
        if (remaining > 0) {
            LockSupport.parkNanos(remaining);
        }
        return ADMIN_NOTIFIED;
    }

    private void notifyAdmins(User applicant, String note, String ip, MessagePublisher messagePublisher) {
        List<Long> recipients = users.selectList(new QueryWrapper<User>().select("id")
                        .eq("role_code", UserSecurityConstants.ADMIN_ROLE_CODE)
                        .eq("status", UserSecurityConstants.ENABLED_STATUS).eq("enabled", true)
                        .ne("id", applicant.getId()).orderByAsc("id"))
                .stream().map(User::getId).toList();
        if (recipients.isEmpty()) {
            LOG.warn("密码重置申请无可用管理员，申请账号 ID={}", applicant.getId());
            if (UserSecurityConstants.ADMIN_ROLE_CODE.equalsIgnoreCase(applicant.getRoleCode())) {
                throw new BusinessException("ADMIN_SELF_ASSIST_UNAVAILABLE",
                        "系统中无其他管理员可处理申请。请通过已验证的安全邮箱找回，或通过 NAS 运维方式重置密码");
            }
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        Long challengeId = challenges.recordAdminAssist(applicant.getId(), ip, note, now);
        String displayName = displayName(applicant);
        String title = "密码重置申请：" + displayName + " (@" + applicant.getUsername() + ")";
        if (title.length() > 120) {
            title = "密码重置申请：@" + applicant.getUsername();
        }
        String body = """
                申请账号：%s
                显示名：%s
                申请时间：%s
                来源 IP：%s
                备注：%s

                请核实本人身份后，前往【用户管理】为该账号执行【重置密码】并勾选【下次登录强制修改密码】。
                """.formatted(applicant.getUsername(), displayName, now, ip, note == null ? "无" : note);
        messagePublisher.publish(new PublishMessageCommand(MESSAGE_SOURCE, "ADMIN_ASSIST:" + challengeId,
                applicant.getId(), MessageAudience.USERS, recipients, MessageCategory.SECURITY, MessagePriority.IMPORTANT,
                title, body, MessageTarget.HOME));
    }

    private PasswordResetSendResultVO send(PasswordResetChallenge challenge, VerificationChannelSender sender) {
        String code = challenges.generateCode();
        User user = requireEnabled(users.selectById(challenge.getUserId()));
        try {
            sender.sendVerificationCode(new SendVerificationCodeCommand(challenge.getTargetIdentifier(), user.getUsername(),
                    code, challenge.getScene(), properties.codeTtlMinutes(), challenge.getCreatedAt()));
        } catch (BusinessException exception) {
            challenges.markSendFailed(challenge.getId());
            throw exception;
        }
        if (!challenges.activate(challenge.getId(), code)) {
            throw new RecoveryCodeInvalidException();
        }
        return new PasswordResetSendResultVO(PasswordResetNextStep.VERIFY_CODE, challenge.getChannelType(),
                mask(challenge.getTargetIdentifier()), properties.sendCooldownSeconds(),
                Math.max(0, Duration.between(LocalDateTime.now(), challenge.getExpiresAt()).toSeconds()),
                "验证码已发送至安全邮箱");
    }

    private RecoveryBindingItemVO describeBinding(User user, RecoveryChannelType type, boolean enabled) {
        UserRecoveryBinding binding = verifiedBinding(user, type);
        String target = binding == null ? UserValidationSupport.normalizeEmail(user.getEmail()) : binding.getTargetIdentifier();
        return new RecoveryBindingItemVO(type, enabled, target != null, binding != null,
                mask(target), binding == null ? null : binding.getVerifiedAt());
    }

    private UserRecoveryBinding verifiedBinding(User user, RecoveryChannelType type) {
        UserRecoveryBinding binding = bindings.selectOne(new QueryWrapper<UserRecoveryBinding>()
                .eq("user_id", user.getId()).eq("channel_type", type.name()).eq("verified", true));
        // 资料邮箱变动由事务同步撤销；额外拒绝历史或手工修改产生的不一致数据。
        return binding != null && (type != RecoveryChannelType.EMAIL
                || Objects.equals(binding.getTargetIdentifier(), UserValidationSupport.normalizeEmail(user.getEmail()))) ? binding : null;
    }

    private void requireAvailableTarget(Long userId, RecoveryChannelType type, String target) {
        if (bindings.exists(new QueryWrapper<UserRecoveryBinding>().ne("user_id", userId)
                .eq("channel_type", type.name()).eq("verified", true).apply("LOWER(target_identifier) = {0}", target))) {
            throw targetAlreadyBound();
        }
    }

    private BusinessException targetAlreadyBound() {
        return new BusinessException("RECOVERY_TARGET_ALREADY_BOUND", "该邮箱已被其他账号绑定验证");
    }

    private RecoveryChannelType resolveChannel(RecoveryChannelType type) {
        return type == null ? RecoveryChannelType.EMAIL : type;
    }

    private VerificationChannelSender requireSender(RecoveryChannelType type) {
        VerificationChannelSender sender = getSender(type);
        if (sender == null || !sender.isEnabled()) {
            throw new BusinessException("RECOVERY_CHANNEL_DISABLED", "当前未启用该找回方式，请向管理员申请重置");
        }
        return sender;
    }

    private VerificationChannelSender getSender(RecoveryChannelType type) {
        return senders.stream().filter(candidate -> candidate.channelType() == type).findFirst().orElse(null);
    }

    private void verifyCaptcha(HttpSession session, String answer, String ip) {
        sendByAddress.acquire(ip);
        captcha.verify(session, answer);
    }

    private User lockByUsername(String username) {
        return users.selectOne(new QueryWrapper<User>().eq("username", username.trim()).last("FOR UPDATE"));
    }

    private User lockUser(Long userId) {
        return users.selectOne(new QueryWrapper<User>().eq("id", userId).last("FOR UPDATE"));
    }

    private User requireEnabled(User user) {
        if (!isEnabled(user)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户已失效，请重新登录");
        }
        return user;
    }

    private boolean isEnabled(User user) {
        return user != null && Boolean.TRUE.equals(user.getEnabled())
                && UserSecurityConstants.ENABLED_STATUS.equalsIgnoreCase(user.getStatus());
    }

    private String displayName(User user) {
        String name = UserValidationSupport.trimToNull(user.getDisplayName());
        return name == null ? user.getUsername() : name;
    }

    private String cleanNote(String note) {
        return note == null ? null : UserValidationSupport.trimToNull(note.replaceAll("[\\p{Cc}\\p{Cf}]", " "));
    }

    private String mask(String target) {
        if (target == null) {
            return null;
        }
        int at = target.lastIndexOf('@');
        if (at <= 0) {
            return "***";
        }
        int firstCharacterEnd = target.offsetByCodePoints(0, 1);
        return target.substring(0, firstCharacterEnd) + "***" + target.substring(at);
    }
}
