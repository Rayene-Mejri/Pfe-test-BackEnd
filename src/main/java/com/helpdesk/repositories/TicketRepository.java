package com.helpdesk.repositories;

import com.helpdesk.entities.Ticket;
import com.helpdesk.enums.TicketStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Dans les requêtes statistiques, {@code requesterId} nul signifie « tous les demandeurs ». */
public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"category", "requester", "assignee", "equipment"})
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

    @Query("""
            select t.status, count(t) from Ticket t
            where :requesterId is null or t.requester.id = :requesterId
            group by t.status""")
    List<Object[]> countByStatus(@Param("requesterId") Long requesterId);

    @Query("""
            select t.priority, count(t) from Ticket t
            where t.status in :statuses and (:requesterId is null or t.requester.id = :requesterId)
            group by t.priority""")
    List<Object[]> countByPriority(@Param("statuses") Collection<TicketStatus> statuses, @Param("requesterId") Long requesterId);

    @Query("""
            select c.name, count(t) from Ticket t join t.category c
            where :requesterId is null or t.requester.id = :requesterId
            group by c.name order by count(t) desc, c.name""")
    List<Object[]> countByCategory(@Param("requesterId") Long requesterId);

    @Query("""
            select concat(a.firstName, ' ', a.lastName), count(t) from Ticket t join t.assignee a
            where t.status in :statuses
            group by a.id, a.firstName, a.lastName order by count(t) desc, a.lastName""")
    List<Object[]> countByAssignee(@Param("statuses") Collection<TicketStatus> statuses);

    @Query("""
            select count(t) from Ticket t
            where t.assignee is null and t.status in :statuses
              and (:requesterId is null or t.requester.id = :requesterId)""")
    long countUnassigned(@Param("statuses") Collection<TicketStatus> statuses, @Param("requesterId") Long requesterId);

    @Query("""
            select t.createdAt from Ticket t
            where t.createdAt >= :from and (:requesterId is null or t.requester.id = :requesterId)""")
    List<Instant> findCreationDates(@Param("from") Instant from, @Param("requesterId") Long requesterId);

    @Query("""
            select t.resolvedAt from Ticket t
            where t.resolvedAt >= :from and (:requesterId is null or t.requester.id = :requesterId)""")
    List<Instant> findResolutionDates(@Param("from") Instant from, @Param("requesterId") Long requesterId);

    @Query(value = """
            select cast(avg(extract(epoch from (resolved_at - created_at)) / 3600) as double precision) from tickets
            where resolved_at is not null and (cast(:requesterId as bigint) is null or requester_id = :requesterId)""",
            nativeQuery = true)
    Double averageResolutionHours(@Param("requesterId") Long requesterId);
}
