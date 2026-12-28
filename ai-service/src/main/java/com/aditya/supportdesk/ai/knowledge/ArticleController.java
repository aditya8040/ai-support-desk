package com.aditya.supportdesk.ai.knowledge;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Read-only access to the help articles. The ai-service is internal and not exposed to customers. */
@RestController
@RequestMapping("/api/articles")
@Validated
class ArticleController {

    private final ArticleRepository articles;
    private final KnowledgeBase knowledgeBase;

    ArticleController(ArticleRepository articles, KnowledgeBase knowledgeBase) {
        this.articles = articles;
        this.knowledgeBase = knowledgeBase;
    }

    @GetMapping
    List<ArticleResponse> list() {
        return articles.findAll(Sort.by("title")).stream()
                .map(ArticleResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    ArticleResponse get(@PathVariable Long id) {
        return articles.findById(id)
                .map(ArticleResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article " + id + " not found"));
    }

    @GetMapping("/search")
    List<ArticleMatch> search(
            @RequestParam @NotBlank String query, @RequestParam(defaultValue = "3") @Min(1) @Max(10) int limit) {
        return knowledgeBase.search(query, limit, 0.0);
    }
}
