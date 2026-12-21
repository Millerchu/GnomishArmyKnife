package com.gak.user.dto.user;

import com.gak.user.enums.RecoveryChannelType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendPasswordResetCodeRequest(
        @NotBlank @Size(max = 64) String username,
        RecoveryChannelType channelType,
        @NotBlank @Size(min = 4, max = 8) String captcha) {
}
