package com.helpdesk.dto.user;

import com.helpdesk.enums.Role;

public record UserFilter(String q, Role role, Boolean enabled, Boolean technicianRequested) {
}
