package com.helpdesk.config;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import javax.sql.DataSource;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * PostgreSQL embarqué pour le développement (profil {@code local}, voir HelpdeskApplication) : les données sont conservées dans {@code BackEnd/local-db}.
 * Supprimez ce dossier, application arrêtée, pour repartir de zéro.
 */
@Configuration(proxyBeanMethods = false)
@Profile("local")
public class LocalDatabaseConfig {

    private static final Path DATA = Path.of("local-db").toAbsolutePath();

    /** Fermé par Spring à l'arrêt ; absent si un serveur laissé par un arrêt brutal est réutilisé. */
    static class LocalDatabase implements AutoCloseable {

        private final EmbeddedPostgres server;

        LocalDatabase(int port) throws IOException {
            server = isAlreadyRunning() ? null : EmbeddedPostgres.builder()
                    .setDataDirectory(DATA)
                    .setCleanDataDirectory(false)
                    .setPort(port)
                    .setPGStartupWait(Duration.ofSeconds(60))
                    .start();
        }

        @Override
        public void close() throws IOException {
            if (server != null) {
                server.close();
            }
        }
    }

    @Bean
    LocalDatabase localDatabase(@Value("${LOCAL_DB_PORT:5433}") int port) throws IOException {
        return new LocalDatabase(port);
    }

    @Bean
    DataSource dataSource(LocalDatabase database, @Value("${LOCAL_DB_PORT:5433}") int port) {
        PGSimpleDataSource dataSource = new PGSimpleDataSource();
        dataSource.setUrl("jdbc:postgresql://localhost:" + port + "/postgres");
        dataSource.setUser("postgres");
        return dataSource;
    }

    /** Vrai si le serveur de ce dossier de données tourne encore (première ligne de postmaster.pid : son PID). */
    private static boolean isAlreadyRunning() throws IOException {
        Path pidFile = DATA.resolve("postmaster.pid");
        if (!Files.exists(pidFile)) {
            return false;
        }
        long pid = Long.parseLong(Files.readAllLines(pidFile).getFirst().trim());
        return ProcessHandle.of(pid).flatMap(p -> p.info().command())
                .filter(command -> command.contains("postgres")).isPresent();
    }
}
