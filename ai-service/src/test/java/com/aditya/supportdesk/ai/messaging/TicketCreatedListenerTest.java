package com.aditya.supportdesk.ai.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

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
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class TicketCreatedListenerTest {

    @Autowired
    KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    KafkaContainer kafka;

    @Autowired
    TicketProcessingRepository repository;

    @Test
    void receivedTicketIsRecordedOnce() {
        TicketCreatedEvent event = new TicketCreatedEvent(
                101L, "Refund not received", "It has been 10 days", "riya@example.com", Instant.now());

        kafkaTemplate.send(Topics.TICKET_CREATED, "101", event);
        kafkaTemplate.send(Topics.TICKET_CREATED, "101", event);

        await().atMost(Duration.ofSeconds(15))
                .untilAsserted(() -> assertThat(repository.findById(101L)).hasValueSatisfying(processing -> {
                    assertThat(processing.getTitle()).isEqualTo("Refund not received");
                    assertThat(processing.getStatus()).isEqualTo(ProcessingStatus.RECEIVED);
                }));
        assertThat(repository.count()).isEqualTo(1);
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

        try (KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                kafka.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "dlt-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ByteArrayDeserializer.class))) {
            consumer.subscribe(List.of(Topics.TICKET_CREATED + Topics.DEAD_LETTER_SUFFIX));
            List<String> deadLetters = new ArrayList<>();

            await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
                consumer.poll(Duration.ofMillis(500)).forEach(record -> {
                    if (key.equals(record.key())) {
                        deadLetters.add(new String(record.value(), StandardCharsets.UTF_8));
                    }
                });
                assertThat(deadLetters).containsExactly("not json");
            });
        }
    }
}
