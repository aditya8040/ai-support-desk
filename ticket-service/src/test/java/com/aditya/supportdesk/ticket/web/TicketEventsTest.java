package com.aditya.supportdesk.ticket.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.common.events.Topics;
import com.aditya.supportdesk.ticket.domain.Role;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class TicketEventsTest extends ApiIntegrationTest {

    @Autowired
    KafkaContainer kafka;

    @Autowired
    ObjectMapper objectMapper;

    private Consumer<String, String> consumer;

    @BeforeEach
    void subscribe() {
        consumer = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class));
        consumer.subscribe(List.of(Topics.TICKET_CREATED, Topics.TICKET_UPDATED));
    }

    @AfterEach
    void close() {
        consumer.close();
    }

    @Test
    void creatingAndUpdatingATicketPublishesEvents() {
        ApiClient customer = as(Role.CUSTOMER);
        Object id = customer.post("/api/tickets", Map.of("title", "Order not delivered", "description", "Day 10"))
                .getBody()
                .get("id");
        as(Role.AGENT).patch("/api/tickets/{id}/priority", Map.of("priority", "HIGH"), id);

        List<ConsumerRecord<String, String>> received = pollUntil(String.valueOf(id), 2);

        JsonNode created = json(received, Topics.TICKET_CREATED);
        assertThat(created.get("ticketId").asLong()).isEqualTo(((Number) id).longValue());
        assertThat(created.get("title").asString()).isEqualTo("Order not delivered");

        JsonNode updated = json(received, Topics.TICKET_UPDATED);
        assertThat(updated.get("priority").asString()).isEqualTo("HIGH");
    }

    private List<ConsumerRecord<String, String>> pollUntil(String key, int count) {
        List<ConsumerRecord<String, String>> matching = new ArrayList<>();
        long deadline = System.currentTimeMillis() + 15_000;
        while (matching.size() < count && System.currentTimeMillis() < deadline) {
            consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                if (key.equals(record.key())) {
                    matching.add(record);
                }
            });
        }
        assertThat(matching).hasSize(count);
        return matching;
    }

    private JsonNode json(List<ConsumerRecord<String, String>> records, String topic) {
        return records.stream()
                .filter(record -> record.topic().equals(topic))
                .map(record -> objectMapper.readTree(record.value()))
                .findFirst()
                .orElseThrow();
    }
}
