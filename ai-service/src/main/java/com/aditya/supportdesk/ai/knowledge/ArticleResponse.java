package com.aditya.supportdesk.ai.knowledge;

public record ArticleResponse(Long id, String slug, String title, String body) {

    static ArticleResponse from(Article article) {
        return new ArticleResponse(article.getId(), article.getSlug(), article.getTitle(), article.getBody());
    }
}
