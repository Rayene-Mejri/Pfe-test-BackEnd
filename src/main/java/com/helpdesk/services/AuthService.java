package com.helpdesk.services;

import com.helpdesk.dto.auth.LoginRequest;
import com.helpdesk.dto.auth.LoginResponse;
import com.helpdesk.dto.auth.PasswordChangeRequest;
import com.helpdesk.dto.auth.RegisterRequest;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.security.AuthenticatedUser;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    /** Crée un compte UTILISATEUR et le connecte. */
    LoginResponse register(RegisterRequest request);

    UserResponse currentUser(AuthenticatedUser user);

    /** Change le mot de passe et renvoie un nouveau jeton, les précédents étant révoqués. */
    LoginResponse changePassword(PasswordChangeRequest request, AuthenticatedUser user);
}
