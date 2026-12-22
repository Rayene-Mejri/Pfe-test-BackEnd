package com.helpdesk.dto.ticket;

import com.helpdesk.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record TicketStatusRequest(@NotNull TicketStatus status) {
}
