package com.aditya.supportdesk.mcp.client;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record ClientProperties(TicketService ticketService, AiService aiService) {

    public record TicketService(String url, String email, String password) {}

    public record AiService(String url) {}
}
