package com.gak.user.dto.user;

import com.gak.user.enums.RecoveryChannelType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VerifyRecoveryBindingRequest(
        RecoveryChannelType channelType,
        @NotBlank @Email @Size(max = 100) String targetIdentifier,
        @NotBlank @Pattern(regexp = "[0-9]{6}", message = "验证码必须为 6 位数字") String verificationCode) {
}
