package com.gak.user.vo.user;

import com.gak.user.enums.RecoveryChannelType;
import java.time.LocalDateTime;

public record RecoveryBindingItemVO(
        RecoveryChannelType channelType,
        boolean channelEnabled,
        boolean bound,
        boolean verified,
        String maskedTarget,
        LocalDateTime verifiedAt) {
}
