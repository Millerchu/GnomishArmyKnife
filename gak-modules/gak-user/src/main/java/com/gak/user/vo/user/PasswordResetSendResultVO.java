package com.gak.user.vo.user;

import com.gak.user.enums.RecoveryChannelType;
import com.gak.user.enums.PasswordResetNextStep;

public record PasswordResetSendResultVO(
        PasswordResetNextStep nextStep,
        RecoveryChannelType channelType,
        String maskedTarget,
        int cooldownSeconds,
        long expiresInSeconds,
        String tip) {
}
