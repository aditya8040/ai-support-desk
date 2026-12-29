package com.aditya.supportdesk.ticket.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.ticket.domain.Role;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class TicketApiTest extends ApiIntegrationTest {

    private static Object createTicket(ApiClient client, String title) {
        return client.post("/api/tickets", Map.of("title", title, "description", "Details for " + title))
                .getBody()
                .get("id");
    }

    @Test
    void customerCreatesAndReadsOwnTicket() {
        ApiClient customer = as(Role.CUSTOMER);

        ResponseEntity<Map<String, Object>> created = customer.post(
                "/api/tickets", Map.of("title", "Cannot reset password", "description", "No email arrives"));

        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getHeaders().getLocation()).isNotNull();

        Map<String, Object> fetched =
                customer.get("/api/tickets/{id}", created.getBody().get("id")).getBody();
        assertThat(fetched)
                .containsEntry("title", "Cannot reset password")
                .containsEntry("status", "OPEN")
                .containsEntry("priority", "UNSET");
        assertThat((String) fetched.get("createdBy")).startsWith("customer-");
    }

    @Test
    void invalidTicketReturnsFieldErrors() {
        ResponseEntity<Map<String, Object>> response =
                as(Role.CUSTOMER).post("/api/tickets", Map.of("title", "", "description", ""));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        @SuppressWarnings("unchecked")
        Map<String, Object> errors = (Map<String, Object>) response.getBody().get("errors");
        assertThat(errors).containsKeys("title", "description");
    }

    @Test
    void customerCannotSeeAnotherCustomersTicket() {
        Object id = createTicket(as(Role.CUSTOMER), "Private issue");

        ResponseEntity<Map<String, Object>> response = as(Role.CUSTOMER).get("/api/tickets/{id}", id);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void customerListOnlyShowsOwnTickets() {
        ApiClient riya = as(Role.CUSTOMER);
        Object own = createTicket(riya, "Mine");
        Object other = createTicket(as(Role.CUSTOMER), "Someone else's");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> content =
                (List<Map<String, Object>>) riya.get("/api/tickets").getBody().get("content");

        assertThat(content).extracting(t -> t.get("id")).contains(own).doesNotContain(other);
    }

    @Test
    void onlyStaffCanChangeStatus() {
        ApiClient customer = as(Role.CUSTOMER);
        Object id = createTicket(customer, "App crashes on upload");

        assertThat(customer.patch("/api/tickets/{id}/status", Map.of("status", "RESOLVED"), id)
                        .getStatusCode()
                        .value())
                .isEqualTo(403);

        ResponseEntity<Map<String, Object>> byAgent =
                as(Role.AGENT).patch("/api/tickets/{id}/status", Map.of("status", "IN_PROGRESS"), id);
        assertThat(byAgent.getStatusCode().value()).isEqualTo(200);
        assertThat(byAgent.getBody()).containsEntry("status", "IN_PROGRESS");
    }

    @Test
    void closedTicketCannotBeReopened() {
        Object id = createTicket(as(Role.CUSTOMER), "Duplicate charge");
        ApiClient agent = as(Role.AGENT);
        agent.patch("/api/tickets/{id}/status", Map.of("status", "CLOSED"), id);

        assertThat(agent.patch("/api/tickets/{id}/status", Map.of("status", "OPEN"), id)
                        .getStatusCode()
                        .value())
                .isEqualTo(409);
    }

    @Test
    void customerAndAgentCanComment() {
        ApiClient customer = as(Role.CUSTOMER);
        Object id = createTicket(customer, "Payment failed");
        ApiClient agent = as(Role.AGENT);

        customer.post("/api/tickets/{id}/comments", Map.of("body", "Any update?"), id);
        ResponseEntity<Map<String, Object>> reply =
                agent.post("/api/tickets/{id}/comments", Map.of("body", "Looking into it"), id);

        assertThat(reply.getStatusCode().value()).isEqualTo(201);
        assertThat(customer.getList("/api/tickets/{id}/comments", id))
                .extracting(c -> c.get("body"))
                .containsExactly("Any update?", "Looking into it");
    }

    @Test
    void unknownTicketReturns404() {
        ResponseEntity<Map<String, Object>> response = as(Role.AGENT).get("/api/tickets/{id}", 999999);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).containsEntry("detail", "Ticket 999999 not found");
    }
}
