package com.helpdesk.dto.equipment;

import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.EquipmentType;

public record EquipmentFilter(String q, EquipmentType type, EquipmentState state, Long locationId, Long assignedUserId) {
}
