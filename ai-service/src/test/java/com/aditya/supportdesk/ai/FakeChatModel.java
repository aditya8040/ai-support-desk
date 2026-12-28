package com.aditya.supportdesk.ai;

import java.util.List;
import java.util.function.Supplier;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * A chat model for tests that answers classification and reply prompts with whatever the test
 * sets, so no real AI provider is needed. It also keeps the last reply prompt for assertions.
 */
public class FakeChatModel implements ChatModel {

    private volatile Supplier<String> classificationAnswer = FakeChatModel::notConfigured;
    private volatile Supplier<String> replyAnswer = () -> "Thanks for reaching out, we are on it.";
    private volatile String lastReplyPrompt;

    public void classifyAs(String json) {
        classificationAnswer = () -> json;
    }

    public void failClassification(RuntimeException exception) {
        classificationAnswer = () -> {
            throw exception;
        };
    }

    public void replyWith(String text) {
        replyAnswer = () -> text;
    }

    public String lastReplyPrompt() {
        return lastReplyPrompt;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        String contents = prompt.getContents();
        String answer;
        if (contents.contains("Help articles:")) {
            lastReplyPrompt = contents;
            answer = replyAnswer.get();
        } else {
            answer = classificationAnswer.get();
        }
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer))));
    }

    private static String notConfigured() {
        throw new IllegalStateException("No classification answer configured");
    }
}
