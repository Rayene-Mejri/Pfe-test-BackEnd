package com.helpdesk.services;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.equipment.EquipmentFilter;
import com.helpdesk.dto.equipment.EquipmentRequest;
import com.helpdesk.dto.equipment.EquipmentResponse;
import com.helpdesk.dto.equipment.EquipmentSummary;
import com.helpdesk.security.AuthenticatedUser;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface EquipmentService {

    PageResponse<EquipmentResponse> search(EquipmentFilter filter, Pageable pageable);

    List<EquipmentSummary> assignedTo(AuthenticatedUser user);

    EquipmentResponse get(Long id);

    EquipmentResponse create(EquipmentRequest request, AuthenticatedUser actor);

    EquipmentResponse update(Long id, EquipmentRequest request, AuthenticatedUser actor);

    EquipmentResponse assign(Long id, Long userId, AuthenticatedUser actor);

    List<HistoryResponse> history(Long id);

    void delete(Long id);
}
