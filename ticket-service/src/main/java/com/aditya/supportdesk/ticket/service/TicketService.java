package com.aditya.supportdesk.ticket.service;

import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.TicketEnrichedEvent;
import com.aditya.supportdesk.common.events.TicketUpdatedEvent;
import com.aditya.supportdesk.ticket.domain.Comment;
import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.repository.CommentRepository;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import com.aditya.supportdesk.ticket.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository tickets, CommentRepository comments, ApplicationEventPublisher events) {
        this.tickets = tickets;
        this.comments = comments;
        this.events = events;
    }

    @Transactional
    public Ticket create(String title, String description, CurrentUser user) {
        Ticket ticket = tickets.save(new Ticket(title, description, user.email()));
        events.publishEvent(new TicketCreatedEvent(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCreatedBy(),
                ticket.getCreatedAt()));
        return ticket;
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
        publishUpdated(ticket);
        return ticket;
    }

    @Transactional
    public Ticket changePriority(Long id, TicketPriority priority, CurrentUser user) {
        Ticket ticket = get(id, user);
        ticket.setPriority(priority);
        publishUpdated(ticket);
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

    /**
     * Applies the AI service's category, summary and draft reply. The AI's priority is only used while the
     * ticket has none, so it never overrides a priority an agent has set.
     */
    @Transactional
    public void applyEnrichment(TicketEnrichedEvent enrichment) {
        tickets.findById(enrichment.ticketId()).ifPresent(ticket -> {
            ticket.setCategory(enrichment.category());
            ticket.setSummary(enrichment.summary());
            ticket.setSuggestion(enrichment.suggestedReply(), enrichment.sources());
            if (enrichment.priority() != null && ticket.getPriority() == TicketPriority.UNSET) {
                ticket.setPriority(TicketPriority.valueOf(enrichment.priority()));
            }
        });
    }

    private void publishUpdated(Ticket ticket) {
        events.publishEvent(new TicketUpdatedEvent(
                ticket.getId(), ticket.getStatus().name(), ticket.getPriority().name(), Instant.now()));
    }
}
