package com.gak.passwordmemo.service;

import com.gak.framework.exception.BusinessException;
import com.gak.framework.dictionary.DataDictionaryUsageSupport;
import com.gak.passwordmemo.domain.PasswordMemo;
import com.gak.passwordmemo.domain.PasswordMemoHistory;
import com.gak.passwordmemo.dto.CreatePasswordHistoryRequest;
import com.gak.passwordmemo.dto.SavePasswordMemoRequest;
import com.gak.passwordmemo.dto.UpdateMemoPasswordRequest;
import com.gak.passwordmemo.dto.VerifyAccessRequest;
import com.gak.passwordmemo.mapper.PasswordMemoMapper;
import com.gak.passwordmemo.mapper.PasswordMemoHistoryMapper;
import com.gak.passwordmemo.vo.PasswordMemoDetailVO;
import com.gak.passwordmemo.vo.VerifyAccessResponse;
import com.gak.user.domain.user.User;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.service.user.PasswordCryptoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordMemoServiceTest {

    @Mock
    private PasswordMemoMapper passwordMemoMapper;

    @Mock
    private PasswordMemoHistoryMapper passwordMemoHistoryMapper;

    @Mock
    private PasswordMemoCryptoService passwordMemoCryptoService;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private DataDictionaryUsageSupport dataDictionaryUsageSupport;

    @Mock
    private PasswordCryptoService passwordCryptoService;

    @InjectMocks
    private PasswordMemoService passwordMemoService;

    @ParameterizedTest
    @ValueSource(strings = {"MemoPassword123", "", "   ", " password "})
    void createShouldEncryptExactPasswordAndBindCurrentOwner(String password) {
        User user = enabledUser(1L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(passwordMemoCryptoService.encrypt(eq(1L), anyLong(), eq(password)))
                .thenReturn(new EncryptedPasswordPayload("ciphertext", "nonce"));
        when(dataDictionaryUsageSupport.normalizeValueByUsage(
                "APP_PASSWORD_MEMO", "PASSWORD_MEMO", "category", "工作", true))
                .thenReturn("工作");
        doAnswer(invocation -> {
            PasswordMemo memo = invocation.getArgument(0);
            memo.setId(11L);
            return 1;
        }).when(passwordMemoMapper).insert(any(PasswordMemo.class));

        SavePasswordMemoRequest request = new SavePasswordMemoRequest();
        request.setSiteName("GitHub");
        request.setSiteUrl("https://github.com");
        request.setUsername("octocat");
        request.setPassword(password);
        request.setCategory("工作");

        PasswordMemoDetailVO result = passwordMemoService.create(1L, request);

        ArgumentCaptor<PasswordMemo> captor = ArgumentCaptor.forClass(PasswordMemo.class);
        verify(passwordMemoMapper).insert(captor.capture());
        PasswordMemo saved = captor.getValue();
        assertEquals(1L, saved.getOwnerUserId());
        assertEquals("工作", saved.getCategory());
        assertEquals("ciphertext", saved.getPasswordCiphertext());
        assertEquals("nonce", saved.getPasswordNonce());
        assertEquals(11L, result.getId());
        assertEquals("工作", result.getCategory());
        assertEquals("********", result.getMaskedPassword());
    }

    @Test
    void verifyAccessShouldValidateCurrentLoginPassword() {
        User user = enabledUser(1L);
        user.setPasswordHash("encoded");
        when(userMapper.selectById(1L)).thenReturn(user);

        PasswordMemo memo = new PasswordMemo();
        memo.setId(12L);
        memo.setOwnerUserId(1L);
        memo.setPasswordCiphertext("ciphertext");
        memo.setPasswordNonce("nonce");
        when(passwordMemoMapper.selectOne(any())).thenReturn(memo);
        when(passwordEncoder.matches("current-login-password", "encoded")).thenReturn(true);
        when(passwordMemoCryptoService.decrypt(1L, 12L, "ciphertext", "nonce")).thenReturn("third-party-password");

        VerifyAccessRequest request = new VerifyAccessRequest();
        request.setLoginPassword("current-login-password");
        VerifyAccessResponse response = passwordMemoService.verifyAccess(1L, 12L, request, "127.0.0.1");

        assertEquals("third-party-password", response.password());
    }

    @Test
    void verifyAccessShouldDecryptEncryptedLoginPassword() {
        User user = enabledUser(1L);
        user.setPasswordHash("encoded");
        when(userMapper.selectById(1L)).thenReturn(user);

        PasswordMemo memo = new PasswordMemo();
        memo.setId(12L);
        memo.setOwnerUserId(1L);
        memo.setPasswordCiphertext("ciphertext");
        memo.setPasswordNonce("nonce");
        when(passwordMemoMapper.selectOne(any())).thenReturn(memo);
        when(passwordCryptoService.decrypt("enc-login")).thenReturn("current-login-password");
        when(passwordEncoder.matches("current-login-password", "encoded")).thenReturn(true);
        when(passwordMemoCryptoService.decrypt(1L, 12L, "ciphertext", "nonce")).thenReturn("third-party-password");

        VerifyAccessRequest request = new VerifyAccessRequest();
        request.setEncryptedLoginPassword("enc-login");
        VerifyAccessResponse response = passwordMemoService.verifyAccess(1L, 12L, request, "127.0.0.1");

        assertEquals("third-party-password", response.password());
    }

    @Test
    void verifyAccessShouldRejectWrongLoginPassword() {
        User user = enabledUser(1L);
        user.setPasswordHash("encoded");
        when(userMapper.selectById(1L)).thenReturn(user);

        PasswordMemo memo = new PasswordMemo();
        memo.setId(12L);
        memo.setOwnerUserId(1L);
        when(passwordMemoMapper.selectOne(any())).thenReturn(memo);
        when(passwordEncoder.matches("wrong-password", "encoded")).thenReturn(false);

        VerifyAccessRequest request = new VerifyAccessRequest();
        request.setLoginPassword("wrong-password");

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> passwordMemoService.verifyAccess(1L, 12L, request, "127.0.0.1")
        );
        assertEquals("LOGIN_PASSWORD_INVALID", exception.getCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"new-password", "", "   "})
    void updatePasswordShouldArchiveCurrentPasswordBeforeReplacingIt(String password) {
        User user = enabledUser(1L);
        when(userMapper.selectById(1L)).thenReturn(user);

        PasswordMemo memo = new PasswordMemo();
        memo.setId(12L);
        memo.setOwnerUserId(1L);
        memo.setPasswordCiphertext("old-ciphertext");
        memo.setPasswordNonce("old-nonce");
        memo.setPasswordStartedAt(java.time.LocalDateTime.of(2026, 1, 1, 8, 0));
        when(passwordMemoMapper.selectOne(any())).thenReturn(memo);
        when(passwordMemoCryptoService.decrypt(1L, 12L, "old-ciphertext", "old-nonce")).thenReturn("old-password");
        when(passwordMemoCryptoService.encrypt(1L, 12L, password))
                .thenReturn(new EncryptedPasswordPayload("new-ciphertext", "new-nonce"));

        UpdateMemoPasswordRequest request = new UpdateMemoPasswordRequest();
        request.setNewPassword(password);
        passwordMemoService.updatePassword(1L, 12L, request);

        ArgumentCaptor<PasswordMemoHistory> historyCaptor = ArgumentCaptor.forClass(PasswordMemoHistory.class);
        verify(passwordMemoHistoryMapper).insert(historyCaptor.capture());
        PasswordMemoHistory history = historyCaptor.getValue();
        assertEquals("old-ciphertext", history.getPasswordCiphertext());
        assertEquals(memo.getPasswordStartedAt(), history.getUsageEndedAt());
        assertEquals("new-ciphertext", memo.getPasswordCiphertext());
        verify(passwordMemoMapper).updateById(memo);
    }

    @ParameterizedTest
    @ValueSource(strings = {"old-password", "", "   "})
    void createPasswordHistoryShouldEncryptPasswordAndKeepCurrentPasswordUntouched(String password) {
        User user = enabledUser(1L);
        when(userMapper.selectById(1L)).thenReturn(user);

        PasswordMemo memo = new PasswordMemo();
        memo.setId(12L);
        memo.setOwnerUserId(1L);
        memo.setPasswordCiphertext("current-ciphertext");
        when(passwordMemoMapper.selectOne(any())).thenReturn(memo);
        when(passwordMemoCryptoService.encrypt(1L, 12L, password))
                .thenReturn(new EncryptedPasswordPayload("history-ciphertext", "history-nonce"));

        CreatePasswordHistoryRequest request = new CreatePasswordHistoryRequest();
        request.setPassword(password);
        request.setUsageStartedAt(LocalDateTime.of(2025, 1, 1, 8, 0));
        request.setUsageEndedAt(LocalDateTime.of(2025, 6, 1, 8, 0));
        passwordMemoService.createPasswordHistory(1L, 12L, request);

        ArgumentCaptor<PasswordMemoHistory> historyCaptor = ArgumentCaptor.forClass(PasswordMemoHistory.class);
        verify(passwordMemoHistoryMapper).insert(historyCaptor.capture());
        PasswordMemoHistory history = historyCaptor.getValue();
        assertEquals("history-ciphertext", history.getPasswordCiphertext());
        assertEquals(request.getUsageStartedAt(), history.getUsageStartedAt());
        assertEquals("current-ciphertext", memo.getPasswordCiphertext());
    }

    private User enabledUser(Long id) {
        User user = new User();
        user.setId(id);
        user.setEnabled(true);
        user.setStatus("ENABLED");
        return user;
    }
}
