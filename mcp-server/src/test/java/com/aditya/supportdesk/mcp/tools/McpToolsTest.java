package com.aditya.supportdesk.mcp.tools;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aditya.supportdesk.mcp.client.ArticleClient;
import com.aditya.supportdesk.mcp.client.Models.ArticleMatch;
import com.aditya.supportdesk.mcp.client.Models.Comment;
import com.aditya.supportdesk.mcp.client.Models.Suggestion;
import com.aditya.supportdesk.mcp.client.Models.Ticket;
import com.aditya.supportdesk.mcp.client.Models.TicketPage;
import com.aditya.supportdesk.mcp.client.TicketServiceClient;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Talks to the running server over MCP, the way Claude Desktop or another MCP client would. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class McpToolsTest {

    @LocalServerPort
    int port;

    @MockitoBean
    TicketServiceClient tickets;

    @MockitoBean
    ArticleClient articles;

    private McpSyncClient mcp;

    @BeforeEach
    void connect() {
        mcp = McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                        .build())
                .build();
        mcp.initialize();
    }

    @AfterEach
    void disconnect() {
        mcp.closeGracefully();
    }

    @Test
    void listsTheSupportDeskTools() {
        List<Tool> tools = mcp.listTools().tools();

        assertThat(tools)
                .extracting(Tool::name)
                .containsExactlyInAnyOrder("search_tickets", "get_ticket", "search_articles", "add_comment");
    }

    @Test
    void searchTicketsPassesFiltersToTheTicketService() {
        when(tickets.searchTickets("OPEN", "HIGH", 5))
                .thenReturn(new TicketPage(List.of(ticket(3L, "Payment failed")), 0, 5, 1, 1));

        String text = call("search_tickets", Map.of("status", "open", "priority", "high", "limit", 5));

        assertThat(text).contains("Payment failed");
    }

    @Test
    void getTicketReturnsCommentsAndTheDraftReply() {
        when(tickets.getTicket(3L)).thenReturn(ticket(3L, "Payment failed"));
        when(tickets.getComments(3L))
                .thenReturn(List.of(new Comment(1L, "riya@example.com", "Any update?", Instant.now())));
        when(tickets.getSuggestion(3L))
                .thenReturn(new Suggestion(3L, "The bank reverses it in 5 to 7 days.", List.of("Payment failed")));

        String text = call("get_ticket", Map.of("ticketId", 3));

        assertThat(text).contains("Any update?").contains("The bank reverses it in 5 to 7 days.");
    }

    @Test
    void searchArticlesReturnsMatches() {
        when(articles.search("refund", 3))
                .thenReturn(List.of(new ArticleMatch(6L, "When will I get my refund?", "Refunds are issued...", 0.9)));

        assertThat(call("search_articles", Map.of("query", "refund"))).contains("When will I get my refund?");
    }

    @Test
    void addCommentPostsToTheTicket() {
        when(tickets.addComment(3L, "We are checking with the bank."))
                .thenReturn(new Comment(
                        9L, "mcp-agent@supportdesk.local", "We are checking with the bank.", Instant.now()));

        call("add_comment", Map.of("ticketId", 3, "text", "We are checking with the bank."));

        verify(tickets).addComment(3L, "We are checking with the bank.");
    }

    private String call(String tool, Map<String, Object> arguments) {
        CallToolResult result = mcp.callTool(new CallToolRequest(tool, arguments));
        assertThat(result.isError()).isNotEqualTo(Boolean.TRUE);
        return result.content().stream()
                .map(content -> ((TextContent) content).text())
                .reduce("", String::concat);
    }

    private static Ticket ticket(Long id, String title) {
        return new Ticket(
                id,
                title,
                "Details",
                "OPEN",
                "HIGH",
                "BILLING",
                null,
                "riya@example.com",
                Instant.now(),
                Instant.now());
    }
}
