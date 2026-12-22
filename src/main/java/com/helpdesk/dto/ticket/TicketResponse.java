package com.helpdesk.dto.ticket;

import com.helpdesk.dto.category.CategoryResponse;
import com.helpdesk.dto.equipment.EquipmentSummary;
import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.enums.TicketPriority;
import com.helpdesk.enums.TicketStatus;
import java.time.Instant;
import java.util.List;

public record TicketResponse(Long id, String reference, String title, String description, TicketPriority priority,
                             TicketStatus status, CategoryResponse category, UserSummary requester,
                             UserSummary assignee, EquipmentSummary equipment, Instant createdAt, Instant updatedAt,
                             Instant resolvedAt, Instant closedAt, List<TicketStatus> allowedStatuses) {
}
