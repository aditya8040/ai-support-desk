package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.TicketPriority;
import jakarta.validation.constraints.NotNull;

public record UpdatePriorityRequest(@NotNull TicketPriority priority) {}
