package com.gak.user.service.user;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.gak.framework.exception.BusinessException;
import com.gak.user.config.AuthRecoveryProperties;
import com.gak.user.domain.user.PasswordResetChallenge;
import com.gak.user.enums.PasswordChallengeScene;
import com.gak.user.enums.PasswordChallengeStatus;
import com.gak.user.enums.RecoveryChannelType;
import com.gak.user.mapper.user.PasswordResetChallengeMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.stereotype.Service;

/** 管理挑战的发送预留、核验与作废。调用方在同一事务内先锁定用户。 */
@Service
public class PasswordRecoveryChallengeService {
    static final int CODE_LENGTH = 6;
    private static final int CODE_BOUND = 1_000_000;
    private static final int RETENTION_DAYS = 30;
    private final SecureRandom random = new SecureRandom();
    private final PasswordResetChallengeMapper challenges;
    private final AuthRecoveryProperties properties;

    public PasswordRecoveryChallengeService(PasswordResetChallengeMapper challenges, AuthRecoveryProperties properties) {
        this.challenges = challenges;
        this.properties = properties;
    }

    PasswordResetChallenge reserve(Long userId, PasswordChallengeScene scene, RecoveryChannelType type,
                                   String target, String ip) {
        challenges.lockMailQuota();
        LocalDateTime now = LocalDateTime.now();
        checkMailLimits(userId, ip, now);
        invalidatePending(userId, scene, type, now);
        challenges.deleteOlderThan(now.toLocalDate().minusDays(RETENTION_DAYS).atStartOfDay());
        PasswordResetChallenge challenge = create(userId, scene, type, ip, now);
        challenge.setTargetIdentifier(target);
        challenge.setExpiresAt(now.plusMinutes(properties.codeTtlMinutes()));
        challenge.setStatus(PasswordChallengeStatus.PENDING);
        challenges.insert(challenge);
        return challenge;
    }

    String generateCode() {
        return String.format(Locale.ROOT, "%06d", random.nextInt(CODE_BOUND));
    }

    boolean activate(Long id, String code) {
        // SMTP 完成前摘要为空，请求失败或绑定在此期间变化时不能核验该挑战。
        return challenges.update(null, pendingUpdate(id).set("code_hash", digest(id, code))
                .set("updated_at", LocalDateTime.now())) > 0;
    }

    void markSendFailed(Long id) {
        challenges.update(null, pendingUpdate(id).set("status", PasswordChallengeStatus.SEND_FAILED.name())
                .set("updated_at", LocalDateTime.now()));
    }

    PasswordResetChallenge verify(Long userId, PasswordChallengeScene scene, RecoveryChannelType type,
                                  String target, String code) {
        PasswordResetChallenge challenge = challenges.selectOne(new QueryWrapper<PasswordResetChallenge>()
                .eq("user_id", userId).eq("scene", scene.name()).eq("channel_type", type.name())
                .eq("status", PasswordChallengeStatus.PENDING.name())
                .orderByDesc("created_at", "id").last("LIMIT 1 FOR UPDATE"));
        LocalDateTime now = LocalDateTime.now();
        if (challenge == null || challenge.getCodeHash() == null || !now.isBefore(challenge.getExpiresAt())) {
            throw new RecoveryCodeInvalidException();
        }
        boolean digestMatches = MessageDigest.isEqual(digest(challenge.getId(), code).getBytes(StandardCharsets.US_ASCII),
                challenge.getCodeHash().getBytes(StandardCharsets.US_ASCII));
        if (!target.equals(challenge.getTargetIdentifier()) || !digestMatches) {
            recordFailure(challenge, now);
            throw new RecoveryCodeInvalidException();
        }
        return challenge;
    }

    void consume(PasswordResetChallenge challenge, LocalDateTime now) {
        challenges.update(null, pendingUpdate(challenge.getId()).set("status", PasswordChallengeStatus.USED.name())
                .set("code_hash", null).set("used_at", now).set("updated_at", now));
    }

