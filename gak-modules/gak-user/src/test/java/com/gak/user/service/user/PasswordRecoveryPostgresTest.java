package com.gak.user.service.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.gak.framework.dictionary.DataDictionaryUsageSupport;
import com.gak.framework.exception.BusinessException;
import com.gak.framework.message.MessageCategory;
import com.gak.framework.message.MessagePriority;
import com.gak.framework.message.MessagePublisher;
import com.gak.framework.message.PublishMessageCommand;
import com.gak.user.channel.EmailSmtpVerificationSender;
import com.gak.user.config.AuthRecoveryProperties;
import com.gak.user.dto.user.AdminAssistPasswordResetRequest;
import com.gak.user.dto.user.ConfirmPasswordResetRequest;
import com.gak.user.dto.user.SendPasswordResetCodeRequest;
import com.gak.user.dto.user.SendRecoveryBindingCodeRequest;
import com.gak.user.dto.user.UpdateMyProfileRequest;
import com.gak.user.dto.user.VerifyRecoveryBindingRequest;
import com.gak.user.enums.PasswordResetNextStep;
import com.gak.user.mapper.user.PasswordResetChallengeMapper;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.mapper.user.UserRecoveryBindingMapper;
import com.gak.user.vo.user.PasswordResetSendResultVO;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.autoconfigure.mail.MailProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 在专用 PostgreSQL 库的随机 schema 验证真实行锁、回滚、迁移和会话吊销。 */
@EnabledIfEnvironmentVariable(named = "GAK_RECOVERY_TEST_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:55497/gak_recovery_test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PasswordRecoveryPostgresTest {
    private static final String IP = "192.0.2.18";
    private static final String EMAIL = "admin@example.com";
    private static final Pattern MAIL_CODE = Pattern.compile("验证码 ([0-9]{6})");

    private final String schema = "recovery_test_" + UUID.randomUUID().toString().replace("-", "");
    private final AtomicReference<MimeMessage> lastMail = new AtomicReference<>();
    private JdbcTemplate owner;
    private JdbcTemplate jdbc;
    private DataSourceTransactionManager transactions;
    private UserMapper users;
    private UserRecoveryBindingMapper bindings;
    private PasswordResetChallengeMapper challengeMapper;
    private PasswordRecoveryService recovery;
    private LoginCaptchaService captcha;
    private PasswordCryptoService crypto;
    private SystemUserService profile;
    private JavaMailSender mail;
    private MessagePublisher publisher;
    private TokenService tokens;
    private BCryptPasswordEncoder encoder;

    @BeforeAll
    void initializeSchema() throws Exception {
        String url = System.getenv("GAK_RECOVERY_TEST_URL");
        String username = System.getenv().getOrDefault("GAK_RECOVERY_TEST_USER", "gak_recovery_test");
        owner = new JdbcTemplate(new DriverManagerDataSource(url, username, ""));
        owner.execute("CREATE SCHEMA " + schema);
        var source = new DriverManagerDataSource(url + "?currentSchema=" + schema, username, "");
        jdbc = new JdbcTemplate(source);
        String schemaSql = Files.readString(Path.of("../../gak-start/src/main/resources/schema.sql"));
        jdbc.execute(schemaSql.substring(0, schemaSql.indexOf(';') + 1));
        String migration = Files.readString(Path.of("../../docs/sql/20261221-password-reset-recovery.sql"));
        jdbc.execute(migration);
        jdbc.execute(migration);
        var configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.addMapper(UserMapper.class);
        configuration.addMapper(UserRecoveryBindingMapper.class);
        configuration.addMapper(PasswordResetChallengeMapper.class);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setConfiguration(configuration);
        var session = new SqlSessionTemplate(factory.getObject());
        users = session.getMapper(UserMapper.class);
        bindings = session.getMapper(UserRecoveryBindingMapper.class);
        challengeMapper = session.getMapper(PasswordResetChallengeMapper.class);
        transactions = new DataSourceTransactionManager(source);
    }

    @AfterAll
    void removeSchema() {
        if (owner != null) owner.execute("DROP SCHEMA " + schema + " CASCADE");
    }

    @BeforeEach
    void resetFixtures() {
        jdbc.execute("TRUNCATE gak_user, gak_user_recovery_binding, gak_password_reset_challenge");
        jdbc.execute("""
                INSERT INTO gak_user(id,username,password_hash,display_name,role_code,created_at,updated_at)
                VALUES (1,'admin','old-hash','管理员','ADMIN',now(),now()),
                       (2,'helper','old-hash','协助管理员','ADMIN',now(),now()),
                       (3,'member','old-hash','普通用户','USER',now(),now())
                """);
        initializeServices(true, 30);
    }

    private void initializeServices(boolean enabled, int dailyGlobalLimit) {
        var settings = new AuthRecoveryProperties(enabled, "侏儒军刀", 5, 5, 60, 30, 5, 20, dailyGlobalLimit);
        var beans = new DefaultListableBeanFactory();
        mail = mock(JavaMailSender.class);
        doAnswer(invocation -> {
            MimeMessage email = new MimeMessage(Session.getInstance(new Properties()));
            invocation.<MimeMessagePreparator>getArgument(0).prepare(email);
            lastMail.set(email);
            return null;
        }).when(mail).send(any(MimeMessagePreparator.class));
        publisher = mock(MessagePublisher.class);
        beans.registerSingleton("mail", mail);
        beans.registerSingleton("publisher", publisher);
        var mailSettings = new MailProperties();
        mailSettings.setUsername("mailer@example.com");
        mailSettings.setPassword("test-authorization");
        var sender = new EmailSmtpVerificationSender(beans.getBeanProvider(JavaMailSender.class), mailSettings, settings);
        var challenges = new PasswordRecoveryChallengeService(challengeMapper, settings);
        captcha = new LoginCaptchaService();
        crypto = new PasswordCryptoService();
        tokens = new TokenService();
        encoder = new BCryptPasswordEncoder();
        recovery = transactional(new PasswordRecoveryService(users, bindings, challenges, captcha, crypto, encoder, tokens,
                List.of(sender), settings, beans.getBeanProvider(MessagePublisher.class), transactions), PasswordRecoveryService.class);
        profile = transactional(new SystemUserService(users, encoder, mock(DataDictionaryUsageSupport.class), tokens,
                bindings, challenges), SystemUserService.class);
        lastMail.set(null);
    }

    private <T> T transactional(T service, Class<T> type) {
        var proxy = new ProxyFactory(service);
        proxy.setProxyTargetClass(true);
        var interceptor = new TransactionInterceptor();
        interceptor.setTransactionManager(transactions);
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxy.addAdvice(interceptor);
        return type.cast(proxy.getProxy());
    }

    @Test
    void adminCanBindResetAndRevokeAllSessionsAfterCommit() throws Exception {
        bindAdmin();
        jdbc.update("UPDATE gak_user SET force_change_password = true WHERE id = 1");
        var firstSession = tokenRequest(tokens.issueToken(1L));
        var secondSession = tokenRequest(tokens.issueToken(1L, true));
        var result = sendReset("admin");
        assertEquals(PasswordResetNextStep.VERIFY_CODE, result.nextStep());
        assertEquals("a***@example.com", result.maskedTarget());
        String code = currentMailCode();
        var confirm = new ConfirmPasswordResetRequest("admin", null, code, encrypt("updated-password"));
        assertEquals("PASSWORD_DECRYPT_FAILED", assertThrows(BusinessException.class,
                () -> recovery.confirmReset(new ConfirmPasswordResetRequest("admin", null, code, "invalid"), IP)).getCode());
        recovery.confirmReset(confirm, IP);
        assertTrue(encoder.matches("updated-password", users.selectById(1L).getPasswordHash()));
        assertFalse(users.selectById(1L).getForceChangePassword());
        assertThrows(ResponseStatusException.class, () -> tokens.requireCurrentUserId(firstSession));
        assertThrows(ResponseStatusException.class, () -> tokens.requirePasswordChangeUserId(secondSession));
        assertThrows(RecoveryCodeInvalidException.class, () -> recovery.confirmReset(confirm, IP));
        assertEquals("USED", latestResetStatus());
        var message = ArgumentCaptor.forClass(PublishMessageCommand.class);
        verify(publisher).publish(message.capture());
        assertEquals(MessageCategory.SECURITY, message.getValue().category());
        assertEquals(List.of(1L), message.getValue().userIds());
    }

    @Test
    void auditFailureRollsBackResetAndLeavesOldTokenUsable() throws Exception {
        bindAdmin();
        sendReset("admin");
        var oldSession = tokenRequest(tokens.issueToken(1L));
        var request = new ConfirmPasswordResetRequest("admin", null, currentMailCode(), encrypt("updated-password"));
        when(publisher.publish(any())).thenThrow(new IllegalStateException("synthetic write failure")).thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> recovery.confirmReset(request, IP));
        assertEquals("old-hash", users.selectById(1L).getPasswordHash());
        assertEquals("PENDING", latestResetStatus());
        assertEquals(1L, tokens.requireCurrentUserId(oldSession));

        recovery.confirmReset(request, IP);
        assertEquals("USED", latestResetStatus());
        assertThrows(ResponseStatusException.class, () -> tokens.requireCurrentUserId(oldSession));
    }

    @Test
    void verifiedTargetCannotBeBoundByAnotherAccount() throws Exception {
        bindAdmin();
        assertEquals("RECOVERY_TARGET_ALREADY_BOUND", assertThrows(BusinessException.class,
                () -> recovery.sendBindingCode(2L, new SendRecoveryBindingCodeRequest(null, "ADMIN@EXAMPLE.COM"), IP)).getCode());
        verify(mail, times(1)).send(any(MimeMessagePreparator.class));
    }

    @Test
    void fiveIncorrectCodesCommitAndExhaustChallenge() throws Exception {
        bindAdmin();
        sendReset("admin");
        String correct = currentMailCode();
        String wrong = correct.equals("000000") ? "111111" : "000000";
        String encrypted = encrypt("updated-password");
        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThrows(RecoveryCodeInvalidException.class,
                    () -> recovery.confirmReset(new ConfirmPasswordResetRequest("admin", null, wrong, encrypted), IP));
            assertEquals(attempt, jdbc.queryForObject("""
                    SELECT verify_fail_count FROM gak_password_reset_challenge WHERE scene = 'PASSWORD_RESET'
                    """, Integer.class));
        }
        assertEquals("EXHAUSTED", latestResetStatus());
        assertThrows(RecoveryCodeInvalidException.class,
                () -> recovery.confirmReset(new ConfirmPasswordResetRequest("admin", null, correct, encrypted), IP));
        assertEquals("old-hash", users.selectById(1L).getPasswordHash());
        verifyNoInteractions(publisher);
    }

    @Test
    void changingOrClearingProfileEmailRevokesVerifiedBindingAndPendingReset() throws Exception {
        bindAdmin();
        sendReset("admin");
        String code = currentMailCode();
        var request = new UpdateMyProfileRequest();
        request.setEmail("another@example.com");
        profile.updateMyProfile(1L, request);
        assertFalse(recovery.listBindings(1L).getFirst().verified());
        assertEquals("EXHAUSTED", latestResetStatus());
        assertThrows(RecoveryCodeInvalidException.class, () -> recovery.confirmReset(
                new ConfirmPasswordResetRequest("admin", null, code, encrypt("updated-password")), IP));
        assertEquals(PasswordResetNextStep.ADMIN_ASSIST_AVAILABLE, sendReset("admin").nextStep());
        request.setEmail("");
        profile.updateMyProfile(1L, request);
        assertNull(users.selectById(1L).getEmail());
        assertFalse(recovery.listBindings(1L).getFirst().bound());
    }

    @Test
    void assistExcludesApplicantAndDoesNotNotifyForUnknownOrDisabledAccounts() {
        initializeServices(false, 30);
        assertTrue(recovery.capabilities().enabledChannels().isEmpty());
        assertEquals(PasswordResetNextStep.ADMIN_ASSIST_AVAILABLE, sendReset("member").nextStep());
        jdbc.update("UPDATE gak_user SET enabled = false, status = 'DISABLED' WHERE id = 3");
        var unknown = requestAssist("missing", null);
        assertEquals(unknown, requestAssist("member", null));
        verifyNoInteractions(publisher);
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM gak_password_reset_challenge", Integer.class));
        assertEquals(unknown, requestAssist("admin", "联系\n本人"));
        var message = ArgumentCaptor.forClass(PublishMessageCommand.class);
        verify(publisher).publish(message.capture());
        assertEquals(MessagePriority.IMPORTANT, message.getValue().priority());
        assertEquals(List.of(2L), message.getValue().userIds());
        assertTrue(message.getValue().idempotencyKey().matches("ADMIN_ASSIST:[0-9]+"));
        assertTrue(message.getValue().body().contains("联系 本人"));
        assertEquals("RECOVERY_COOLDOWN_ACTIVE",
                assertThrows(BusinessException.class, () -> requestAssist("admin", null)).getCode());
        jdbc.update("UPDATE gak_user SET enabled = false, status = 'DISABLED' WHERE id = 2");
        assertEquals("ADMIN_SELF_ASSIST_UNAVAILABLE",
                assertThrows(BusinessException.class, () -> requestAssist("admin", null)).getCode());
    }

    @Test
    void failedSmtpReservesQuotaAndCannotCreateUsableChallenge() {
        doThrow(new MailSendException("synthetic rejection")).when(mail).send(any(MimeMessagePreparator.class));
        assertEquals("RECOVERY_CHANNEL_SEND_FAILED", assertThrows(BusinessException.class,
                () -> recovery.sendBindingCode(1L, new SendRecoveryBindingCodeRequest(null, EMAIL), IP)).getCode());
        assertEquals("SEND_FAILED", jdbc.queryForObject("SELECT status FROM gak_password_reset_challenge", String.class));
        assertNull(jdbc.queryForObject("SELECT code_hash FROM gak_password_reset_challenge", String.class));
        assertEquals("RECOVERY_COOLDOWN_ACTIVE", assertThrows(BusinessException.class,
                () -> recovery.sendBindingCode(1L, new SendRecoveryBindingCodeRequest(null, EMAIL), IP)).getCode());
    }

    @Test
    void concurrentDifferentAccountsCannotExceedGlobalQuota() throws Exception {
        initializeServices(true, 1);
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(bindingSend(start, 1L, EMAIL));
            var second = executor.submit(bindingSend(start, 2L, "helper@example.com"));
            start.countDown();
            assertTrue(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS))
                    .containsAll(List.of("VERIFY_CODE", "RECOVERY_QUOTA_EXCEEDED")));
        }
        verify(mail, times(1)).send(any(MimeMessagePreparator.class));
    }

    private Callable<String> bindingSend(CountDownLatch start, Long userId, String target) {
        return () -> {
            assertTrue(start.await(5, TimeUnit.SECONDS));
            try {
                return recovery.sendBindingCode(userId, new SendRecoveryBindingCodeRequest(null, target), IP).nextStep().name();
            } catch (BusinessException exception) {
                return exception.getCode();
            }
        };
    }

    private void bindAdmin() throws Exception {
        recovery.sendBindingCode(1L, new SendRecoveryBindingCodeRequest(null, "Admin@Example.com"), IP);
        assertEquals("mailer@example.com", ((jakarta.mail.internet.InternetAddress) lastMail.get().getFrom()[0]).getAddress());
        recovery.verifyBinding(1L, new VerifyRecoveryBindingRequest(null, EMAIL, currentMailCode()));
        assertTrue(recovery.listBindings(1L).getFirst().verified());
        assertEquals(EMAIL, users.selectById(1L).getEmail());
        jdbc.update("UPDATE gak_password_reset_challenge SET created_at = now() - interval '61 seconds'");
    }

    private PasswordResetSendResultVO sendReset(String username) {
        var session = new MockHttpSession();
        captcha.issue(session, IP);
        String answer = ((LoginCaptcha) session.getAttribute(LoginCaptchaService.class.getName())).answer();
        return recovery.sendResetCode(new SendPasswordResetCodeRequest(username, null, answer), session, IP);
    }

    private PasswordResetSendResultVO requestAssist(String username, String note) {
        var session = new MockHttpSession();
        captcha.issue(session, IP);
        String answer = ((LoginCaptcha) session.getAttribute(LoginCaptchaService.class.getName())).answer();
        return recovery.requestAdminAssist(new AdminAssistPasswordResetRequest(username, answer, note), session, IP);
    }

    private String latestResetStatus() {
        return jdbc.queryForObject("SELECT status FROM gak_password_reset_challenge WHERE scene = 'PASSWORD_RESET'", String.class);
    }

    private String currentMailCode() throws Exception {
        var match = MAIL_CODE.matcher(lastMail.get().getSubject());
        assertTrue(match.find());
        return match.group(1);
    }

    private MockHttpServletRequest tokenRequest(String token) {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    private String encrypt(String password) throws Exception {
        String pem = crypto.getPublicKey().replaceAll("-----[^-]+-----|\\s", "");
        var publicKey = KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(pem)));
        var cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        return Base64.getEncoder().encodeToString(cipher.doFinal(password.getBytes(StandardCharsets.UTF_8)));
    }
}
