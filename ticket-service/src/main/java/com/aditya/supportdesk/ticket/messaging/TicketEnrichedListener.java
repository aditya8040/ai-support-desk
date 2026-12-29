package com.aditya.supportdesk.ticket.messaging;

import com.aditya.supportdesk.common.events.TicketEnrichedEvent;
import com.aditya.supportdesk.common.events.Topics;
import com.aditya.supportdesk.ticket.service.TicketService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class TicketEnrichedListener {

    private final TicketService tickets;

    TicketEnrichedListener(TicketService tickets) {
        this.tickets = tickets;
    }

    @KafkaListener(topics = Topics.TICKET_ENRICHED)
    void on(TicketEnrichedEvent event) {
        tickets.applyEnrichment(event);
    }
}
