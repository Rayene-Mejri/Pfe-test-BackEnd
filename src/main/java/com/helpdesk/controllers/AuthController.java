package com.helpdesk.controllers;

import com.helpdesk.dto.auth.LoginRequest;
import com.helpdesk.dto.auth.LoginResponse;
import com.helpdesk.dto.auth.PasswordChangeRequest;
import com.helpdesk.dto.auth.RegisterRequest;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        return authService.currentUser(user);
    }

    @PutMapping("/password")
    public LoginResponse changePassword(@Valid @RequestBody PasswordChangeRequest request,
                                        @AuthenticationPrincipal AuthenticatedUser user) {
        return authService.changePassword(request, user);
    }
}
