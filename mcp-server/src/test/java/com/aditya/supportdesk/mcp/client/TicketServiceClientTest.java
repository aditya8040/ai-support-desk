package com.aditya.supportdesk.mcp.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TicketServiceClientTest {

    private static final String BASE = "http://tickets.test";

    private MockRestServiceServer server;
    private TicketServiceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new TicketServiceClient(
                builder,
                new ClientProperties(
                        new ClientProperties.TicketService(BASE, "bot@example.com", "secret-pass"),
                        new ClientProperties.AiService("http://ai.test")));
    }

    @Test
    void logsInOnceAndReusesTheToken() {
        expectLogin("token-1");
        expectTicket("token-1", 7);
        expectTicket("token-1", 8);

        assertThat(client.getTicket(7).title()).isEqualTo("Ticket 7");
        assertThat(client.getTicket(8).title()).isEqualTo("Ticket 8");
        server.verify();
    }

    @Test
    void logsInAgainWhenTheTokenIsRejected() {
        expectLogin("stale");
        server.expect(once(), requestTo(BASE + "/api/tickets/7"))
                .andExpect(header("Authorization", "Bearer stale"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        expectLogin("fresh");
        expectTicket("fresh", 7);

        assertThat(client.getTicket(7).title()).isEqualTo("Ticket 7");
        server.verify();
    }

    private void expectLogin(String token) {
        server.expect(once(), requestTo(BASE + "/api/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withSuccess("""
                        {"accessToken": "%s", "tokenType": "Bearer", "expiresAt": "%s"}
                        """.formatted(token, Instant.now().plusSeconds(3600)), MediaType.APPLICATION_JSON));
    }

    private void expectTicket(String token, long id) {
        server.expect(once(), requestTo(BASE + "/api/tickets/" + id))
                .andExpect(header("Authorization", "Bearer " + token))
                .andRespond(withSuccess("""
                        {"id": %d, "title": "Ticket %d", "status": "OPEN", "priority": "HIGH"}
                        """.formatted(id, id), MediaType.APPLICATION_JSON));
    }
}
