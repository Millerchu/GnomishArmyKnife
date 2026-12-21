package com.gak.user.channel;

import com.gak.framework.exception.BusinessException;
import com.gak.user.config.AuthRecoveryProperties;
import com.gak.user.enums.PasswordChallengeScene;
import com.gak.user.enums.RecoveryChannelType;
import jakarta.mail.internet.InternetAddress;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** 使用已配置的发件账号投递纯文本验证码邮件。 */
@Component
@EnableConfigurationProperties({AuthRecoveryProperties.class, MailProperties.class})
public class EmailSmtpVerificationSender implements VerificationChannelSender {
    private static final Logger LOG = LoggerFactory.getLogger(EmailSmtpVerificationSender.class);
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties mail;
    private final AuthRecoveryProperties recovery;

    public EmailSmtpVerificationSender(ObjectProvider<JavaMailSender> mailSender, MailProperties mail,
                                       AuthRecoveryProperties recovery) {
        this.mailSender = mailSender;
        this.mail = mail;
        this.recovery = recovery;
    }

    @Override
    public RecoveryChannelType channelType() {
        return RecoveryChannelType.EMAIL;
    }

    @Override
    public boolean isEnabled() {
        return recovery.mailEnabled() && StringUtils.hasText(mail.getUsername())
                && StringUtils.hasText(mail.getPassword()) && mailSender.getIfAvailable() != null;
    }

    @Override
    public void sendVerificationCode(SendVerificationCodeCommand command) {
        String operation = command.scene() == PasswordChallengeScene.BIND_VERIFY ? "绑定安全邮箱" : "重置登录密码";
        String subject = "【%s】验证码 %s（%s，%d分钟内有效）"
                .formatted(recovery.mailFromName(), command.code(), operation, command.ttlMinutes());
        String body = """
                账号：%s
                操作：%s
                验证码：%s
                有效期：%d 分钟
                请求时间：%s

                如非本人操作请忽略本邮件，你的账号密码不会被更改。
                """.formatted(command.username(), operation, command.code(), command.ttlMinutes(),
                TIME_FORMAT.format(command.requestedAt()));
        try {
            mailSender.getObject().send(message -> {
                String encoding = StandardCharsets.UTF_8.name();
                message.setFrom(new InternetAddress(mail.getUsername(), recovery.mailFromName(), encoding));
                message.setRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(command.targetIdentifier(), true));
                message.setSubject(subject, encoding);
                message.setText(body, encoding);
            });
        } catch (MailException exception) {
            // 邮件异常可能包含投递地址或服务商响应，只记录异常类型。
            LOG.warn("安全验证码邮件发送失败，类型={}", exception.getClass().getSimpleName());
            throw new BusinessException("RECOVERY_CHANNEL_SEND_FAILED", "验证码邮件发送失败，请稍后重试或向管理员申请重置");
        }
    }
}
