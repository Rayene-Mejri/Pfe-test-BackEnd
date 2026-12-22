package com.helpdesk.dto.dashboard;

import com.helpdesk.dto.ticket.TicketResponse;
import java.util.List;

/**
 * Pour un UTILISATEUR, tout est limité à ses propres tickets et équipements,
 * et {@code technicianWorkload} est vide.
 */
public record DashboardResponse(long activeTickets, long unassignedTickets, long criticalTickets, long resolvedTickets,
                                Double averageResolutionHours, long totalEquipment,
                                List<CountItem> ticketsByStatus, List<CountItem> activeByPriority,
                                List<CountItem> ticketsByCategory, List<CountItem> equipmentByState,
                                List<CountItem> technicianWorkload, List<DailyCount> activity,
                                List<TicketResponse> recentTickets) {
}
