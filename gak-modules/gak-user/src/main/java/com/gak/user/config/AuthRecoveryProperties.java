package com.gak.user.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** 邮件开关、挑战有效期和请求配额。 */
@Validated
@ConfigurationProperties("gak.auth.recovery")
public record AuthRecoveryProperties(
        @DefaultValue("false") boolean mailEnabled,
        @DefaultValue("侏儒军刀") String mailFromName,
        @DefaultValue("5") @Min(1) int codeTtlMinutes,
        @DefaultValue("5") @Min(1) int maxVerifyAttempts,
        @DefaultValue("60") @Min(1) int sendCooldownSeconds,
        @DefaultValue("30") @Min(1) int adminAssistCooldownMinutes,
        @DefaultValue("5") @Min(1) int dailyUserLimit,
        @DefaultValue("20") @Min(1) int dailyIpLimit,
        @DefaultValue("30") @Min(1) int dailyGlobalLimit) {
}
