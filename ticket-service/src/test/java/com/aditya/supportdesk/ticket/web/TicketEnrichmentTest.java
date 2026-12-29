package com.aditya.supportdesk.ticket.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.aditya.supportdesk.common.events.TicketEnrichedEvent;
import com.aditya.supportdesk.common.events.Topics;
import com.aditya.supportdesk.ticket.domain.Role;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;

class TicketEnrichmentTest extends ApiIntegrationTest {

    @Autowired
    KafkaTemplate<String, Object> kafka;

    @Test
    void aiResultIsAppliedToTheTicket() {
        ApiClient customer = as(Role.CUSTOMER);
        Object id = customer.post("/api/tickets", Map.of("title", "Charged twice", "description", "Two debits"))
                .getBody()
                .get("id");
        long ticketId = ((Number) id).longValue();

        kafka.send(
                Topics.TICKET_ENRICHED,
                String.valueOf(ticketId),
                new TicketEnrichedEvent(
                        ticketId,
                        "BILLING",
                        "URGENT",
                        "Customer was charged twice.",
                        true,
                        "Sorry about the double charge. The second one is a hold that drops off in 3 to 5 days.",
                        List.of("I was charged twice for one order")));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Map<String, Object> ticket = customer.get("/api/tickets/{id}", id).getBody();
            assertThat(ticket)
                    .containsEntry("category", "BILLING")
                    .containsEntry("priority", "URGENT")
                    .containsEntry("summary", "Customer was charged twice.")
                    .doesNotContainKey("suggestedReply");
        });

        Map<String, Object> suggestion =
                as(Role.AGENT).get("/api/tickets/{id}/suggestion", id).getBody();
        assertThat((String) suggestion.get("suggestedReply")).startsWith("Sorry about the double charge");
        assertThat(suggestion.get("sources")).isEqualTo(List.of("I was charged twice for one order"));

        assertThat(customer.get("/api/tickets/{id}/suggestion", id)
                        .getStatusCode()
                        .value())
                .isEqualTo(403);
    }
}
