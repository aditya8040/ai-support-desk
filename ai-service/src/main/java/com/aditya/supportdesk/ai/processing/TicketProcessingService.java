package com.aditya.supportdesk.ai.processing;

import com.aditya.supportdesk.ai.classification.TicketClassification;
import com.aditya.supportdesk.ai.classification.TicketClassifier;
import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.TicketEnrichedEvent;
import com.aditya.supportdesk.common.events.Topics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Classifies each new ticket once. If the model fails, the ticket is still sent back as
 * UNCLASSIFIED so it is never lost, and an agent can triage it by hand.
 */
@Service
public class TicketProcessingService {

    private static final Logger log = LoggerFactory.getLogger(TicketProcessingService.class);

    private final TicketProcessingRepository repository;
    private final TicketClassifier classifier;
    private final KafkaTemplate<Object, Object> kafka;
    private final TransactionTemplate transaction;

    public TicketProcessingService(
            TicketProcessingRepository repository,
            TicketClassifier classifier,
            KafkaTemplate<Object, Object> kafka,
            TransactionTemplate transaction) {
        this.repository = repository;
        this.classifier = classifier;
        this.kafka = kafka;
        this.transaction = transaction;
    }

    public void process(TicketCreatedEvent event) {
        if (event.ticketId() == null || event.title() == null) {
            throw new IllegalArgumentException("Ticket event is missing ticketId or title");
        }
        TicketProcessing processing = transaction.execute(status -> repository
                .findById(event.ticketId())
                .orElseGet(() ->
                        repository.save(new TicketProcessing(event.ticketId(), event.title(), event.createdBy()))));
        if (processing.getStatus() != ProcessingStatus.RECEIVED) {
            log.debug("Ticket {} already processed, skipping duplicate", event.ticketId());
            return;
        }

        Outcome outcome = classify(event);
        kafka.send(Topics.TICKET_ENRICHED, String.valueOf(event.ticketId()), outcome.event())
                .join();
        transaction.executeWithoutResult(
                status -> repository.findById(event.ticketId()).ifPresent(saved -> saved.markStatus(outcome.status())));
    }

    private Outcome classify(TicketCreatedEvent event) {
        try {
            TicketClassification classification = classifier.classify(event);
            return new Outcome(
                    new TicketEnrichedEvent(
                            event.ticketId(),
                            classification.category().name(),
                            classification.priority().name(),
                            classification.summary(),
                            true),
                    ProcessingStatus.ENRICHED);
        } catch (RuntimeException ex) {
            log.warn("Could not classify ticket {}, sending it as unclassified", event.ticketId(), ex);
            return new Outcome(TicketEnrichedEvent.unclassified(event.ticketId()), ProcessingStatus.FAILED);
        }
    }

    private record Outcome(TicketEnrichedEvent event, ProcessingStatus status) {}
}
