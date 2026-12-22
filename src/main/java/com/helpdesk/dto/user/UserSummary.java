package com.helpdesk.dto.user;

import com.helpdesk.enums.Role;

/** Version réduite, sans donnée personnelle superflue, pour les listes déroulantes et les relations. */
public record UserSummary(Long id, String fullName, Role role) {
}
