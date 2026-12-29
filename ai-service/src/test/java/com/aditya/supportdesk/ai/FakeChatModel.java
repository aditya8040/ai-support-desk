package com.aditya.supportdesk.ai;

import java.util.List;
import java.util.function.Function;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** A chat model for tests: answers with whatever the test sets, so no real AI provider is needed. */
public class FakeChatModel implements ChatModel {

    private volatile Function<Prompt, String> answer = prompt -> {
        throw new IllegalStateException("No answer configured");
    };

    public void answerWith(String text) {
        answer = prompt -> text;
    }

    public void failWith(RuntimeException exception) {
        answer = prompt -> {
            throw exception;
        };
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(answer.apply(prompt)))));
    }
}
