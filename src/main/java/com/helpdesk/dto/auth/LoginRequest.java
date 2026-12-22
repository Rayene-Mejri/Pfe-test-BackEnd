package com.helpdesk.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 180) String email, @NotBlank @Size(max = 72) String password) {
}
