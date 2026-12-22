package com.helpdesk;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.util.ClassUtils;

/**
 * Lancée depuis l'IDE ou {@code mvnw spring-boot:run}, l'application démarre seule : PostgreSQL embarqué et valeurs de
 * développement. Le jar de production ne contient pas ce PostgreSQL : il exige alors sa propre configuration.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class HelpdeskApplication {

    private static final String EMBEDDED_POSTGRES = "io.zonky.test.db.postgres.embedded.EmbeddedPostgres";

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(HelpdeskApplication.class);
        if (ClassUtils.isPresent(EMBEDDED_POSTGRES, null)) {
            application.setDefaultProperties(Map.of("spring.profiles.default", "dev,local"));
        }
        application.run(args);
    }
}
