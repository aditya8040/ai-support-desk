package com.aditya.supportdesk.mcp.client;

import java.time.Instant;
import java.util.List;

/** The JSON shapes returned by the ticket and AI services. */
public final class Models {

    private Models() {}

    public record Ticket(
            Long id,
            String title,
            String description,
            String status,
            String priority,
            String category,
            String summary,
            String createdBy,
            Instant createdAt,
            Instant updatedAt) {}

    public record TicketPage(List<Ticket> content, int page, int size, long totalElements, int totalPages) {}

    public record Comment(Long id, String author, String body, Instant createdAt) {}

    public record Suggestion(Long ticketId, String suggestedReply, List<String> sources) {}

    public record ArticleMatch(Long articleId, String title, String body, double score) {}

    record Token(String accessToken, String tokenType, Instant expiresAt) {}
}
