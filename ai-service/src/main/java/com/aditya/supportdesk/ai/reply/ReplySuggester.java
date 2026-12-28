package com.aditya.supportdesk.ai.reply;

import com.aditya.supportdesk.ai.knowledge.ArticleMatch;
import com.aditya.supportdesk.ai.knowledge.KnowledgeBase;
import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/** Retrieval-augmented generation: finds the closest help articles, then drafts a reply grounded in them. */
@Service
public class ReplySuggester {

    private final ChatClient chatClient;
    private final KnowledgeBase knowledgeBase;
    private final Resource systemPrompt;
    private final int articleCount;
    private final double minimumScore;

    public ReplySuggester(
            ChatClient.Builder chatClientBuilder,
            KnowledgeBase knowledgeBase,
            @Value("classpath:prompts/suggest-reply.st") Resource systemPrompt,
            @Value("${app.reply.article-count:3}") int articleCount,
            @Value("${app.reply.minimum-score:0.5}") double minimumScore) {
        this.chatClient = chatClientBuilder.build();
        this.knowledgeBase = knowledgeBase;
        this.systemPrompt = systemPrompt;
        this.articleCount = articleCount;
        this.minimumScore = minimumScore;
    }

    public SuggestedReply suggest(TicketCreatedEvent ticket) {
        List<ArticleMatch> matches =
                knowledgeBase.search(ticket.title() + "\n" + ticket.description(), articleCount, minimumScore);
        String articles = matches.isEmpty()
                ? "(no relevant articles found)"
                : matches.stream().map(ArticleMatch::body).collect(Collectors.joining("\n\n---\n\n"));

        String reply = chatClient
                .prompt()
                .system(system -> system.text(systemPrompt).param("articles", articles))
                .user(user -> user.text("Title: {title}\n\nDescription: {description}")
                        .param("title", ticket.title())
                        .param("description", ticket.description()))
                .call()
                .content();
        return new SuggestedReply(
                reply, matches.stream().map(ArticleMatch::title).toList());
    }
}
