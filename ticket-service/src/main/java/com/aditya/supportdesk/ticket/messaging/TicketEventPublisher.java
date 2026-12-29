package com.aditya.supportdesk.ticket.messaging;

import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.TicketUpdatedEvent;
import com.aditya.supportdesk.common.events.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends ticket events to Kafka once the database transaction has committed, so consumers never see
 * a ticket that was rolled back. Events are keyed by ticket id to keep each ticket's events in order.
 */
@Component
class TicketEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TicketEventPublisher.class);

    private final KafkaTemplate<String, Object> kafka;

    TicketEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener
    void on(TicketCreatedEvent event) {
        send(Topics.TICKET_CREATED, event.ticketId(), event);
    }

    @TransactionalEventListener
    void on(TicketUpdatedEvent event) {
        send(Topics.TICKET_UPDATED, event.ticketId(), event);
    }

    private void send(String topic, Long ticketId, Object event) {
        kafka.send(topic, String.valueOf(ticketId), event).whenComplete((result, error) -> {
            if (error != null) {
                log.error("Failed to publish {} for ticket {}", topic, ticketId, error);
            }
        });
    }
}
