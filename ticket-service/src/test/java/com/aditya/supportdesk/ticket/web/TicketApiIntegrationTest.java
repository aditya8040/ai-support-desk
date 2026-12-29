package com.aditya.supportdesk.ticket.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.ticket.TestcontainersConfiguration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/**
 * End-to-end API tests against a real PostgreSQL started by Testcontainers.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class TicketApiIntegrationTest {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};

    @LocalServerPort
    int port;

    RestClient client;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port + "/api/tickets")
                .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {})
                .build();
    }

    private ResponseEntity<Map<String, Object>> post(String path, Object body) {
        return client.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(JSON);
    }

    private ResponseEntity<Map<String, Object>> createTicket(String title) {
        return post("", Map.of("title", title, "description", "Details for " + title, "createdBy", "riya@example.com"));
    }

    @Test
    void createAndFetchTicket() {
        ResponseEntity<Map<String, Object>> created = createTicket("Cannot reset password");

        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getHeaders().getLocation()).isNotNull();
        Object id = created.getBody().get("id");

        Map<String, Object> fetched = client.get().uri("/{id}", id).retrieve().body(JSON);
        assertThat(fetched)
                .containsEntry("title", "Cannot reset password")
                .containsEntry("status", "OPEN")
                .containsEntry("priority", "UNSET");
    }

    @Test
    void invalidTicketReturnsFieldErrors() {
        ResponseEntity<Map<String, Object>> response =
                post("", Map.of("title", "", "description", "x", "createdBy", "not-an-email"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        @SuppressWarnings("unchecked")
        Map<String, String> errors = (Map<String, String>) response.getBody().get("errors");
        assertThat(errors).containsKeys("title", "createdBy");
    }

    @Test
    void unknownTicketReturns404() {
        ResponseEntity<Map<String, Object>> response =
                client.get().uri("/{id}", 999999).retrieve().toEntity(JSON);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).containsEntry("detail", "Ticket 999999 not found");
    }

    @Test
    void filterByStatusAndAddComments() {
        Object id = createTicket("App crashes on upload").getBody().get("id");
        client.patch()
                .uri("/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("status", "IN_PROGRESS"))
                .retrieve()
                .toBodilessEntity();

        Map<String, Object> page =
                client.get().uri("?status=IN_PROGRESS").retrieve().body(JSON);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content = (List<Map<String, Object>>) page.get("content");
        assertThat(content).extracting(t -> t.get("id")).contains(id);
        assertThat(content).allSatisfy(t -> assertThat(t.get("status")).isEqualTo("IN_PROGRESS"));

        ResponseEntity<Map<String, Object>> comment =
                post("/" + id + "/comments", Map.of("author", "agent@example.com", "body", "Looking into it"));
        assertThat(comment.getStatusCode().value()).isEqualTo(201);

        List<Map<String, Object>> comments =
                client.get().uri("/{id}/comments", id).retrieve().body(new ParameterizedTypeReference<>() {});
        assertThat(comments).hasSize(1);
        assertThat(comments.getFirst()).containsEntry("body", "Looking into it");
    }

    @Test
    void closedTicketCannotBeReopened() {
        Object id = createTicket("Duplicate charge").getBody().get("id");
        client.patch()
                .uri("/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("status", "CLOSED"))
                .retrieve()
                .toBodilessEntity();

        ResponseEntity<Map<String, Object>> response = client.patch()
                .uri("/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("status", "OPEN"))
                .retrieve()
                .toEntity(JSON);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
    }
}
