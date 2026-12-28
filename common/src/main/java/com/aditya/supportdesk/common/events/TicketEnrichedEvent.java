package com.aditya.supportdesk.common.events;

import java.util.List;

/**
 * The AI service's reading of a ticket. When the model could not classify it, {@code category} is
 * {@code UNCLASSIFIED}, {@code priority} and {@code summary} are null, and {@code classified} is false.
 * {@code suggestedReply} is a draft for agents, grounded in the help articles listed in {@code sources};
 * it is null when no draft could be written.
 */
public record TicketEnrichedEvent(
        Long ticketId,
        String category,
        String priority,
        String summary,
        boolean classified,
        String suggestedReply,
        List<String> sources) {

    public static final String UNCLASSIFIED = "UNCLASSIFIED";

    public static TicketEnrichedEvent unclassified(Long ticketId) {
        return new TicketEnrichedEvent(ticketId, UNCLASSIFIED, null, null, false, null, List.of());
    }
}
