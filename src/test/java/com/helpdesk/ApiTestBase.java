package com.helpdesk;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.helpdesk.enums.Role;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Tests de bout en bout de l'API : sécurité, validation, JPA, Flyway et PostgreSQL réels. */
@SpringBootTest(properties = {
        "app.security.jwt-secret=test-only-secret-0123456789-0123456789",
        "app.security.agent-key=" + ApiTestBase.AGENT_KEY,
        "app.bootstrap.admin-email=" + ApiTestBase.ADMIN,
        "app.bootstrap.admin-password=" + ApiTestBase.PASSWORD})
@AutoConfigureMockMvc
@Import(EmbeddedPostgresConfig.class)
abstract class ApiTestBase {

    static final String ADMIN = "admin@test.local";
    static final String AGENT_KEY = "test-agent-key-0123456789";
    static final String PASSWORD = "Passw0rd!";
    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    /** Compte créé pour un test, avec son jeton. */
    record Account(long id, String email, String token) {
    }

    ResultActions call(HttpMethod method, String path, String token, String json) throws Exception {
        MockHttpServletRequestBuilder request = request(method, path);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    ResultActions get(String path, String token) throws Exception {
        return call(HttpMethod.GET, path, token, null);
    }

    ResultActions login(String email, String password) throws Exception {
        return call(HttpMethod.POST, "/api/auth/login", null,
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    String token(String email) throws Exception {
        return read(login(email, PASSWORD), "$.accessToken");
    }

    String adminToken() throws Exception {
        return token(ADMIN);
    }

    Account account(Role role) throws Exception {
        String email = role.name().toLowerCase(Locale.ROOT) + SEQUENCE.incrementAndGet() + "@test.local";
        long id = id(call(HttpMethod.POST, "/api/users", adminToken(), """
                {"firstName":"Test","lastName":"%s","email":"%s","password":"%s","role":"%s"}"""
                .formatted(role, email, PASSWORD, role)));
        return new Account(id, email, token(email));
    }

    long equipment(String token) throws Exception {
        return id(call(HttpMethod.POST, "/api/equipment", token, equipmentJson("SN-" + SEQUENCE.incrementAndGet(), "10.0.0.1", "EN_STOCK")));
    }

    static String equipmentJson(String serial, String ip, String state) {
        return """
                {"type":"SERVEUR","brand":"Dell","model":"R760","serialNumber":"%s","hostname":"srv-01","ipAddress":"%s","state":"%s"}"""
                .formatted(serial, ip, state);
    }

    long ticket(String token, String title) throws Exception {
        return id(call(HttpMethod.POST, "/api/tickets", token, ticketJson(title, "MOYENNE", null)));
    }

    static String ticketJson(String title, String priority, Long equipmentId) {
        return """
                {"title":"%s","description":"Description","priority":"%s","categoryId":1,"equipmentId":%s}"""
                .formatted(title, priority, equipmentId);
    }

    static long id(ResultActions result) throws Exception {
        return ApiTestBase.<Number>read(result, "$.id").longValue();
    }

    static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8), path);
    }
}
