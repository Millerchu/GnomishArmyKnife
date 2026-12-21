package com.gak.user.vo.user;

import com.gak.user.enums.RecoveryChannelType;
import java.util.List;

public record PasswordResetCapabilitiesVO(
        List<RecoveryChannelType> enabledChannels,
        boolean adminAssistEnabled,
        int codeLength,
        int resendCooldownSeconds) {
}
