package com.helpdesk.mappers;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.ticket.CommentResponse;
import com.helpdesk.dto.ticket.TicketResponse;
import com.helpdesk.entities.Ticket;
import com.helpdesk.entities.TicketComment;
import com.helpdesk.entities.TicketHistory;
import com.helpdesk.enums.TicketStatus;
import com.helpdesk.security.AuthenticatedUser;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TicketMapper {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final EquipmentMapper equipmentMapper;

    /** Les transitions renvoyées dépendent de l'appelant : l'interface n'a pas à dupliquer les règles. */
    public TicketResponse toResponse(Ticket t, AuthenticatedUser viewer) {
        Set<TicketStatus> allowed = viewer.isStaff() ? t.getStatus().nextForStaff() : t.getStatus().nextForRequester();
        return new TicketResponse(t.getId(), t.getReference(), t.getTitle(), t.getDescription(), t.getPriority(),
                t.getStatus(), categoryMapper.toResponse(t.getCategory()), userMapper.toSummary(t.getRequester()),
                userMapper.toSummary(t.getAssignee()), equipmentMapper.toSummary(t.getEquipment()),
                t.getCreatedAt(), t.getUpdatedAt(), t.getResolvedAt(), t.getClosedAt(),
                allowed.stream().sorted().toList());
    }

    public CommentResponse toComment(TicketComment c) {
        return new CommentResponse(c.getId(), c.getContent(), c.isInternal(), userMapper.toSummary(c.getAuthor()),
                c.getCreatedAt());
    }

    public HistoryResponse toHistory(TicketHistory h) {
        return new HistoryResponse(h.getId(), h.getAction(), h.getField(), h.getOldValue(), h.getNewValue(),
                userMapper.toSummary(h.getActor()), h.getCreatedAt());
    }
}
