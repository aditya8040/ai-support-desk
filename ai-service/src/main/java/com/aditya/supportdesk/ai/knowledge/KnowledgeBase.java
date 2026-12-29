package com.aditya.supportdesk.ai.knowledge;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Help articles are stored as rows and as embeddings in pgvector, so they can be found by meaning
 * rather than exact words. Each article is embedded as one document; the articles are short.
 */
@Service
public class KnowledgeBase {

    private static final String ARTICLE_ID = "articleId";
    private static final String TITLE = "title";

    private final ArticleRepository articles;
    private final VectorStore vectorStore;

    public KnowledgeBase(ArticleRepository articles, VectorStore vectorStore) {
        this.articles = articles;
        this.vectorStore = vectorStore;
    }

    @Transactional
    public Article add(String slug, String title, String body) {
        Article article = articles.save(new Article(slug, title, body));
        vectorStore.add(List.of(new Document(
                documentId(slug), title + "\n\n" + body, Map.of(ARTICLE_ID, article.getId(), TITLE, title))));
        return article;
    }

    public List<ArticleMatch> search(String query, int limit, double minimumScore) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(limit)
                .similarityThreshold(minimumScore)
                .build();
        return vectorStore.similaritySearch(request).stream()
                .map(document -> new ArticleMatch(
                        ((Number) document.getMetadata().get(ARTICLE_ID)).longValue(),
                        (String) document.getMetadata().get(TITLE),
                        document.getText(),
                        document.getScore()))
                .toList();
    }

    /** A stable id per article, so re-adding an article replaces its embedding instead of duplicating it. */
    private static String documentId(String slug) {
        return UUID.nameUUIDFromBytes(slug.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
