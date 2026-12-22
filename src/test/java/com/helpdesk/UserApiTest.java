package com.helpdesk;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.helpdesk.enums.Role;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class UserApiTest extends ApiTestBase {

    @Test
    void crudWithValidationAndUniqueEmail() throws Exception {
        String admin = adminToken();
        Account user = account(Role.UTILISATEUR);
        call(HttpMethod.POST, "/api/users", admin, """
                {"firstName":"X","lastName":"Y","email":"%s","password":"%s","role":"ADMIN"}"""
                .formatted(user.email().toUpperCase(Locale.ROOT), PASSWORD)).andExpect(status().isConflict());
        call(HttpMethod.POST, "/api/users", admin, """
                {"firstName":"","lastName":"Y","email":"pas-un-email","password":"court","role":"ADMIN"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("must not be blank"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        call(HttpMethod.PUT, "/api/users/" + user.id(), admin, """
                {"firstName":"Marie","lastName":"Curie","email":"%s","role":"TECHNICIEN","enabled":true}""".formatted(user.email()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("TECHNICIEN"));
        get("/api/users?q=marie cur&role=TECHNICIEN", admin).andExpect(jsonPath("$.totalElements").value(1));
        call(HttpMethod.DELETE, "/api/users/" + user.id(), admin, null).andExpect(status().isNoContent());
        get("/api/users/" + user.id(), admin).andExpect(status().isNotFound());
    }

    @Test
    void referencedUserCannotBeDeleted() throws Exception {
        Account user = account(Role.UTILISATEUR);
        ticket(user.token(), "Bloque la suppression");
        call(HttpMethod.DELETE, "/api/users/" + user.id(), adminToken(), null).andExpect(status().isConflict());
    }

    @Test
    void adminCannotLockThemselvesOut() throws Exception {
        String admin = adminToken();
        long id = id(get("/api/auth/me", admin));
        call(HttpMethod.DELETE, "/api/users/" + id, admin, null).andExpect(status().isConflict());
        call(HttpMethod.PUT, "/api/users/" + id, admin, """
                {"firstName":"A","lastName":"B","email":"%s","role":"UTILISATEUR","enabled":true}""".formatted(ADMIN))
                .andExpect(status().isConflict());
    }
}
