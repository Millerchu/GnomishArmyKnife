package com.gak.passwordmemo.dto;

import jakarta.validation.constraints.Size;

/**
 * 查看明文密码校验请求。
 */
public class VerifyAccessRequest {

    @Size(max = 100, message = "loginPassword 长度不能超过 100")
    private String loginPassword;

    // 使用 /auth/password-public-key 公钥加密后的登录口令，优先于明文字段。
    @Size(max = 512, message = "encryptedLoginPassword 长度不能超过 512")
    private String encryptedLoginPassword;

    public String getLoginPassword() {
        return loginPassword;
    }

    public void setLoginPassword(String loginPassword) {
        this.loginPassword = loginPassword;
    }

    public String getEncryptedLoginPassword() {
        return encryptedLoginPassword;
    }

    public void setEncryptedLoginPassword(String encryptedLoginPassword) {
        this.encryptedLoginPassword = encryptedLoginPassword;
    }
}
