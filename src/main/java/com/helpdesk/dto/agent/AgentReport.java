package com.helpdesk.dto.agent;

import com.helpdesk.dto.equipment.IpAddress;
import com.helpdesk.enums.EquipmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** État d'un poste. {@code machineId} l'identifie d'un rapport à l'autre, même s'il est renommé. */
public record AgentReport(@NotBlank @Size(max = 150) String machineId,
                          @NotNull EquipmentType type,
                          @NotBlank @Size(max = 80) String brand,
                          @NotBlank @Size(max = 120) String model,
                          @NotBlank @Size(max = 100) String serialNumber,
                          @NotBlank @Size(max = 253) String hostname,
                          @IpAddress String ipAddress,
                          @Size(max = 120) String operatingSystem,
                          @NotNull AgentDetails details) {
}
