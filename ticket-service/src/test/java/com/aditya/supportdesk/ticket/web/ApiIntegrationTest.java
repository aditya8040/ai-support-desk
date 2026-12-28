package com.aditya.supportdesk.ticket.web;

import com.aditya.supportdesk.ticket.TestcontainersConfiguration;
import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.User;
import com.aditya.supportdesk.ticket.repository.UserRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Base class for API tests: a running server, a real PostgreSQL, and helpers to log in as each role. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
abstract class ApiIntegrationTest {

    static final String PASSWORD = "s3cret-pass";

    @LocalServerPort
    int port;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder passwordEncoder;

    ApiClient anonymous() {
        return new ApiClient(port, null);
    }

    ApiClient as(Role role) {
        String email = role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.com";
        users.save(new User(email, passwordEncoder.encode(PASSWORD), "Test " + role, role));
        return new ApiClient(port, login(email));
    }

    String login(String email) {
        Map<String, Object> body = anonymous()
                .post("/api/auth/login", Map.of("email", email, "password", PASSWORD))
                .getBody();
        return (String) body.get("accessToken");
    }
}
