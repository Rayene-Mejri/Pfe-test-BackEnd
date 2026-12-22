package com.helpdesk.dto.equipment;

import com.helpdesk.enums.EquipmentType;

public record EquipmentSummary(Long id, EquipmentType type, String label, String hostname) {
}
