package com.helpdesk.mappers;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.equipment.EquipmentResponse;
import com.helpdesk.dto.equipment.EquipmentSummary;
import com.helpdesk.entities.Equipment;
import com.helpdesk.entities.EquipmentHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EquipmentMapper {

    private final UserMapper userMapper;
    private final LocationMapper locationMapper;

    public EquipmentResponse toResponse(Equipment e) {
        return new EquipmentResponse(e.getId(), e.getType(), e.getBrand(), e.getModel(), e.getSerialNumber(),
                e.getHostname(), e.getIpAddress(), e.getOperatingSystem(), e.getState(),
                locationMapper.toResponse(e.getLocation()), userMapper.toSummary(e.getAssignedUser()),
                e.getPurchaseDate(), e.getWarrantyEnd(), e.getNotes(), e.getSource(), e.getLastSeenAt(),
                e.getCreatedAt(), e.getUpdatedAt());
    }

    public EquipmentSummary toSummary(Equipment e) {
        return e == null ? null : new EquipmentSummary(e.getId(), e.getType(), e.getLabel(), e.getHostname());
    }

    public HistoryResponse toHistory(EquipmentHistory h) {
        return new HistoryResponse(h.getId(), h.getAction(), h.getField(), h.getOldValue(), h.getNewValue(),
                userMapper.toSummary(h.getActor()), h.getCreatedAt());
    }
}
