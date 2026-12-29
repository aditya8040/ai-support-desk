package com.aditya.supportdesk.ticket.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.ticket.domain.Role;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class AuthApiTest extends ApiIntegrationTest {

    @Test
    void registerThenLogin() {
        ResponseEntity<Map<String, Object>> registered = anonymous()
                .post(
                        "/api/auth/register",
                        Map.of("email", "Neha@Example.com", "password", PASSWORD, "fullName", "Neha Patil"));

        assertThat(registered.getStatusCode().value()).isEqualTo(201);
        assertThat(registered.getBody())
                .containsEntry("email", "neha@example.com")
                .containsEntry("role", "CUSTOMER")
                .doesNotContainKey("passwordHash");

        ResponseEntity<Map<String, Object>> login =
                anonymous().post("/api/auth/login", Map.of("email", "neha@example.com", "password", PASSWORD));

        assertThat(login.getStatusCode().value()).isEqualTo(200);
        assertThat(login.getBody()).containsKey("accessToken").containsEntry("tokenType", "Bearer");
    }

    @Test
    void duplicateEmailIsRejected() {
        Map<String, String> request = Map.of("email", "dup@example.com", "password", PASSWORD, "fullName", "Dup");
        anonymous().post("/api/auth/register", request);

        assertThat(anonymous()
                        .post("/api/auth/register", request)
                        .getStatusCode()
                        .value())
                .isEqualTo(409);
    }

    @Test
    void wrongPasswordIsRejected() {
        ResponseEntity<Map<String, Object>> response =
                anonymous().post("/api/auth/login", Map.of("email", "nobody@example.com", "password", "wrong-pass"));

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).containsEntry("detail", "Invalid email or password");
    }

    @Test
    void ticketsRequireAToken() {
        assertThat(anonymous().get("/api/tickets").getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void healthAndApiDocsArePublic() {
        assertThat(anonymous().get("/actuator/health").getStatusCode().value()).isEqualTo(200);
        assertThat(anonymous().get("/v3/api-docs").getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void serviceAccountIsCreatedOnStartupAsAnAgent() {
        ResponseEntity<Map<String, Object>> login = anonymous()
                .post(
                        "/api/auth/login",
                        Map.of("email", "mcp-agent@supportdesk.local", "password", "local-service-password"));

        assertThat(login.getStatusCode().value()).isEqualTo(200);
        assertThat(users.findByEmailIgnoreCase("mcp-agent@supportdesk.local"))
                .hasValueSatisfying(user -> assertThat(user.getRole()).isEqualTo(Role.AGENT));
    }
}
