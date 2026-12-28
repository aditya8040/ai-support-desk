package com.aditya.supportdesk.ticket.web.dto;

import com.aditya.supportdesk.ticket.domain.Ticket;
import java.util.List;

/** The AI-drafted reply for agents to review, with the help articles it was based on. */
public record SuggestionResponse(Long ticketId, String suggestedReply, List<String> sources) {

    public static SuggestionResponse from(Ticket ticket) {
        return new SuggestionResponse(ticket.getId(), ticket.getSuggestedReply(), ticket.getSuggestionSources());
    }
}
