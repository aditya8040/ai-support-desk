package com.aditya.supportdesk.ticket.service;

import com.aditya.supportdesk.ticket.domain.Comment;
import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.repository.CommentRepository;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    public Ticket create(String title, String description, String createdBy) {
        return tickets.save(new Ticket(title, description, createdBy));
    }

    public Ticket get(Long id) {
        return tickets.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }

    public Page<Ticket> search(TicketStatus status, TicketPriority priority, Pageable pageable) {
        return tickets.search(status, priority, pageable);
    }

    @Transactional
    public Ticket changeStatus(Long id, TicketStatus newStatus) {
        Ticket ticket = get(id);
        if (ticket.getStatus() == TicketStatus.CLOSED && newStatus != TicketStatus.CLOSED) {
            throw new InvalidStatusChangeException(ticket.getStatus(), newStatus);
        }
        ticket.setStatus(newStatus);
        return ticket;
    }

    @Transactional
    public Ticket changePriority(Long id, TicketPriority priority) {
        Ticket ticket = get(id);
        ticket.setPriority(priority);
        return ticket;
    }

    @Transactional
    public Comment addComment(Long ticketId, String author, String body) {
        Ticket ticket = get(ticketId);
        Comment comment = ticket.addComment(author, body);
        return comments.save(comment);
    }

    public List<Comment> commentsFor(Long ticketId) {
        get(ticketId);
        return comments.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }
}
