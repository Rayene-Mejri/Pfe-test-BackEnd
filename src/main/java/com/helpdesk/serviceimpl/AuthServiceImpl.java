package com.helpdesk.serviceimpl;

import com.helpdesk.dto.auth.LoginRequest;
import com.helpdesk.dto.auth.LoginResponse;
import com.helpdesk.dto.auth.PasswordChangeRequest;
import com.helpdesk.dto.auth.RegisterRequest;
import com.helpdesk.dto.user.UserResponse;
import com.helpdesk.entities.User;
import com.helpdesk.enums.Role;
import com.helpdesk.exceptions.BadRequestException;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.UserMapper;
import com.helpdesk.repositories.UserRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.security.JwtService;
import com.helpdesk.services.AuthService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    @Override
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        return tokenFor(userRepository.findByEmail(authentication.getName()).orElseThrow());
    }

    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account already exists with this email. Sign in instead.");
        }
        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setPhone(Texts.blankToNull(request.phone()));
        user.setDepartment(Texts.blankToNull(request.department()));
        user.setPasswordHash(passwordHasher.hash(request.password()));
        // Jamais de rôle privilégié depuis une route publique.
        user.setRole(Role.UTILISATEUR);
        user.setTechnicianRequested(request.technician());
        return tokenFor(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse currentUser(AuthenticatedUser user) {
        return userMapper.toResponse(load(user));
    }

    @Override
    @Transactional
    public LoginResponse changePassword(PasswordChangeRequest request, AuthenticatedUser actor) {
        User user = load(actor);
        if (!passwordHasher.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("The current password is incorrect");
        }
        user.setPasswordHash(passwordHasher.hash(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        return tokenFor(user);
    }

    private User load(AuthenticatedUser user) {
        return userRepository.findById(user.id())
                .orElseThrow(() -> new ResourceNotFoundException("User", user.id()));
    }

    private LoginResponse tokenFor(User user) {
        Jwt jwt = jwtService.issue(user);
        return new LoginResponse(jwt.getTokenValue(), jwt.getExpiresAt(), userMapper.toResponse(user));
    }
}
