package com.gak.user.channel;

import com.gak.user.enums.PasswordChallengeScene;
import java.time.LocalDateTime;

/** 验证码外发参数，仅在内存中传递。 */
public record SendVerificationCodeCommand(
        String targetIdentifier,
        String username,
        String code,
        PasswordChallengeScene scene,
        int ttlMinutes,
        LocalDateTime requestedAt) {

    @Override
    public String toString() {
        return "SendVerificationCodeCommand[scene=" + scene + ", requestedAt=" + requestedAt + "]";
    }
}
