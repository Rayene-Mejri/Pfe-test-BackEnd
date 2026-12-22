package com.helpdesk;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.helpdesk.enums.Role;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class InventoryApiTest extends ApiTestBase {

    @Test
    void assignmentChangesStateAndIsRecorded() throws Exception {
        Account tech = account(Role.TECHNICIEN);
        Account user = account(Role.UTILISATEUR);
        long id = equipment(tech.token());
        String path = "/api/equipment/" + id;
        call(HttpMethod.PATCH, path + "/assignment", tech.token(), "{\"userId\":" + user.id() + "}")
                .andExpect(jsonPath("$.state").value("EN_SERVICE")).andExpect(jsonPath("$.assignedUser.id").value(user.id()));
        get("/api/equipment/mine", user.token()).andExpect(jsonPath("$", hasSize(1)));
        call(HttpMethod.PUT, path, tech.token(), equipmentJson("SN-R-" + id, "10.0.0.9", "REFORME")).andExpect(status().isConflict());
        call(HttpMethod.PATCH, path + "/assignment", tech.token(), "{\"userId\":null}").andExpect(jsonPath("$.state").value("EN_STOCK"));
        call(HttpMethod.PUT, path, tech.token(), equipmentJson("SN-R-" + id, "10.0.0.9", "REFORME")).andExpect(status().isOk());
        // création + 2 attributions + 2 états automatiques + série, IP et état modifiés
        get(path + "/history", tech.token()).andExpect(jsonPath("$", hasSize(8)));
    }

    @Test
    void validationAndUniqueSerial() throws Exception {
        String t = account(Role.TECHNICIEN).token();
        call(HttpMethod.POST, "/api/equipment", t, equipmentJson("UNIQ-1", "fe80::1", "EN_STOCK")).andExpect(status().isCreated());
        call(HttpMethod.POST, "/api/equipment", t, equipmentJson("uniq-1", "", "EN_STOCK")).andExpect(status().isConflict());
        for (String ip : List.of("999.1.1.1", "10.0.0", "serveur.local", "1:2")) {
            call(HttpMethod.POST, "/api/equipment", t, equipmentJson("UNIQ-2", ip, "EN_STOCK"))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.ipAddress").exists());
        }
        get("/api/equipment?q=uniq-1&type=SERVEUR", t).andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void regularUserCannotReadInventory() throws Exception {
        String t = account(Role.UTILISATEUR).token();
        get("/api/equipment", t).andExpect(status().isForbidden());
        get("/api/locations", t).andExpect(status().isForbidden());
    }

    @Test
    void locationsFormATreeWithoutCycle() throws Exception {
        String admin = adminToken();
        long site = id(call(HttpMethod.POST, "/api/locations", admin, "{\"name\":\"Site\",\"type\":\"SITE\"}"));
        long rack = id(call(HttpMethod.POST, "/api/locations", admin, "{\"name\":\"Baie\",\"type\":\"BAIE\",\"parentId\":" + site + "}")
                .andExpect(jsonPath("$.path").value("Site / Baie")));
        call(HttpMethod.PUT, "/api/locations/" + site, admin, "{\"name\":\"Site\",\"type\":\"SITE\",\"parentId\":" + rack + "}")
                .andExpect(status().isBadRequest());
        call(HttpMethod.DELETE, "/api/locations/" + site, admin, null).andExpect(status().isConflict());
        call(HttpMethod.POST, "/api/locations", account(Role.TECHNICIEN).token(), "{\"name\":\"X\",\"type\":\"SITE\"}")
                .andExpect(status().isForbidden());
    }

    @Test
    void categoriesAreReadableByAllAndManagedByAdmin() throws Exception {
        String user = account(Role.UTILISATEUR).token();
        get("/api/categories", user).andExpect(status().isOk());
        call(HttpMethod.POST, "/api/categories", user, "{\"name\":\"X\"}").andExpect(status().isForbidden());
        call(HttpMethod.POST, "/api/categories", adminToken(), "{\"name\":\"network\"}").andExpect(status().isConflict());
        long id = id(call(HttpMethod.POST, "/api/categories", adminToken(), "{\"name\":\"Téléphonie\"}").andExpect(status().isCreated()));
        call(HttpMethod.DELETE, "/api/categories/" + id, adminToken(), null).andExpect(status().isNoContent());
    }
}
