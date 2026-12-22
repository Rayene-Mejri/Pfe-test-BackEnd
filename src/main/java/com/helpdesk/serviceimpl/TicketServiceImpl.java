package com.helpdesk.serviceimpl;

import com.helpdesk.config.SortRules;
import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.ticket.CommentRequest;
import com.helpdesk.dto.ticket.CommentResponse;
import com.helpdesk.dto.ticket.TicketCreateRequest;
import com.helpdesk.dto.ticket.TicketFilter;
import com.helpdesk.dto.ticket.TicketResponse;
import com.helpdesk.dto.ticket.TicketUpdateRequest;
import com.helpdesk.entities.Category;
import com.helpdesk.entities.Equipment;
import com.helpdesk.entities.Ticket;
import com.helpdesk.entities.TicketComment;
import com.helpdesk.entities.TicketHistory;
import com.helpdesk.entities.User;
import com.helpdesk.enums.HistoryAction;
import com.helpdesk.enums.TicketStatus;
import com.helpdesk.exceptions.BadRequestException;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.TicketMapper;
import com.helpdesk.repositories.CategoryRepository;
import com.helpdesk.repositories.EquipmentRepository;
import com.helpdesk.repositories.SearchPatterns;
import com.helpdesk.repositories.TicketCommentRepository;
import com.helpdesk.repositories.TicketHistoryRepository;
import com.helpdesk.repositories.TicketRepository;
import com.helpdesk.repositories.UserRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.TicketService;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private static final Set<String> SORTS = Set.of("createdAt", "updatedAt", "title", "resolvedAt");
    private static final Pattern REFERENCE = Pattern.compile("(?i)HD-(\\d{1,18})");

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository commentRepository;
    private final TicketHistoryRepository historyRepository;
    private final CategoryRepository categoryRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final TicketMapper ticketMapper;

    @Override
    public PageResponse<TicketResponse> search(TicketFilter f, Pageable pageable, AuthenticatedUser actor) {
        Specification<Ticket> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (!actor.isStaff()) {
                where.add(cb.equal(root.get("requester").get("id"), actor.id()));
            }
            if (f.q() != null && !f.q().isBlank()) {
                Matcher reference = REFERENCE.matcher(f.q().trim());
                if (reference.matches()) {
                    where.add(cb.equal(root.get("id"), Long.valueOf(reference.group(1))));
                } else {
                    String like = SearchPatterns.contains(f.q());
                    where.add(cb.or(cb.like(cb.lower(root.get("title")), like, SearchPatterns.ESCAPE),
                            cb.like(cb.lower(root.get("description")), like, SearchPatterns.ESCAPE)));
                }
            }
            if (f.status() != null) {
                where.add(cb.equal(root.get("status"), f.status()));
            }
            if (f.priority() != null) {
                where.add(cb.equal(root.get("priority"), f.priority()));
            }
            if (f.categoryId() != null) {
                where.add(cb.equal(root.get("category").get("id"), f.categoryId()));
            }
            if (f.assigneeId() != null) {
                where.add(cb.equal(root.get("assignee").get("id"), f.assigneeId()));
            }
            if (Boolean.TRUE.equals(f.unassigned())) {
                where.add(cb.isNull(root.get("assignee")));
            }
            if (f.requesterId() != null) {
                where.add(cb.equal(root.get("requester").get("id"), f.requesterId()));
            }
            if (f.equipmentId() != null) {
                where.add(cb.equal(root.get("equipment").get("id"), f.equipmentId()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return PageResponse.of(ticketRepository.findAll(spec, SortRules.check(pageable, SORTS)),
                t -> ticketMapper.toResponse(t, actor));
    }

    @Override
    public TicketResponse get(Long id, AuthenticatedUser actor) {
        return ticketMapper.toResponse(find(id, actor), actor);
    }

    @Override
    @Transactional
    public TicketResponse create(TicketCreateRequest r, AuthenticatedUser actor) {
        Long requesterId = r.requesterId() == null ? actor.id() : r.requesterId();
        if (!actor.isStaff() && !requesterId.equals(actor.id())) {
            throw new AccessDeniedException("Creation on behalf of someone else");
        }
        User requester = findUser(requesterId);
        if (!requester.isEnabled()) {
            throw new ConflictException("The requester's account is disabled");
        }
        Ticket ticket = new Ticket();
        ticket.setTitle(r.title().trim());
        ticket.setDescription(r.description().trim());
        ticket.setPriority(r.priority());
        ticket.setCategory(findCategory(r.categoryId()));
        ticket.setRequester(requester);
        ticket.setEquipment(findEquipment(r.equipmentId(), actor));
        ticketRepository.saveAndFlush(ticket);
        record(ticket, actor, HistoryAction.CREATION, null, null, null);
        return ticketMapper.toResponse(ticket, actor);
    }

    @Override
    @Transactional
    public TicketResponse update(Long id, TicketUpdateRequest r, AuthenticatedUser actor) {
        Ticket ticket = find(id, actor);
        requireNotClosed(ticket);
        if (!actor.isStaff()) {
            if (ticket.getStatus() != TicketStatus.OUVERT) {
                throw new ConflictException("Work on this ticket has already started: add a comment instead");
            }
            if (r.priority() != ticket.getPriority()) {
                throw new AccessDeniedException("Priority is managed by the IT team");
            }
        }
        Map<String, Object> before = snapshot(ticket);
        ticket.setTitle(r.title().trim());
        ticket.setDescription(r.description().trim());
        ticket.setPriority(r.priority());
        ticket.setCategory(findCategory(r.categoryId()));
        Long currentEquipment = ticket.getEquipment() == null ? null : ticket.getEquipment().getId();
        if (!Objects.equals(currentEquipment, r.equipmentId())) {
            ticket.setEquipment(findEquipment(r.equipmentId(), actor));
        }
        snapshot(ticket).forEach((field, value) -> {
            if (!Objects.equals(before.get(field), value)) {
                record(ticket, actor, HistoryAction.MODIFICATION, field, before.get(field), value);
            }
        });
        ticketRepository.flush();
        return ticketMapper.toResponse(ticket, actor);
    }

    @Override
    @Transactional
    public TicketResponse assign(Long id, Long assigneeId, AuthenticatedUser actor) {
        Ticket ticket = find(id, actor);
        requireNotClosed(ticket);
        User previous = ticket.getAssignee();
        if (!Objects.equals(previous == null ? null : previous.getId(), assigneeId)) {
            User next = assigneeId == null ? null : findUser(assigneeId);
            if (next != null && (!next.isStaff() || !next.isEnabled())) {
                throw new BadRequestException("A ticket can only be assigned to an active technician or administrator");
            }
            ticket.setAssignee(next);
            record(ticket, actor, HistoryAction.ATTRIBUTION, "technician",
                    previous == null ? null : previous.getFullName(), next == null ? null : next.getFullName());
            ticketRepository.flush();
        }
        return ticketMapper.toResponse(ticket, actor);
    }

    @Override
    @Transactional
    public TicketResponse changeStatus(Long id, TicketStatus status, AuthenticatedUser actor) {
        Ticket ticket = find(id, actor);
        TicketStatus previous = ticket.getStatus();
        Set<TicketStatus> allowed = actor.isStaff() ? previous.nextForStaff() : previous.nextForRequester();
        if (!allowed.contains(status)) {
            throw new ConflictException("This status change is not allowed");
        }
        ticket.setStatus(status);
        switch (status) {
            case RESOLU -> ticket.setResolvedAt(Instant.now());
            case FERME -> ticket.setClosedAt(Instant.now());
            default -> ticket.setResolvedAt(null);
        }
        record(ticket, actor, HistoryAction.STATUT, "status", previous, status);
        ticketRepository.flush();
        return ticketMapper.toResponse(ticket, actor);
    }

    @Override
    public List<CommentResponse> comments(Long id, AuthenticatedUser actor) {
        find(id, actor);
        List<TicketComment> comments = actor.isStaff()
                ? commentRepository.findByTicketIdOrderByCreatedAtAscIdAsc(id)
                : commentRepository.findByTicketIdAndInternalFalseOrderByCreatedAtAscIdAsc(id);
        return comments.stream().map(ticketMapper::toComment).toList();
    }

    @Override
    @Transactional
    public CommentResponse addComment(Long id, CommentRequest request, AuthenticatedUser actor) {
        Ticket ticket = find(id, actor);
        requireNotClosed(ticket);
        if (request.internal() && !actor.isStaff()) {
            throw new AccessDeniedException("Internal notes are for the IT team only");
        }
        TicketComment comment = new TicketComment();
        comment.setTicket(ticket);
        comment.setAuthor(findUser(actor.id()));
        comment.setContent(request.content().trim());
        comment.setInternal(request.internal());
        return ticketMapper.toComment(commentRepository.save(comment));
    }

    @Override
    public List<HistoryResponse> history(Long id, AuthenticatedUser actor) {
        find(id, actor);
        return historyRepository.findByTicketIdOrderByCreatedAtDescIdDesc(id).stream().map(ticketMapper::toHistory).toList();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ticketRepository.delete(ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Ticket", id)));
    }

    private Ticket find(Long id, AuthenticatedUser actor) {
        return ticketRepository.findById(id)
                .filter(t -> actor.isStaff() || t.getRequester().getId().equals(actor.id()))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", id));
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    /** Un UTILISATEUR ne peut associer que les équipements qui lui sont attribués. */
    private Equipment findEquipment(Long id, AuthenticatedUser actor) {
        if (id == null) {
            return null;
        }
        return equipmentRepository.findById(id)
                .filter(e -> actor.isStaff() || (e.getAssignedUser() != null && e.getAssignedUser().getId().equals(actor.id())))
                .orElseThrow(() -> new ResourceNotFoundException("Equipment", id));
    }

    private static void requireNotClosed(Ticket ticket) {
        if (ticket.getStatus() == TicketStatus.FERME) {
            throw new ConflictException("This ticket is closed");
        }
    }

    private static Map<String, Object> snapshot(Ticket t) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("title", t.getTitle());
        values.put("description", t.getDescription());
        values.put("priority", t.getPriority());
        values.put("category", t.getCategory().getName());
        values.put("equipment", t.getEquipment() == null ? null : t.getEquipment().getLabel());
        return values;
    }

    private void record(Ticket ticket, AuthenticatedUser actor, HistoryAction action, String field, Object oldValue, Object newValue) {
        TicketHistory entry = new TicketHistory();
        entry.setTicket(ticket);
        entry.setActor(userRepository.getReferenceById(actor.id()));
        entry.setAction(action);
        entry.setField(field);
        entry.setOldValue(Texts.forHistory(oldValue));
        entry.setNewValue(Texts.forHistory(newValue));
        historyRepository.save(entry);
    }
}
