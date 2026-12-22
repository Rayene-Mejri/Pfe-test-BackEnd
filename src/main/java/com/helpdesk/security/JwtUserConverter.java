package com.helpdesk.security;

import com.helpdesk.entities.User;
import com.helpdesk.repositories.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

/**
 * Relit le compte à chaque requête : une désactivation, un changement de rôle ou de mot de passe
 * prend effet immédiatement, sans attendre l'expiration du JWT.
 */
@Component
@RequiredArgsConstructor
public class JwtUserConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Number version = jwt.getClaim(JwtService.TOKEN_VERSION_CLAIM);
        User user = userRepository.findById(Long.valueOf(jwt.getSubject()))
                .filter(User::isEnabled)
                .filter(u -> version != null && version.intValue() == u.getTokenVersion())
                .orElseThrow(() -> new InvalidBearerTokenException("Session revoked"));
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
        return new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
    }
}
