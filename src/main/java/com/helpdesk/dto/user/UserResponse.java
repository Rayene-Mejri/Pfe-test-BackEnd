package com.helpdesk.dto.user;

import com.helpdesk.enums.Role;
import com.helpdesk.enums.UserSource;
import java.time.Instant;

public record UserResponse(Long id, String firstName, String lastName, String email, String phone, String department,
                           Role role, boolean enabled, boolean technicianRequested, UserSource source, Instant createdAt, Instant updatedAt) {
}
