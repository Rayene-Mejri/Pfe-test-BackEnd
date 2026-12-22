package com.helpdesk.dto.ticket;

/** {@code assigneeId} nul : retire l'attribution. */
public record TicketAssignRequest(Long assigneeId) {
}
