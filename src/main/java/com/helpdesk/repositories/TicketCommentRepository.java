package com.helpdesk.repositories;

import com.helpdesk.entities.TicketComment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketCommentRepository extends JpaRepository<TicketComment, Long> {

    @EntityGraph(attributePaths = "author")
    List<TicketComment> findByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);

    @EntityGraph(attributePaths = "author")
    List<TicketComment> findByTicketIdAndInternalFalseOrderByCreatedAtAscIdAsc(Long ticketId);
}
