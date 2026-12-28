package com.aditya.supportdesk.ai.processing;

import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketProcessingService {

    private static final Logger log = LoggerFactory.getLogger(TicketProcessingService.class);

    private final TicketProcessingRepository repository;

    public TicketProcessingService(TicketProcessingRepository repository) {
        this.repository = repository;
    }

    /** Idempotent: Kafka may deliver the same event more than once. */
    @Transactional
    public TicketProcessing receive(TicketCreatedEvent event) {
        if (event.ticketId() == null || event.title() == null) {
            throw new IllegalArgumentException("Ticket event is missing ticketId or title");
        }
        return repository.findById(event.ticketId()).orElseGet(() -> {
            log.info("Received ticket {}: {}", event.ticketId(), event.title());
            return repository.save(new TicketProcessing(event.ticketId(), event.title(), event.createdBy()));
        });
    }
}
