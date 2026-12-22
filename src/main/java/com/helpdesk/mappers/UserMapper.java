package com.helpdesk.mappers;

import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.entities.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getFirstName(), u.getLastName(), u.getEmail(), u.getPhone(),
                u.getDepartment(), u.getRole(), u.isEnabled(), u.isTechnicianRequested(), u.getSource(), u.getCreatedAt(), u.getUpdatedAt());
    }

    public UserSummary toSummary(User u) {
        return u == null ? null : new UserSummary(u.getId(), u.getFullName(), u.getRole());
    }
}
