package com.aditya.supportdesk.ticket.messaging;

import com.aditya.supportdesk.common.events.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
class KafkaTopicConfig {

    @Bean
    NewTopic ticketCreatedTopic() {
        return TopicBuilder.name(Topics.TICKET_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    NewTopic ticketUpdatedTopic() {
        return TopicBuilder.name(Topics.TICKET_UPDATED)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
