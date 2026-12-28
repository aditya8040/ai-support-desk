package com.aditya.supportdesk.ticket.service;

import com.aditya.supportdesk.ticket.domain.TicketStatus;

public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(TicketStatus from, TicketStatus to) {
        super("Cannot change ticket status from " + from + " to " + to);
    }
}
