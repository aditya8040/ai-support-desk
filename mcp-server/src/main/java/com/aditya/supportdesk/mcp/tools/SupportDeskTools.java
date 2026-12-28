package com.aditya.supportdesk.mcp.tools;

import com.aditya.supportdesk.mcp.client.ArticleClient;
import com.aditya.supportdesk.mcp.client.Models.ArticleMatch;
import com.aditya.supportdesk.mcp.client.Models.Comment;
import com.aditya.supportdesk.mcp.client.Models.Suggestion;
import com.aditya.supportdesk.mcp.client.Models.Ticket;
import com.aditya.supportdesk.mcp.client.TicketServiceClient;
import java.util.List;
import java.util.Locale;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class SupportDeskTools {

    private static final int MAX_RESULTS = 25;

    private final TicketServiceClient tickets;
    private final ArticleClient articles;

    public SupportDeskTools(TicketServiceClient tickets, ArticleClient articles) {
        this.tickets = tickets;
        this.articles = articles;
    }

    @McpTool(
            name = "search_tickets",
            description = "List support tickets, newest first, optionally filtered by status and priority.",
            annotations = @McpAnnotations(readOnlyHint = true))
    public List<Ticket> searchTickets(
            @McpToolParam(description = "OPEN, IN_PROGRESS, RESOLVED or CLOSED", required = false) String status,
            @McpToolParam(description = "UNSET, LOW, MEDIUM, HIGH or URGENT", required = false) String priority,
            @McpToolParam(description = "How many tickets to return, 1 to 25. Default 10.", required = false)
                    Integer limit) {
        int size = limit == null ? 10 : Math.clamp(limit, 1, MAX_RESULTS);
        return tickets.searchTickets(upperCase(status), upperCase(priority), size)
                .content();
    }

    @McpTool(
            name = "get_ticket",
            description = "Get one ticket with its comments and the AI-drafted reply for agents.",
            annotations = @McpAnnotations(readOnlyHint = true))
    public TicketDetails getTicket(@McpToolParam(description = "The ticket id") long ticketId) {
        return new TicketDetails(
                tickets.getTicket(ticketId), tickets.getComments(ticketId), tickets.getSuggestion(ticketId));
    }

    @McpTool(
            name = "search_articles",
            description = "Search the help articles by meaning, for example 'refund not received'.",
            annotations = @McpAnnotations(readOnlyHint = true))
    public List<ArticleMatch> searchArticles(
            @McpToolParam(description = "What to look for") String query,
            @McpToolParam(description = "How many articles to return, 1 to 10. Default 3.", required = false)
                    Integer limit) {
        return articles.search(query, limit == null ? 3 : Math.clamp(limit, 1, 10));
    }

    @McpTool(
            name = "add_comment",
            description = "Add a comment to a ticket as the support desk's service account. The customer can see it.",
            annotations = @McpAnnotations(readOnlyHint = false, destructiveHint = false))
    public Comment addComment(
            @McpToolParam(description = "The ticket id") long ticketId,
            @McpToolParam(description = "The comment text") String text) {
        return tickets.addComment(ticketId, text);
    }

    public record TicketDetails(Ticket ticket, List<Comment> comments, Suggestion suggestion) {}

    private static String upperCase(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}
