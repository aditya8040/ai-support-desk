package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import java.time.Instant;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketStatus status,
        TicketPriority priority,
        String category,
        String summary,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(
                t.getId(),
                t.getTitle(),
                t.getDescription(),
                t.getStatus(),
                t.getPriority(),
                t.getCategory(),
                t.getSummary(),
                t.getCreatedBy(),
                t.getCreatedAt(),
                t.getUpdatedAt());
    }
}
