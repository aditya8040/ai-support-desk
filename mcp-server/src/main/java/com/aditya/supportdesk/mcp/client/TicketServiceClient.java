package com.aditya.supportdesk.mcp.client;

import com.aditya.supportdesk.mcp.client.Models.Comment;
import com.aditya.supportdesk.mcp.client.Models.Suggestion;
import com.aditya.supportdesk.mcp.client.Models.Ticket;
import com.aditya.supportdesk.mcp.client.Models.TicketPage;
import com.aditya.supportdesk.mcp.client.Models.Token;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

/**
 * Calls the ticket API as the service account. The token is reused until shortly before it
 * expires, and fetched again once if the API rejects it.
 */
@Component
public class TicketServiceClient {

    private static final Duration EXPIRY_MARGIN = Duration.ofMinutes(1);

    private final RestClient http;
    private final ClientProperties.TicketService properties;
    private volatile Token token;

    public TicketServiceClient(RestClient.Builder builder, ClientProperties properties) {
        this.properties = properties.ticketService();
        this.http = builder.baseUrl(this.properties.url()).build();
    }

    public TicketPage searchTickets(String status, String priority, int size) {
        return withToken(bearer -> http.get()
                .uri(uri -> {
                    UriBuilder builder = uri.path("/api/tickets").queryParam("size", size);
                    if (status != null) {
                        builder.queryParam("status", status);
                    }
                    if (priority != null) {
                        builder.queryParam("priority", priority);
                    }
                    return builder.build();
                })
                .header("Authorization", bearer)
                .retrieve()
                .body(TicketPage.class));
    }

    public Ticket getTicket(long id) {
        return withToken(bearer -> http.get()
                .uri("/api/tickets/{id}", id)
                .header("Authorization", bearer)
                .retrieve()
                .body(Ticket.class));
    }

    public List<Comment> getComments(long ticketId) {
        return withToken(bearer -> http.get()
                .uri("/api/tickets/{id}/comments", ticketId)
                .header("Authorization", bearer)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Comment>>() {}));
    }

    public Suggestion getSuggestion(long ticketId) {
        return withToken(bearer -> http.get()
                .uri("/api/tickets/{id}/suggestion", ticketId)
                .header("Authorization", bearer)
                .retrieve()
                .body(Suggestion.class));
    }

    public Comment addComment(long ticketId, String body) {
        return withToken(bearer -> http.post()
                .uri("/api/tickets/{id}/comments", ticketId)
                .header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("body", body))
                .retrieve()
                .body(Comment.class));
    }

    private <T> T withToken(Function<String, T> call) {
        try {
            return call.apply("Bearer " + currentToken().accessToken());
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() != HttpStatus.UNAUTHORIZED) {
                throw ex;
            }
            token = null;
            return call.apply("Bearer " + currentToken().accessToken());
        }
    }

    private Token currentToken() {
        Token current = token;
        if (current == null || Instant.now().plus(EXPIRY_MARGIN).isAfter(current.expiresAt())) {
            current = http.post()
                    .uri("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("email", properties.email(), "password", properties.password()))
                    .retrieve()
                    .body(Token.class);
            token = current;
        }
        return current;
    }
}
