package com.aditya.supportdesk.common.events;

import java.time.Instant;

public record TicketUpdatedEvent(Long ticketId, String status, String priority, Instant updatedAt) {}
