package com.aditya.supportdesk.ticket.service;

import com.aditya.supportdesk.ticket.domain.Comment;
import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.repository.CommentRepository;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import com.aditya.supportdesk.ticket.security.CurrentUser;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Customers only see and comment on their own tickets; agents and admins see all of them. A ticket
 * that belongs to someone else is reported as not found, so its existence is not revealed.
 */
@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository tickets;
    private final CommentRepository comments;

    public TicketService(TicketRepository tickets, CommentRepository comments) {
        this.tickets = tickets;
        this.comments = comments;
    }

    @Transactional
    public Ticket create(String title, String description, CurrentUser user) {
        return tickets.save(new Ticket(title, description, user.email()));
    }

    public Ticket get(Long id, CurrentUser user) {
        return tickets.findById(id)
                .filter(ticket -> user.isStaff() || ticket.getCreatedBy().equals(user.email()))
                .orElseThrow(() -> new TicketNotFoundException(id));
    }

    public Page<Ticket> search(TicketStatus status, TicketPriority priority, CurrentUser user, Pageable pageable) {
        String createdBy = user.isStaff() ? null : user.email();
        return tickets.search(status, priority, createdBy, pageable);
    }

    @Transactional
    public Ticket changeStatus(Long id, TicketStatus newStatus, CurrentUser user) {
        Ticket ticket = get(id, user);
        if (ticket.getStatus() == TicketStatus.CLOSED && newStatus != TicketStatus.CLOSED) {
            throw new InvalidStatusChangeException(ticket.getStatus(), newStatus);
        }
        ticket.setStatus(newStatus);
        return ticket;
    }

    @Transactional
    public Ticket changePriority(Long id, TicketPriority priority, CurrentUser user) {
        Ticket ticket = get(id, user);
        ticket.setPriority(priority);
        return ticket;
    }

    @Transactional
    public Comment addComment(Long ticketId, String body, CurrentUser user) {
        Ticket ticket = get(ticketId, user);
        return comments.save(ticket.addComment(user.email(), body));
    }

    public List<Comment> commentsFor(Long ticketId, CurrentUser user) {
        get(ticketId, user);
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }
}
