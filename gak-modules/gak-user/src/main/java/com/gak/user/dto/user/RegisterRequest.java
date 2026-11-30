package com.gak.user.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 注册请求。
 */
public class RegisterRequest {

    @NotBlank(message = "username 不能为空")
    @Size(max = 64, message = "username 长度不能超过 64")
    private String username;

    @Size(max = 100, message = "password 长度不能超过 100")
    private String password;

    @Size(max = 100, message = "initialPassword 长度不能超过 100")
    private String initialPassword;

    // 与登录一致，使用 /auth/password-public-key 公钥加密后的口令，优先于明文字段。
    @Size(max = 512, message = "encryptedPassword 长度不能超过 512")
    private String encryptedPassword;

    @Size(max = 100, message = "displayName 长度不能超过 100")
    private String displayName;

    @Size(max = 20, message = "phone 长度不能超过 20")
    private String phone;

    @Email(message = "email 格式不正确")
    @Size(max = 100, message = "email 长度不能超过 100")
    private String email;

    @Size(max = 20, message = "roleCode 长度不能超过 20")
    private String roleCode;

    @Size(max = 20, message = "status 长度不能超过 20")
    private String status;

    private Boolean enabled;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getInitialPassword() {
        return initialPassword;
    }

    public void setInitialPassword(String initialPassword) {
        this.initialPassword = initialPassword;
    }

    public String getEncryptedPassword() {
        return encryptedPassword;
    }

    public void setEncryptedPassword(String encryptedPassword) {
        this.encryptedPassword = encryptedPassword;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
