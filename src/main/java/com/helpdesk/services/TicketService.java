package com.helpdesk.services;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.ticket.CommentRequest;
import com.helpdesk.dto.ticket.CommentResponse;
import com.helpdesk.dto.ticket.TicketCreateRequest;
import com.helpdesk.dto.ticket.TicketFilter;
import com.helpdesk.dto.ticket.TicketResponse;
import com.helpdesk.dto.ticket.TicketUpdateRequest;
import com.helpdesk.enums.TicketStatus;
import com.helpdesk.security.AuthenticatedUser;
import java.util.List;
import org.springframework.data.domain.Pageable;

/** Un UTILISATEUR n'accède qu'à ses propres tickets ; ceux des autres sont signalés comme introuvables. */
public interface TicketService {

    PageResponse<TicketResponse> search(TicketFilter filter, Pageable pageable, AuthenticatedUser actor);

    TicketResponse get(Long id, AuthenticatedUser actor);

    TicketResponse create(TicketCreateRequest request, AuthenticatedUser actor);

    TicketResponse update(Long id, TicketUpdateRequest request, AuthenticatedUser actor);

    TicketResponse assign(Long id, Long assigneeId, AuthenticatedUser actor);

    TicketResponse changeStatus(Long id, TicketStatus status, AuthenticatedUser actor);

    List<CommentResponse> comments(Long id, AuthenticatedUser actor);

    CommentResponse addComment(Long id, CommentRequest request, AuthenticatedUser actor);

    List<HistoryResponse> history(Long id, AuthenticatedUser actor);

    void delete(Long id);
}
