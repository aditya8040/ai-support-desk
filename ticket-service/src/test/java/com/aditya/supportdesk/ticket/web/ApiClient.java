package com.aditya.supportdesk.ticket.web;

import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

/** Small HTTP helper for API tests that returns error responses instead of throwing. */
class ApiClient {

    static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {};
    static final ParameterizedTypeReference<List<Map<String, Object>>> JSON_LIST =
            new ParameterizedTypeReference<>() {};

    private final RestClient client;

    ApiClient(int port, String token) {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {});
        if (token != null) {
            builder.defaultHeader("Authorization", "Bearer " + token);
        }
        this.client = builder.build();
    }

    ResponseEntity<Map<String, Object>> get(String path, Object... uriVariables) {
        return client.get().uri(path, uriVariables).retrieve().toEntity(JSON);
    }

    List<Map<String, Object>> getList(String path, Object... uriVariables) {
        return client.get().uri(path, uriVariables).retrieve().body(JSON_LIST);
    }

    ResponseEntity<Map<String, Object>> post(String path, Object body, Object... uriVariables) {
        return client.post()
                .uri(path, uriVariables)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(JSON);
    }

    ResponseEntity<Map<String, Object>> patch(String path, Object body, Object... uriVariables) {
        return client.patch()
                .uri(path, uriVariables)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(JSON);
    }
}
