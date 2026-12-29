package com.aditya.supportdesk.ai.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.aditya.supportdesk.ai.FakeChatModel;
import com.aditya.supportdesk.ai.TestcontainersConfiguration;
import com.aditya.supportdesk.ai.processing.ProcessingStatus;
import com.aditya.supportdesk.ai.processing.TicketProcessingRepository;
import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.Topics;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class TicketCreatedListenerTest {

    @Autowired
    KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    KafkaContainer kafka;

    @Autowired
    TicketProcessingRepository repository;

    @Autowired
    FakeChatModel chatModel;

    @Autowired
    ObjectMapper objectMapper;

    private KafkaConsumer<String, String> consumer;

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
    }

    @AfterEach
    void close() {
        consumer.close();
    }

    @Test
    void ticketIsClassifiedOnceAndResultPublished() {
        chatModel.classifyAs("""
                {"category": "BILLING", "priority": "HIGH",
                 "summary": "Customer paid but has not received the refund after 10 days."}
                """);
        TicketCreatedEvent event = ticket(101L, "Refund not received", "It has been 10 days");

        kafkaTemplate.send(Topics.TICKET_CREATED, "101", event);
        kafkaTemplate.send(Topics.TICKET_CREATED, "101", event);

        JsonNode enriched = awaitMessage(Topics.TICKET_ENRICHED, "101");
        assertThat(enriched.get("category").asString()).isEqualTo("BILLING");
        assertThat(enriched.get("priority").asString()).isEqualTo("HIGH");
        assertThat(enriched.get("classified").asBoolean()).isTrue();
        assertThat(enriched.get("suggestedReply").asString()).isNotBlank();
        assertThat(enriched.get("sources").values())
                .extracting(JsonNode::asString)
                .contains("When will I get my refund?");
        assertThat(chatModel.lastReplyPrompt()).contains("Refunds are issued within 2 business days");

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(repository.findById(101L))
                        .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(ProcessingStatus.ENRICHED)));
        assertThat(countMessages(Topics.TICKET_ENRICHED, "101")).isEqualTo(1);
    }

    @Test
    void modelFailureStillSendsTheTicketBackAsUnclassified() {
        chatModel.failClassification(new IllegalStateException("Model unavailable"));

        kafkaTemplate.send(Topics.TICKET_CREATED, "202", ticket(202L, "App crashes", "On every launch"));

        JsonNode enriched = awaitMessage(Topics.TICKET_ENRICHED, "202");
        assertThat(enriched.get("category").asString()).isEqualTo("UNCLASSIFIED");
        assertThat(enriched.get("classified").asBoolean()).isFalse();
        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(repository.findById(202L))
                        .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(ProcessingStatus.FAILED)));
    }

    @Test
    void unreadableMessageGoesToDeadLetterTopic() {
        String key = "broken-" + UUID.randomUUID();
        try (KafkaProducer<String, byte[]> producer = new KafkaProducer<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class))) {
            producer.send(
                    new ProducerRecord<>(Topics.TICKET_CREATED, key, "not json".getBytes(StandardCharsets.UTF_8)));
        }

        consumer.subscribe(List.of(Topics.TICKET_CREATED + Topics.DEAD_LETTER_SUFFIX));
        List<String> deadLetters = new ArrayList<>();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                if (key.equals(record.key())) {
                    deadLetters.add(record.value());
                }
            });
            assertThat(deadLetters).containsExactly("not json");
        });
    }

    private static TicketCreatedEvent ticket(Long id, String title, String description) {
        return new TicketCreatedEvent(id, title, description, "riya@example.com", Instant.now());
    }

    private JsonNode awaitMessage(String topic, String key) {
        consumer.subscribe(List.of(topic));
        List<String> values = new ArrayList<>();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                if (key.equals(record.key())) {
                    values.add(record.value());
                }
            });
            assertThat(values).isNotEmpty();
        });
        return objectMapper.readTree(values.getFirst());
    }

    private long countMessages(String topic, String key) {
        try (KafkaConsumer<String, String> counter = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "count-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class))) {
            counter.subscribe(List.of(topic));
            long count = 0;
            for (int i = 0; i < 6; i++) {
                for (var record : counter.poll(Duration.ofMillis(500))) {
                    if (key.equals(record.key())) {
                        count++;
                    }
                }
            }
            return count;
        }
    }
}
