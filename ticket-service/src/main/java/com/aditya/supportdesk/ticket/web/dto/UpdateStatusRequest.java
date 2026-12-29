package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull TicketStatus status) {}
