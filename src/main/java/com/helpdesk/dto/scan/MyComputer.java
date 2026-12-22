package com.helpdesk.dto.scan;

import com.helpdesk.dto.agent.AgentDetails;
import com.helpdesk.enums.EquipmentType;
import java.time.Instant;

/** Vue de l'utilisateur : sans les notes ni l'historique, réservés à l'équipe IT. */
public record MyComputer(Long id, EquipmentType type, String brand, String model, String serialNumber, String hostname,
                         String ipAddress, String operatingSystem, Instant lastSeenAt, AgentDetails details) {
}
