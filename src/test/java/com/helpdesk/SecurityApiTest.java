package com.helpdesk;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.helpdesk.enums.Role;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class SecurityApiTest extends ApiTestBase {

    @Test
    void loginReturnsTokenAndProfileWithoutPasswordHash() throws Exception {
        login("ADMIN@test.local", PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void wrongPasswordAndUnknownAccountGiveTheSameAnswer() throws Exception {
        login(ADMIN, "mauvais-mdp").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Incorrect email or password"));
        login("inconnu@test.local", PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Incorrect email or password"));
    }

    @Test
    void missingOrForgedTokenIsRejected() throws Exception {
        get("/api/tickets", null).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.detail").isNotEmpty());
        String token = adminToken();
        get("/api/tickets", token.substring(0, token.lastIndexOf('.')) + ".AAAA").andExpect(status().isUnauthorized());
    }

    @Test
    void onlyAdminManagesUsers() throws Exception {
        Account tech = account(Role.TECHNICIEN);
        Account user = account(Role.UTILISATEUR);
        get("/api/users", tech.token()).andExpect(status().isForbidden());
        get("/api/users", user.token()).andExpect(status().isForbidden());
        get("/api/users/options", tech.token()).andExpect(status().isOk());
        get("/api/users/options", user.token()).andExpect(status().isForbidden());
        get("/api/users", adminToken()).andExpect(status().isOk());
    }

    @Test
    void disablingAnAccountRevokesItsTokenImmediately() throws Exception {
        Account user = account(Role.UTILISATEUR);
        get("/api/auth/me", user.token()).andExpect(status().isOk());
        call(HttpMethod.PUT, "/api/users/" + user.id(), adminToken(), """
                {"firstName":"A","lastName":"B","email":"%s","role":"UTILISATEUR","enabled":false}""".formatted(user.email()))
                .andExpect(status().isOk());
        get("/api/auth/me", user.token()).andExpect(status().isUnauthorized());
        login(user.email(), PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void changingPasswordRevokesPreviousTokens() throws Exception {
        Account user = account(Role.UTILISATEUR);
        String next = read(call(HttpMethod.PUT, "/api/auth/password", user.token(),
                "{\"currentPassword\":\"%s\",\"newPassword\":\"Nouveau123!\"}".formatted(PASSWORD))
                .andExpect(status().isOk()), "$.accessToken");
        get("/api/auth/me", user.token()).andExpect(status().isUnauthorized());
        get("/api/auth/me", next).andExpect(status().isOk());
    }

    @Test
    void signUpCreatesARegularUserWhoCanOpenATicket() throws Exception {
        String body = """
                {"firstName":"New","lastName":"Person","email":"New.Person@test.local","password":"%s","role":"ADMIN"}""".formatted(PASSWORD);
        String token = read(call(HttpMethod.POST, "/api/auth/register", null, body).andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("UTILISATEUR"))
                .andExpect(jsonPath("$.user.technicianRequested").value(false)), "$.accessToken");
        ticket(token, "First ticket");
        login("new.person@test.local", PASSWORD).andExpect(status().isOk());
        call(HttpMethod.POST, "/api/auth/register", null, body).andExpect(status().isConflict());
        call(HttpMethod.POST, "/api/auth/register", null, "{\"email\":\"x\",\"password\":\"short\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void technicianAccessNeedsAdminApproval() throws Exception {
        String token = read(call(HttpMethod.POST, "/api/auth/register", null, """
                {"firstName":"Tina","lastName":"Tech","email":"tina@test.local","password":"%s","technician":true}""".formatted(PASSWORD))
                .andExpect(jsonPath("$.user.role").value("UTILISATEUR"))
                .andExpect(jsonPath("$.user.technicianRequested").value(true)), "$.accessToken");
        get("/api/equipment", token).andExpect(status().isForbidden());
        int id = read(get("/api/users?technicianRequested=true&q=tina", adminToken())
                .andExpect(jsonPath("$.totalElements").value(1)), "$.content[0].id");
        call(HttpMethod.PUT, "/api/users/" + id, adminToken(), """
                {"firstName":"Tina","lastName":"Tech","email":"tina@test.local","role":"TECHNICIEN","enabled":true}""")
                .andExpect(jsonPath("$.technicianRequested").value(false));
        get("/api/equipment", token).andExpect(status().isOk());
        get("/api/auth/me", token).andExpect(jsonPath("$.role").value("TECHNICIEN"));
    }

    @Test
    void openApiDocumentationIsPublic() throws Exception {
        get("/v3/api-docs", null).andExpect(status().isOk()).andExpect(content().string(containsString("/api/tickets")));
    }

    @Test
    void shortJwtSecretIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new com.helpdesk.config.SecurityProperties("court", Duration.ofHours(1), null));
    }
}
