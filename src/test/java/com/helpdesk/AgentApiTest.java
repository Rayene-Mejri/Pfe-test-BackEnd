package com.helpdesk;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.helpdesk.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AgentApiTest extends ApiTestBase {

    @Test
    void reportCreatesThenUpdatesTheSameEquipment() throws Exception {
        String tech = account(Role.TECHNICIEN).token();
        int id = read(report(AGENT_KEY, "machine-1", "AG-1", "PC-OLD").andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(true)), "$.equipmentId");
        report(AGENT_KEY, "machine-1", "AG-1", "PC-NEW").andExpect(jsonPath("$.created").value(false))
                .andExpect(jsonPath("$.equipmentId").value(id));

        get("/api/equipment/" + id, tech).andExpect(jsonPath("$.hostname").value("PC-NEW"))
                .andExpect(jsonPath("$.source").value("AGENT_WINDOWS")).andExpect(jsonPath("$.state").value("EN_SERVICE"))
                .andExpect(jsonPath("$.lastSeenAt").exists());
        get("/api/equipment/" + id + "/details", tech).andExpect(jsonPath("$.software[0].name").value("7-Zip"))
                .andExpect(jsonPath("$.memoryBytes").value(17179869184L)).andExpect(jsonPath("$.lastBootAt").value("2026-12-22T08:00:00Z"))
                .andExpect(jsonPath("$.printers", hasSize(0)));
        // création + changement de nom, sans auteur humain
        get("/api/equipment/" + id + "/history", tech).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].newValue").value("PC-NEW")).andExpect(jsonPath("$[0].actor").isEmpty());
        call(HttpMethod.DELETE, "/api/equipment/" + id, adminToken(), null).andExpect(status().isNoContent());
    }

    @Test
    void manualRecordIsAdoptedByItsSerialNumber() throws Exception {
        String tech = account(Role.TECHNICIEN).token();
        long id = id(call(HttpMethod.POST, "/api/equipment", tech, equipmentJson("AG-MANUAL", "", "EN_MAINTENANCE")));
        get("/api/equipment/" + id + "/details", tech).andExpect(status().isNotFound());
        report(AGENT_KEY, "machine-2", "ag-manual", "PC-2").andExpect(jsonPath("$.equipmentId").value(id));
        get("/api/equipment/" + id, tech).andExpect(jsonPath("$.brand").value("Dell")).andExpect(jsonPath("$.state").value("EN_MAINTENANCE"));
        // Un autre poste avec le même numéro de série ne remplace pas le premier.
        report(AGENT_KEY, "machine-3", "AG-MANUAL", "PC-3").andExpect(status().isConflict());
    }

    @Test
    void agentRouteOnlyAcceptsTheAgentKey() throws Exception {
        report(null, "machine-4", "AG-4", "PC-4").andExpect(status().isUnauthorized());
        report("wrong-key", "machine-4", "AG-4", "PC-4").andExpect(status().isUnauthorized());
        call(HttpMethod.POST, "/api/agent/reports", adminToken(), "{}").andExpect(status().isUnauthorized());
        report(AGENT_KEY, "", "AG-4", "PC-4").andExpect(status().isBadRequest());
        // La clé ne donne accès à rien d'autre.
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/equipment")
                .header("X-Agent-Key", AGENT_KEY)).andExpect(status().isUnauthorized());
        long id = equipment(account(Role.TECHNICIEN).token());
        get("/api/equipment/" + id + "/details", account(Role.UTILISATEUR).token()).andExpect(status().isForbidden());
    }

    @Test
    void userScanAssignsTheComputerAndWorksOnce() throws Exception {
        Account user = account(Role.UTILISATEUR);
        var scan = call(HttpMethod.POST, "/api/my-computer/scans", user.token(), null).andExpect(status().isCreated());
        String code = read(scan, "$.code");
        String path = "/api/my-computer/scans/" + id(scan);
        get(path, user.token()).andExpect(jsonPath("$.completed").value(false));
        get(path, account(Role.UTILISATEUR).token()).andExpect(status().isNotFound());

        int id = read(scanReport(code, "scan-1", "SC-1").andExpect(status().isOk()), "$.equipmentId");
        scanReport(code, "scan-1", "SC-1").andExpect(status().isUnauthorized());
        get(path, user.token()).andExpect(jsonPath("$.completed").value(true));
        get("/api/my-computer", user.token()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id)).andExpect(jsonPath("$[0].details.software[0].name").value("7-Zip"));
        get("/api/equipment/" + id, adminToken()).andExpect(jsonPath("$.assignedUser.id").value(user.id()));

        // Un autre utilisateur ne peut ni voir ni modifier ce poste ; son code reste utilisable pour le sien.
        Account other = account(Role.UTILISATEUR);
        String otherCode = read(call(HttpMethod.POST, "/api/my-computer/scans", other.token(), null), "$.code");
        scanReport(otherCode, "scan-1", "SC-1").andExpect(status().isConflict());
        get("/api/my-computer", other.token()).andExpect(jsonPath("$", hasSize(0)));
        scanReport(otherCode, "scan-2", "SC-2").andExpect(status().isOk());
    }

    @Test
    void scanCodeIsCancelledByANewScanAndDownloadHasNoSharedKey() throws Exception {
        String token = account(Role.UTILISATEUR).token();
        String first = read(call(HttpMethod.POST, "/api/my-computer/scans", token, null), "$.code");
        call(HttpMethod.POST, "/api/my-computer/scans", token, null).andExpect(status().isCreated());
        scanReport(first, "scan-3", "SC-3").andExpect(status().isUnauthorized());
        report(AGENT_KEY, "scan-3", "SC-3", "PC").andExpect(status().isOk());

        get("/api/my-computer/agent", null).andExpect(status().isUnauthorized());
        byte[] zip = get("/api/my-computer/agent", token).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var in = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip))) {
            assertEquals("HelpDeskAgent.exe", in.getNextEntry().getName());
            assertEquals("HelpDeskAgent.exe.config", in.getNextEntry().getName());
            String config = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(config.contains("value=\"http://localhost\""), config);
            assertFalse(config.contains("AgentKey"));
        }
    }

    private ResultActions scanReport(String code, String machineId, String serial) throws Exception {
        return mvc.perform(post("/api/agent/scans").contentType(MediaType.APPLICATION_JSON).header("X-Scan-Code", code)
                .content(json(machineId, serial, "PC-SCAN")));
    }

    private ResultActions report(String key, String machineId, String serial, String hostname) throws Exception {
        var request = post("/api/agent/reports").contentType(MediaType.APPLICATION_JSON).content(json(machineId, serial, hostname));
        return mvc.perform(key == null ? request : request.header("X-Agent-Key", key));
    }

    private static String json(String machineId, String serial, String hostname) {
        return """
                {"machineId":"%s","type":"ORDINATEUR_FIXE","brand":"HP","model":"Elite","serialNumber":"%s","hostname":"%s",
                 "ipAddress":"10.0.0.5","operatingSystem":"Windows 11 Pro","details":{"agentVersion":"1.0.0",
                 "memoryBytes":17179869184,"lastBootAt":"2026-12-22T08:00:00Z","software":[{"name":"7-Zip","version":"24.09"}]}}"""
                .formatted(machineId, serial, hostname);
    }
}
