package com.helpdesk.services;

import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.user.UserCreateRequest;
import com.helpdesk.dto.user.UserFilter;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.dto.user.UserUpdateRequest;
import com.helpdesk.security.AuthenticatedUser;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface UserService {

    PageResponse<UserResponse> search(UserFilter filter, Pageable pageable);

    /** Comptes actifs, pour les listes de sélection. */
    List<UserSummary> options();

    UserResponse get(Long id);

    UserResponse create(UserCreateRequest request);

    UserResponse update(Long id, UserUpdateRequest request, AuthenticatedUser actor);

    void delete(Long id, AuthenticatedUser actor);
}
