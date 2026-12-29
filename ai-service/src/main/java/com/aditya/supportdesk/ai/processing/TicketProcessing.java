package com.aditya.supportdesk.ai.processing;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Tracks what the AI service has done with each ticket it received. */
@Entity
@Table(name = "ticket_processing")
public class TicketProcessing {

    @Id
    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProcessingStatus status;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TicketProcessing() {}

    public TicketProcessing(Long ticketId, String title, String createdBy) {
        this.ticketId = ticketId;
        this.title = title;
        this.createdBy = createdBy;
        this.status = ProcessingStatus.RECEIVED;
        this.receivedAt = Instant.now();
        this.updatedAt = receivedAt;
    }

    public void markStatus(ProcessingStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Long getTicketId() {
        return ticketId;
    }

    public String getTitle() {
        return title;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public ProcessingStatus getStatus() {
        return status;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
