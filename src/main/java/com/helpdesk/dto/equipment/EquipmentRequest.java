package com.helpdesk.dto.equipment;

import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.EquipmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record EquipmentRequest(@NotNull EquipmentType type,
                               @NotBlank @Size(max = 80) String brand,
                               @NotBlank @Size(max = 120) String model,
                               @NotBlank @Size(max = 100) String serialNumber,
                               @Size(max = 253)
                               @Pattern(regexp = "^$|^[A-Za-z0-9]([A-Za-z0-9_.-]*[A-Za-z0-9])?$", message = "invalid hostname")
                               String hostname,
                               @IpAddress String ipAddress,
                               @Size(max = 120) String operatingSystem,
                               @NotNull EquipmentState state,
                               Long locationId,
                               LocalDate purchaseDate,
                               LocalDate warrantyEnd,
                               @Size(max = 1000) String notes) {
}
