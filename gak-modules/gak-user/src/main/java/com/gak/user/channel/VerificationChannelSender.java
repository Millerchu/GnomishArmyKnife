package com.gak.user.channel;

import com.gak.user.enums.RecoveryChannelType;

/** 核验验证码外发通道。 */
public interface VerificationChannelSender {
    RecoveryChannelType channelType();

    boolean isEnabled();

    void sendVerificationCode(SendVerificationCodeCommand command);
}
