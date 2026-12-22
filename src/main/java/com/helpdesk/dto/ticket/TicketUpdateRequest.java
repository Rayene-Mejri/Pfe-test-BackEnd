package com.helpdesk.dto.ticket;

import com.helpdesk.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TicketUpdateRequest(@NotBlank @Size(max = 150) String title,
                                  @NotBlank @Size(max = 10000) String description,
                                  @NotNull TicketPriority priority,
                                  @NotNull Long categoryId,
                                  Long equipmentId) {
}
