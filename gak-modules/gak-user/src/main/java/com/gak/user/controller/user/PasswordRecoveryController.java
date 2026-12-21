package com.gak.user.controller.user;

import com.gak.framework.response.ApiResponse;
import com.gak.framework.security.PublicEndpoint;
import com.gak.user.dto.user.AdminAssistPasswordResetRequest;
import com.gak.user.dto.user.ConfirmPasswordResetRequest;
import com.gak.user.dto.user.SendPasswordResetCodeRequest;
import com.gak.user.dto.user.SendRecoveryBindingCodeRequest;
import com.gak.user.dto.user.VerifyRecoveryBindingRequest;
import com.gak.user.service.user.PasswordRecoveryService;
import com.gak.user.service.user.TokenService;
import com.gak.user.support.ClientIpResolver;
import com.gak.user.vo.user.PasswordResetCapabilitiesVO;
import com.gak.user.vo.user.PasswordResetSendResultVO;
import com.gak.user.vo.user.RecoveryBindingItemVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 安全找回与当前用户的渠道绑定接口。 */
@RestController
@RequestMapping("/auth")
public class PasswordRecoveryController {
    private final PasswordRecoveryService recovery;
    private final TokenService tokens;

    public PasswordRecoveryController(PasswordRecoveryService recovery, TokenService tokens) {
        this.recovery = recovery;
        this.tokens = tokens;
    }

    @PublicEndpoint
    @GetMapping("/password-reset/capabilities")
    public ApiResponse<PasswordResetCapabilitiesVO> capabilities() {
        return ApiResponse.success(recovery.capabilities());
    }

    @PublicEndpoint
    @PostMapping("/password-reset/send-code")
    public ApiResponse<PasswordResetSendResultVO> sendResetCode(@Valid @RequestBody SendPasswordResetCodeRequest request,
                                                                HttpSession session, HttpServletRequest http) {
        return ApiResponse.success(recovery.sendResetCode(request, session, ClientIpResolver.resolve(http)));
    }

    @PublicEndpoint
    @PostMapping("/password-reset/confirm")
    public ApiResponse<Void> confirmReset(@Valid @RequestBody ConfirmPasswordResetRequest request, HttpServletRequest http) {
        recovery.confirmReset(request, ClientIpResolver.resolve(http));
        return ApiResponse.success();
    }

    @PublicEndpoint
    @PostMapping("/password-reset/admin-assist")
    public ApiResponse<PasswordResetSendResultVO> requestAdminAssist(@Valid @RequestBody AdminAssistPasswordResetRequest request,
                                                                     HttpSession session, HttpServletRequest http) {
        return ApiResponse.success(recovery.requestAdminAssist(request, session, ClientIpResolver.resolve(http)));
    }

    @GetMapping("/recovery-bindings")
    public ApiResponse<List<RecoveryBindingItemVO>> listBindings(HttpServletRequest http) {
        return ApiResponse.success(recovery.listBindings(tokens.requireCurrentUserId(http)));
    }

    @PostMapping("/recovery-bindings/send-code")
    public ApiResponse<PasswordResetSendResultVO> sendBindingCode(@Valid @RequestBody SendRecoveryBindingCodeRequest request,
                                                                  HttpServletRequest http) {
        return ApiResponse.success(recovery.sendBindingCode(tokens.requireCurrentUserId(http), request,
                ClientIpResolver.resolve(http)));
    }

    @PostMapping("/recovery-bindings/verify")
    public ApiResponse<RecoveryBindingItemVO> verifyBinding(@Valid @RequestBody VerifyRecoveryBindingRequest request,
                                                            HttpServletRequest http) {
        return ApiResponse.success(recovery.verifyBinding(tokens.requireCurrentUserId(http), request));
    }
}
