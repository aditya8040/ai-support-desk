package com.aditya.supportdesk.ticket.repository;

import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Query("""
            select t from Ticket t
            where (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (:createdBy is null or t.createdBy = :createdBy)
            """)
    Page<Ticket> search(
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("createdBy") String createdBy,
            Pageable pageable);
}
