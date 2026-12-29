package com.aditya.supportdesk.ai.classification;

import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class TicketClassifier {

    private final ChatClient chatClient;

    public TicketClassifier(
            ChatClient.Builder chatClientBuilder,
            @Value("classpath:prompts/classify-ticket.st") Resource systemPrompt) {
        this.chatClient = chatClientBuilder.defaultSystem(systemPrompt).build();
    }

    public TicketClassification classify(TicketCreatedEvent ticket) {
        TicketClassification classification = chatClient
                .prompt()
                .user(user -> user.text("Title: {title}\n\nDescription: {description}")
                        .param("title", ticket.title())
                        .param("description", ticket.description()))
                .call()
                .entity(TicketClassification.class);
        if (classification == null || classification.category() == null || classification.priority() == null) {
            throw new IllegalStateException(
                    "Model returned an incomplete classification for ticket " + ticket.ticketId());
        }
        return classification;
    }
}
