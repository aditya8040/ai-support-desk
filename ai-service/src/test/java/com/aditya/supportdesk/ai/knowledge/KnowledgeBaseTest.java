package com.aditya.supportdesk.ai.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.ai.TestcontainersConfiguration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class KnowledgeBaseTest {

    @LocalServerPort
    int port;

    @Autowired
    KnowledgeBase knowledgeBase;

    @Autowired
    ArticleRepository articles;

    @Test
    void sampleArticlesAreLoadedOnStartup() {
        assertThat(articles.count()).isEqualTo(24);
    }

    @Test
    void searchFindsTheArticleClosestInMeaning() {
        List<ArticleMatch> matches = knowledgeBase.search("I forgot my password and need a reset link", 3, 0.0);

        assertThat(matches).isNotEmpty();
        assertThat(matches.getFirst().title()).isEqualTo("How to reset your password");
    }

    @Test
    void searchEndpointReturnsMatches() {
        List<ArticleMatch> matches = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/api/articles/search?query={q}&limit=2", "order tracking has not changed for days")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});

        assertThat(matches).hasSize(2);
        assertThat(matches).extracting(ArticleMatch::title).contains("Tracking your order");
    }
}
