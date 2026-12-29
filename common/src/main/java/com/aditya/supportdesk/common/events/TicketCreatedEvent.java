package com.aditya.supportdesk.common.events;

import java.time.Instant;

public record TicketCreatedEvent(
        Long ticketId, String title, String description, String createdBy, Instant createdAt) {}
