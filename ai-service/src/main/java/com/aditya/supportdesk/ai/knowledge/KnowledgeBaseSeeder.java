package com.aditya.supportdesk.ai.knowledge;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Loads the sample help articles on startup, adding only the ones not stored yet. */
@Component
@ConditionalOnProperty(name = "app.knowledge-base.seed", havingValue = "true", matchIfMissing = true)
class KnowledgeBaseSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseSeeder.class);

    private final KnowledgeBase knowledgeBase;
    private final ArticleRepository articles;
    private final ObjectMapper objectMapper;
    private final Resource source;

    KnowledgeBaseSeeder(
            KnowledgeBase knowledgeBase,
            ArticleRepository articles,
            ObjectMapper objectMapper,
            @Value("classpath:knowledge-base/articles.json") Resource source) {
        this.knowledgeBase = knowledgeBase;
        this.articles = articles;
        this.objectMapper = objectMapper;
        this.source = source;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        List<SeedArticle> seed = objectMapper.readValue(source.getInputStream(), new TypeReference<>() {});
        List<SeedArticle> missing =
                seed.stream().filter(a -> !articles.existsBySlug(a.slug())).toList();
        missing.forEach(a -> knowledgeBase.add(a.slug(), a.title(), a.body()));
        if (!missing.isEmpty()) {
            log.info("Added {} help articles to the knowledge base", missing.size());
        }
    }

    record SeedArticle(String slug, String title, String body) {}
}
