package com.helpdesk.dto.auth;

import com.helpdesk.dto.user.UserResponse;
import java.time.Instant;

public record LoginResponse(String accessToken, Instant expiresAt, UserResponse user) {
}
