package com.gak.user.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminAssistPasswordResetRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(min = 4, max = 8) String captcha,
        @Size(max = 120) String contactNote) {
}
