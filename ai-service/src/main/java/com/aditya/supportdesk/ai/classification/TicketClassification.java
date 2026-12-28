package com.aditya.supportdesk.ai.classification;

public record TicketClassification(TicketCategory category, TicketUrgency priority, String summary) {}
