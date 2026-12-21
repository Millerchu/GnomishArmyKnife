package com.gak.user.dto.user;

import com.gak.user.enums.RecoveryChannelType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendRecoveryBindingCodeRequest(
        RecoveryChannelType channelType,
        @NotBlank @Email @Size(max = 100) String targetIdentifier) {
}
