package com.helpdesk.serviceimpl;

import com.helpdesk.dto.dashboard.CountItem;
import com.helpdesk.dto.dashboard.DailyCount;
import com.helpdesk.dto.dashboard.DashboardResponse;
import com.helpdesk.dto.ticket.TicketResponse;
import com.helpdesk.entities.Ticket;
import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.TicketPriority;
import com.helpdesk.enums.TicketStatus;
import com.helpdesk.mappers.TicketMapper;
import com.helpdesk.repositories.EquipmentRepository;
import com.helpdesk.repositories.TicketRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.DashboardService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final Set<TicketStatus> ACTIVE = Set.of(TicketStatus.OUVERT, TicketStatus.EN_COURS, TicketStatus.EN_ATTENTE);
    private static final int ACTIVITY_DAYS = 14;

    private final TicketRepository ticketRepository;
    private final EquipmentRepository equipmentRepository;
    private final TicketMapper ticketMapper;

    @Value("${app.time-zone}")
    private ZoneId zone;

    @Override
    public DashboardResponse get(AuthenticatedUser user) {
        Long scope = user.isStaff() ? null : user.id();
        List<CountItem> byStatus = complete(ticketRepository.countByStatus(scope), TicketStatus.values());
        List<CountItem> byPriority = complete(ticketRepository.countByPriority(ACTIVE, scope), TicketPriority.values());
        List<CountItem> byState = complete(equipmentRepository.countByState(scope), EquipmentState.values());
        long active = byStatus.stream().filter(i -> ACTIVE.contains(TicketStatus.valueOf(i.label()))).mapToLong(CountItem::count).sum();

        Specification<Ticket> visible = (root, query, cb) ->
                scope == null ? cb.conjunction() : cb.equal(root.get("requester").get("id"), scope);
        List<TicketResponse> recent = ticketRepository
                .findAll(visible, PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "createdAt", "id")))
                .map(t -> ticketMapper.toResponse(t, user)).getContent();

        return new DashboardResponse(active,
                ticketRepository.countUnassigned(ACTIVE, scope),
                count(byPriority, TicketPriority.CRITIQUE),
                count(byStatus, TicketStatus.RESOLU),
                ticketRepository.averageResolutionHours(scope),
                byState.stream().mapToLong(CountItem::count).sum(),
                byStatus, byPriority,
                items(ticketRepository.countByCategory(scope)),
                byState,
                user.isStaff() ? items(ticketRepository.countByAssignee(ACTIVE)) : List.of(),
                activity(scope), recent);
    }

    private List<DailyCount> activity(Long scope) {
        LocalDate today = LocalDate.now(zone);
        LocalDate first = today.minusDays(ACTIVITY_DAYS - 1L);
        Instant from = first.atStartOfDay(zone).toInstant();
        Map<LocalDate, Long> created = perDay(ticketRepository.findCreationDates(from, scope));
        Map<LocalDate, Long> resolved = perDay(ticketRepository.findResolutionDates(from, scope));
        return first.datesUntil(today.plusDays(1))
                .map(d -> new DailyCount(d, created.getOrDefault(d, 0L), resolved.getOrDefault(d, 0L))).toList();
    }

    private Map<LocalDate, Long> perDay(List<Instant> instants) {
        return instants.stream().collect(Collectors.groupingBy(i -> LocalDate.ofInstant(i, zone), Collectors.counting()));
    }

    private static List<CountItem> items(List<Object[]> rows) {
        return rows.stream().map(r -> new CountItem(r[0].toString(), (Long) r[1])).toList();
    }

    /** Ajoute les valeurs absentes avec un compteur à zéro, dans l'ordre de l'énumération. */
    private static List<CountItem> complete(List<Object[]> rows, Enum<?>[] values) {
        Map<String, Long> counts = items(rows).stream().collect(Collectors.toMap(CountItem::label, CountItem::count));
        return Arrays.stream(values).map(v -> new CountItem(v.name(), counts.getOrDefault(v.name(), 0L))).toList();
    }

    private static long count(List<CountItem> items, Enum<?> value) {
        return items.stream().filter(i -> i.label().equals(value.name())).mapToLong(CountItem::count).sum();
    }
}
