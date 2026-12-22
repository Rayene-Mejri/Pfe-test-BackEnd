package com.helpdesk.controllers;

import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.user.UserCreateRequest;
import com.helpdesk.dto.user.UserFilter;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.dto.user.UserUpdateRequest;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public PageResponse<UserResponse> search(@ParameterObject UserFilter filter,
                                             @ParameterObject @PageableDefault(size = 20, sort = "lastName") Pageable pageable) {
        return userService.search(filter, pageable);
    }

    @Operation(summary = "Active accounts for selection lists (IT staff)")
    @GetMapping("/options")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIEN')")
    public List<UserSummary> options() {
        return userService.options();
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return userService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody UserCreateRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request,
                               @AuthenticationPrincipal AuthenticatedUser actor) {
        return userService.update(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        userService.delete(id, actor);
    }
}
