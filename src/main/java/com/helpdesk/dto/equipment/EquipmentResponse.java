package com.helpdesk.dto.equipment;

import com.helpdesk.dto.location.LocationResponse;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.enums.EquipmentSource;
import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.EquipmentType;
import java.time.Instant;
import java.time.LocalDate;

public record EquipmentResponse(Long id, EquipmentType type, String brand, String model, String serialNumber,
                                String hostname, String ipAddress, String operatingSystem, EquipmentState state,
                                LocationResponse location, UserSummary assignedUser, LocalDate purchaseDate,
                                LocalDate warrantyEnd, String notes, EquipmentSource source, Instant lastSeenAt,
                                Instant createdAt, Instant updatedAt) {
}
