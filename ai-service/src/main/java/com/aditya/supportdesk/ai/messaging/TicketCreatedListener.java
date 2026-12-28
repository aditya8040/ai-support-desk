package com.aditya.supportdesk.ai.messaging;

import com.aditya.supportdesk.ai.processing.TicketProcessingService;
import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class TicketCreatedListener {

    private final TicketProcessingService processing;

    TicketCreatedListener(TicketProcessingService processing) {
        this.processing = processing;
    }

    @KafkaListener(topics = Topics.TICKET_CREATED)
    void on(TicketCreatedEvent event) {
        processing.receive(event);
    }
}
