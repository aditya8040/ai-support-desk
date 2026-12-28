package com.aditya.supportdesk.common.events;

/**
 * The AI service's reading of a ticket. When the model could not classify it, {@code category} is
 * {@code UNCLASSIFIED}, {@code priority} and {@code summary} are null, and {@code classified} is false.
 */
public record TicketEnrichedEvent(Long ticketId, String category, String priority, String summary, boolean classified) {

    public static final String UNCLASSIFIED = "UNCLASSIFIED";

    public static TicketEnrichedEvent unclassified(Long ticketId) {
        return new TicketEnrichedEvent(ticketId, UNCLASSIFIED, null, null, false);
    }
}
