package com.helpdesk.config;

import com.helpdesk.entities.User;
import com.helpdesk.enums.Role;
import com.helpdesk.repositories.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Crée le premier administrateur si la base n'en contient aucun. */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin-email}")
    private String email;

    @Value("${app.bootstrap.admin-password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (email.isBlank() || password.length() < 8) {
            log.warn("No administrator: set ADMIN_EMAIL and ADMIN_PASSWORD (8 characters minimum)");
            return;
        }
        User admin = new User();
        admin.setFirstName("Admin");
        admin.setLastName("Help Desk");
        admin.setEmail(email.trim().toLowerCase(Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Initial administrator created");
    }
}