    void invalidatePending(Long userId, PasswordChallengeScene scene, RecoveryChannelType type, LocalDateTime now) {
        challenges.invalidatePending(userId, scene == null ? null : scene.name(), type == null ? null : type.name(), now);
    }

    Long recordAdminAssist(Long userId, String ip, String note, LocalDateTime now) {
        long cooldown = Duration.ofMinutes(properties.adminAssistCooldownMinutes()).toSeconds();
        if (challenges.exists(new QueryWrapper<PasswordResetChallenge>().eq("user_id", userId)
                .eq("scene", PasswordChallengeScene.ADMIN_ASSIST.name()).gt("created_at", now.minusSeconds(cooldown)))) {
            throw new BusinessException("RECOVERY_COOLDOWN_ACTIVE", "申请过于频繁，请 " + cooldown / 60 + " 分钟后再试");
        }
        PasswordResetChallenge challenge = create(userId, PasswordChallengeScene.ADMIN_ASSIST, null, ip, now);
        challenge.setContactNote(note);
        challenge.setExpiresAt(now.plusSeconds(cooldown));
        challenge.setStatus(PasswordChallengeStatus.NOTIFIED);
        challenges.insert(challenge);
        challenges.deleteOlderThan(now.toLocalDate().minusDays(RETENTION_DAYS).atStartOfDay());
        return challenge.getId();
    }

    private void checkMailLimits(Long userId, String ip, LocalDateTime now) {
        int cooldown = properties.sendCooldownSeconds();
        if (challenges.exists(mailSince(now.minusSeconds(cooldown)).eq("user_id", userId))) {
            throw new BusinessException("RECOVERY_COOLDOWN_ACTIVE", "发送过于频繁，请 " + cooldown + " 秒后再试");
        }
        LocalDateTime dayStart = now.toLocalDate().atStartOfDay();
        if (challenges.selectCount(mailSince(dayStart).eq("user_id", userId)) >= properties.dailyUserLimit()
                || challenges.selectCount(mailSince(dayStart).eq("request_ip", ip)) >= properties.dailyIpLimit()
                || challenges.selectCount(mailSince(dayStart)) >= properties.dailyGlobalLimit()) {
            throw new BusinessException("RECOVERY_QUOTA_EXCEEDED", "今日验证码发送次数已达上限，请明日再试或联系管理员");
        }
    }

    private QueryWrapper<PasswordResetChallenge> mailSince(LocalDateTime since) {
        return new QueryWrapper<PasswordResetChallenge>().eq("channel_type", RecoveryChannelType.EMAIL.name())
                .ge("created_at", since);
    }

    private void recordFailure(PasswordResetChallenge challenge, LocalDateTime now) {
        int failures = challenge.getVerifyFailCount() + 1;
        UpdateWrapper<PasswordResetChallenge> update = pendingUpdate(challenge.getId())
                .set("verify_fail_count", failures).set("updated_at", now);
        if (failures >= properties.maxVerifyAttempts()) {
            update.set("status", PasswordChallengeStatus.EXHAUSTED.name()).set("code_hash", null);
        }
        challenges.update(null, update);
    }

    private UpdateWrapper<PasswordResetChallenge> pendingUpdate(Long id) {
        return new UpdateWrapper<PasswordResetChallenge>().eq("id", id).eq("status", PasswordChallengeStatus.PENDING.name());
    }

    private PasswordResetChallenge create(Long userId, PasswordChallengeScene scene, RecoveryChannelType type,
                                          String ip, LocalDateTime now) {
        PasswordResetChallenge challenge = new PasswordResetChallenge();
        challenge.setUserId(userId);
        challenge.setScene(scene);
        challenge.setChannelType(type);
        challenge.setVerifyFailCount(0);
        challenge.setRequestIp(ip);
        challenge.setCreatedAt(now);
        challenge.setUpdatedAt(now);
        return challenge;
    }

    private String digest(Long id, String code) {
        try {
            byte[] value = (id + ":" + code).getBytes(StandardCharsets.US_ASCII);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }
}
