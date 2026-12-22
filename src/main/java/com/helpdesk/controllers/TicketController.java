package com.helpdesk.controllers;

import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.ticket.CommentRequest;
import com.helpdesk.dto.ticket.CommentResponse;
import com.helpdesk.dto.ticket.TicketAssignRequest;
import com.helpdesk.dto.ticket.TicketCreateRequest;
import com.helpdesk.dto.ticket.TicketFilter;
import com.helpdesk.dto.ticket.TicketResponse;
import com.helpdesk.dto.ticket.TicketStatusRequest;
import com.helpdesk.dto.ticket.TicketUpdateRequest;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.TicketService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tickets")
@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    public PageResponse<TicketResponse> search(@ParameterObject TicketFilter filter,
                                               @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
                                               @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.search(filter, pageable, actor);
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.get(id, actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody TicketCreateRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.create(request, actor);
    }

    @PutMapping("/{id}")
    public TicketResponse update(@PathVariable Long id, @Valid @RequestBody TicketUpdateRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.update(id, request, actor);
    }

    @PatchMapping("/{id}/assignment")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIEN')")
    public TicketResponse assign(@PathVariable Long id, @RequestBody TicketAssignRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.assign(id, request.assigneeId(), actor);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse changeStatus(@PathVariable Long id, @Valid @RequestBody TicketStatusRequest request,
                                       @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.changeStatus(id, request.status(), actor);
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> comments(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.comments(id, actor);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody CommentRequest request,
                                      @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.addComment(id, request, actor);
    }

    @GetMapping("/{id}/history")
    public List<HistoryResponse> history(@PathVariable Long id, @AuthenticationPrincipal AuthenticatedUser actor) {
        return ticketService.history(id, actor);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        ticketService.delete(id);
    }
}
