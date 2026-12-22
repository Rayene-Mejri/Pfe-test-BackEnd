package com.helpdesk.serviceimpl;

import com.helpdesk.exceptions.BadRequestException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** BCrypt ignore ou refuse ce qui dépasse 72 octets : la limite est vérifiée avant le hachage. */
@Component
@RequiredArgsConstructor
class PasswordHasher {

    private final PasswordEncoder encoder;

    String hash(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password too long (72 bytes maximum)");
        }
        return encoder.encode(password);
    }

    boolean matches(String password, String hash) {
        return encoder.matches(password, hash);
    }
}
