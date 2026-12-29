package com.aditya.supportdesk.common.events;

public final class Topics {

    public static final String TICKET_CREATED = "ticket.created";
    public static final String TICKET_UPDATED = "ticket.updated";
    public static final String TICKET_ENRICHED = "ticket.enriched";
    public static final String DEAD_LETTER_SUFFIX = ".DLT";

    private Topics() {}
}
