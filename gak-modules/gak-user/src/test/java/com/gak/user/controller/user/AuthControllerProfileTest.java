package com.gak.user.controller.user;

import com.gak.framework.dictionary.DataDictionaryUsageSupport;
import com.gak.framework.exception.GlobalExceptionHandler;
import com.gak.framework.exception.SystemExceptionCapture;
import com.gak.user.domain.user.User;
import com.gak.user.dto.user.UpdateMyProfileRequest;
import com.gak.user.mapper.user.UserMapper;
import com.gak.user.mapper.user.UserRecoveryBindingMapper;
import com.gak.user.service.user.AuthService;
import com.gak.user.service.user.LoginCaptchaService;
import com.gak.user.service.user.PasswordCryptoService;
import com.gak.user.service.user.PasswordRecoveryChallengeService;
import com.gak.user.service.user.SystemUserService;
import com.gak.user.service.user.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 个人中心自助资料接口测试：普通用户无需管理员权限。
 */
class AuthControllerProfileTest {

    @Test
    void normalUserShouldReadAndUpdateOwnProfile() throws Exception {
        UserMapper userMapper = mock(UserMapper.class);
        User user = new User();
        user.setId(9L);
        user.setUsername("normal");
        user.setDisplayName("普通用户");
        user.setRoleCode("USER");
        user.setEnabled(true);
        user.setStatus("ENABLED");
        when(userMapper.selectById(9L)).thenReturn(user);

        TokenService tokenService = new TokenService(
                userMapper, Duration.ofHours(24), Duration.ofHours(2), 100);
        SystemUserService systemUserService = new SystemUserService(
                userMapper, mock(PasswordEncoder.class), mock(DataDictionaryUsageSupport.class), tokenService,
                mock(UserRecoveryBindingMapper.class), mock(PasswordRecoveryChallengeService.class));
        AuthController controller = new AuthController(
                mock(AuthService.class), mock(PasswordCryptoService.class), tokenService, systemUserService,
                new LoginCaptchaService());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(
                        new StaticListableBeanFactory().getBeanProvider(SystemExceptionCapture.class)))
                .build();

        String token = tokenService.issueToken(9L);
        mockMvc.perform(get("/auth/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("normal"))
                .andExpect(jsonPath("$.data.displayName").value("普通用户"));

        mockMvc.perform(put("/auth/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"新昵称\",\"roleCode\":\"ADMIN\",\"status\":\"DISABLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("新昵称"))
                .andExpect(jsonPath("$.data.roleCode").value("USER"))
                .andExpect(jsonPath("$.data.status").value("ENABLED"));
        verify(userMapper).updateById(any(User.class));
    }

    @Test
    void profileShouldRejectAnonymousRequest() throws Exception {
        UserMapper userMapper = mock(UserMapper.class);
        TokenService tokenService = new TokenService(
                userMapper, Duration.ofHours(24), Duration.ofHours(2), 100);
        AuthController controller = new AuthController(
                mock(AuthService.class), mock(PasswordCryptoService.class), tokenService,
                mock(SystemUserService.class), new LoginCaptchaService());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(
                        new StaticListableBeanFactory().getBeanProvider(SystemExceptionCapture.class)))
                .build();

        mockMvc.perform(get("/auth/profile"))
                .andExpect(status().isUnauthorized());
    }
}
