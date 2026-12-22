package com.helpdesk;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.helpdesk.enums.Role;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class TicketApiTest extends ApiTestBase {

    private org.springframework.test.web.servlet.ResultActions setStatus(long id, String token, String status) throws Exception {
        return call(HttpMethod.PATCH, "/api/tickets/" + id + "/status", token, "{\"status\":\"" + status + "\"}");
    }

    @Test
    void fullLifecycleIsRecordedInHistory() throws Exception {
        Account user = account(Role.UTILISATEUR);
        Account tech = account(Role.TECHNICIEN);
        long id = ticket(user.token(), "Panne VPN");

        call(HttpMethod.PATCH, "/api/tickets/" + id + "/assignment", tech.token(), "{\"assigneeId\":" + tech.id() + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.assignee.id").value(tech.id()));
        setStatus(id, tech.token(), "EN_COURS").andExpect(status().isOk());
        setStatus(id, user.token(), "RESOLU").andExpect(status().isConflict());
        setStatus(id, tech.token(), "RESOLU").andExpect(jsonPath("$.resolvedAt").isNotEmpty());
        setStatus(id, user.token(), "OUVERT").andExpect(status().isOk()).andExpect(jsonPath("$.resolvedAt").isEmpty());
        setStatus(id, tech.token(), "RESOLU").andExpect(status().isOk());
        setStatus(id, user.token(), "FERME").andExpect(jsonPath("$.closedAt").isNotEmpty())
                .andExpect(jsonPath("$.allowedStatuses", hasSize(0)));
        setStatus(id, tech.token(), "EN_COURS").andExpect(status().isConflict());
        call(HttpMethod.POST, "/api/tickets/" + id + "/comments", user.token(), "{\"content\":\"trop tard\"}")
                .andExpect(status().isConflict());

        get("/api/tickets/" + id + "/history", user.token()).andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].newValue").value("FERME"))
                .andExpect(jsonPath("$[6].action").value("CREATION"));
    }

    @Test
    void userOnlySeesOwnTickets() throws Exception {
        Account owner = account(Role.UTILISATEUR);
        Account other = account(Role.UTILISATEUR);
        long id = ticket(owner.token(), "Privé");
        get("/api/tickets", other.token()).andExpect(jsonPath("$.totalElements").value(0));
        get("/api/tickets?requesterId=" + owner.id(), other.token()).andExpect(jsonPath("$.totalElements").value(0));
        for (String path : List.of("", "/comments", "/history")) {
            get("/api/tickets/" + id + path, other.token()).andExpect(status().isNotFound());
        }
        call(HttpMethod.PUT, "/api/tickets/" + id, other.token(), ticketJson("Pirate", "MOYENNE", null)).andExpect(status().isNotFound());
        setStatus(id, other.token(), "FERME").andExpect(status().isNotFound());
        call(HttpMethod.DELETE, "/api/tickets/" + id, owner.token(), null).andExpect(status().isForbidden());
        call(HttpMethod.PATCH, "/api/tickets/" + id + "/assignment", owner.token(), "{\"assigneeId\":1}").andExpect(status().isForbidden());
    }

    @Test
    void internalNotesAreHiddenFromRequester() throws Exception {
        Account user = account(Role.UTILISATEUR);
        Account tech = account(Role.TECHNICIEN);
        String path = "/api/tickets/" + ticket(user.token(), "Notes") + "/comments";
        call(HttpMethod.POST, path, tech.token(), "{\"content\":\"interne\",\"internal\":true}").andExpect(status().isCreated());
        call(HttpMethod.POST, path, tech.token(), "{\"content\":\"public\",\"internal\":false}").andExpect(status().isCreated());
        call(HttpMethod.POST, path, user.token(), "{\"content\":\"x\",\"internal\":true}").andExpect(status().isForbidden());
        get(path, tech.token()).andExpect(jsonPath("$", hasSize(2)));
        get(path, user.token()).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].content").value("public"));
    }

    @Test
    void filtersAndPagination() throws Exception {
        Account user = account(Role.UTILISATEUR);
        long first = ticket(user.token(), "Alpha 100%");
        ticket(user.token(), "Alpha 1000");
        ticket(user.token(), "Beta");
        String t = user.token();
        get("/api/tickets?size=2&page=1", t).andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.content", hasSize(1)));
        get("/api/tickets?q=alpha", t).andExpect(jsonPath("$.totalElements").value(2));
        get("/api/tickets?q=100%", t).andExpect(jsonPath("$.totalElements").value(1));
        get("/api/tickets?q=hd-%06d".formatted(first), t).andExpect(jsonPath("$.content[0].id").value(first));
        get("/api/tickets?status=RESOLU", t).andExpect(jsonPath("$.totalElements").value(0));
        get("/api/tickets?unassigned=true&priority=MOYENNE&categoryId=1", t).andExpect(jsonPath("$.totalElements").value(3));
        get("/api/tickets?status=INCONNU", t).andExpect(status().isBadRequest());
        get("/api/tickets?sort=requester.passwordHash", t).andExpect(status().isBadRequest());
    }

    @Test
    void userCanOnlyLinkOwnEquipmentAndCannotChangePriority() throws Exception {
        Account user = account(Role.UTILISATEUR);
        Account tech = account(Role.TECHNICIEN);
        long equipment = equipment(tech.token());
        call(HttpMethod.POST, "/api/tickets", user.token(), ticketJson("PC", "BASSE", equipment)).andExpect(status().isNotFound());
        call(HttpMethod.PATCH, "/api/equipment/" + equipment + "/assignment", tech.token(), "{\"userId\":" + user.id() + "}");
        long id = id(call(HttpMethod.POST, "/api/tickets", user.token(), ticketJson("PC", "BASSE", equipment)).andExpect(status().isCreated()));
        get("/api/tickets?equipmentId=" + equipment, tech.token()).andExpect(jsonPath("$.content[*].id", hasItem((int) id)));
        call(HttpMethod.PUT, "/api/tickets/" + id, user.token(), ticketJson("PC", "CRITIQUE", equipment)).andExpect(status().isForbidden());
        call(HttpMethod.PUT, "/api/tickets/" + id, tech.token(), ticketJson("PC", "CRITIQUE", equipment)).andExpect(status().isOk());
        get("/api/tickets/" + id + "/history", tech.token()).andExpect(jsonPath("$[0].field").value("priority"));
        call(HttpMethod.DELETE, "/api/equipment/" + equipment, adminToken(), null).andExpect(status().isConflict());
    }

    @Test
    void ticketCannotBeAssignedToRegularUser() throws Exception {
        Account user = account(Role.UTILISATEUR);
        long id = ticket(user.token(), "Attribution");
        call(HttpMethod.PATCH, "/api/tickets/" + id + "/assignment", adminToken(), "{\"assigneeId\":" + user.id() + "}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void dashboardIsScopedToTheCaller() throws Exception {
        Account user = account(Role.UTILISATEUR);
        ticket(user.token(), "Un");
        ticket(user.token(), "Deux");
        get("/api/dashboard", user.token()).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTickets").value(2))
                .andExpect(jsonPath("$.activity", hasSize(14)))
                .andExpect(jsonPath("$.activity[13].created").value(2))
                .andExpect(jsonPath("$.recentTickets", hasSize(2)))
                .andExpect(jsonPath("$.technicianWorkload", hasSize(0)));
        get("/api/dashboard", adminToken()).andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketsByStatus", hasSize(5)));
    }
}
