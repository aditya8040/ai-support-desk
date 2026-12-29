package com.aditya.supportdesk.mcp.client;

import com.aditya.supportdesk.mcp.client.Models.ArticleMatch;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ArticleClient {

    private final RestClient http;

    public ArticleClient(RestClient.Builder builder, ClientProperties properties) {
        this.http = builder.baseUrl(properties.aiService().url()).build();
    }

    public List<ArticleMatch> search(String query, int limit) {
        return http.get()
                .uri(uri -> uri.path("/api/articles/search")
                        .queryParam("query", query)
                        .queryParam("limit", limit)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<ArticleMatch>>() {});
    }
}
