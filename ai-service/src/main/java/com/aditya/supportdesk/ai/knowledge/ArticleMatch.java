package com.aditya.supportdesk.ai.knowledge;

public record ArticleMatch(Long articleId, String title, String body, double score) {}
