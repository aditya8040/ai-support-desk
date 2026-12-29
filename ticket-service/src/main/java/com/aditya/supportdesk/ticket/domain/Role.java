package com.aditya.supportdesk.ticket.domain;

public enum Role {
    CUSTOMER,
    AGENT,
    ADMIN;

    public boolean isStaff() {
        return this == AGENT || this == ADMIN;
    }
}
