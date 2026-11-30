package com.gak.user.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * 当前登录用户自助修改个人资料请求，只允许改动展示名、手机与邮箱。
 */
public class UpdateMyProfileRequest {

    @Size(max = 100, message = "displayName 长度不能超过 100")
    private String displayName;

    @Size(max = 20, message = "phone 长度不能超过 20")
    private String phone;

    @Email(message = "email 格式不正确")
    @Size(max = 100, message = "email 长度不能超过 100")
    private String email;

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
}
