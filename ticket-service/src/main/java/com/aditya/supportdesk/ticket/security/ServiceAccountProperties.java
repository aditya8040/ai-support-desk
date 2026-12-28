package com.aditya.supportdesk.ticket.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** An agent account for other services, such as the MCP server, to call the ticket API with. */
@ConfigurationProperties(prefix = "app.service-account")
public record ServiceAccountProperties(String email, String password) {

    public boolean isConfigured() {
        return email != null && !email.isBlank() && password != null && !password.isBlank();
    }
}
