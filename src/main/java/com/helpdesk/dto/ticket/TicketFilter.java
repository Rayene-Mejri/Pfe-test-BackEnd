package com.helpdesk.dto.ticket;

import com.helpdesk.enums.TicketPriority;
import com.helpdesk.enums.TicketStatus;

public record TicketFilter(String q, TicketStatus status, TicketPriority priority, Long categoryId, Long assigneeId,
                           Boolean unassigned, Long requesterId, Long equipmentId) {
}
