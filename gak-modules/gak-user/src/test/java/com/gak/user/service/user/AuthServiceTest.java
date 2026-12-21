package com.gak.user.service.user;

import com.gak.framework.dictionary.DataDictionaryUsageSupport;
import com.gak.framework.exception.BusinessException;
import com.gak.user.domain.user.User;
import com.gak.user.dto.user.ChangePasswordRequest;
import com.gak.user.dto.user.RegisterRequest;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.vo.user.UserProfileVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private PasswordRecoveryChallengeService recoveryChallenges;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordCryptoService passwordCryptoService;

    @Mock
    private TokenService tokenService;

    @Mock
    private DataDictionaryUsageSupport dataDictionaryUsageSupport;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerShouldUseInitialPasswordAndPersistDefaultFields() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("zhangsan");
        request.setPassword("Abc123!");
        request.setInitialPassword("Abc123!");
        request.setDisplayName("张三");
        request.setPhone("13800001234");
        request.setEmail("zhangsan@example.com");

        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("Abc123!")).thenReturn("ENCODED_PASSWORD");
        when(dataDictionaryUsageSupport.normalizeValueByUsage("APP_USER_AUTH", "AUTH_REGISTER", "roleCode", null, false))
                .thenReturn(null);
        when(dataDictionaryUsageSupport.normalizeValueByUsage("APP_USER_AUTH", "AUTH_REGISTER", "status", null, false))
                .thenReturn(null);
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        UserProfileVO result = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        User savedUser = captor.getValue();
        assertEquals("zhangsan", savedUser.getUsername());
        assertEquals("ENCODED_PASSWORD", savedUser.getPasswordHash());
        assertEquals("USER", savedUser.getRoleCode());
        assertEquals("ENABLED", savedUser.getStatus());
        assertTrue(savedUser.getEnabled());
        assertFalse(savedUser.getForceChangePassword());
        assertEquals(1L, result.getId());
        assertEquals("zhangsan", result.getUsername());
    }

    @Test
    void registerShouldPreferEncryptedPassword() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("lisi");
        request.setEncryptedPassword("enc-register");
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordCryptoService.decrypt("enc-register")).thenReturn("Abc123!");
        when(passwordEncoder.encode("Abc123!")).thenReturn("ENCODED_FROM_CIPHER");
        when(dataDictionaryUsageSupport.normalizeValueByUsage("APP_USER_AUTH", "AUTH_REGISTER", "roleCode", null, false))
                .thenReturn(null);
        when(dataDictionaryUsageSupport.normalizeValueByUsage("APP_USER_AUTH", "AUTH_REGISTER", "status", null, false))
                .thenReturn(null);

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertEquals("ENCODED_FROM_CIPHER", captor.getValue().getPasswordHash());
    }

    @Test
    void registerShouldRejectMismatchedPasswordFields() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("zhangsan");
        request.setPassword("oldPassword");
        request.setInitialPassword("newPassword");

        BusinessException exception = assertThrows(BusinessException.class, () -> authService.register(request));
        assertEquals("PASSWORD_MISMATCH", exception.getCode());
    }

    @Test
    void changePasswordShouldRevokeUserTokens() {
        User user = new User();
        user.setId(8L);
        user.setUsername("zhangsan");
        user.setPasswordHash("OLD_HASH");
        user.setStatus("ENABLED");
        user.setEnabled(true);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordCryptoService.decrypt("oldEnc")).thenReturn("OldPass123");
        when(passwordCryptoService.decrypt("newEnc")).thenReturn("NewPass123");
        when(passwordEncoder.matches("OldPass123", "OLD_HASH")).thenReturn(true);
        when(passwordEncoder.encode("NewPass123")).thenReturn("NEW_HASH");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldEncryptedPassword("oldEnc");
        request.setNewEncryptedPassword("newEnc");

        authService.changePassword(8L, request);

        verify(userMapper).updateById(any(User.class));
        verify(tokenService).revokeByUserId(8L);
    }

    @Test
    void changePasswordShouldRejectDisabledUser() {
        User user = new User();
        user.setId(8L);
        user.setUsername("zhangsan");
        user.setStatus("DISABLED");
        user.setEnabled(false);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordCryptoService.decrypt("oldEnc")).thenReturn("OldPass123");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldEncryptedPassword("oldEnc");
        request.setNewEncryptedPassword("newEnc");

        BusinessException exception = assertThrows(BusinessException.class, () -> authService.changePassword(8L, request));
        assertEquals("USER_DISABLED", exception.getCode());
    }
}
