package com.aditya.supportdesk.ticket.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.aditya.supportdesk.ticket.TestcontainersConfiguration;
import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import com.aditya.supportdesk.ticket.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("demo")
class DemoDataInitializerTest {

    @Autowired
    UserRepository users;

    @Autowired
    TicketRepository tickets;

    @Test
    void demoProfileCreatesOneUserPerRoleAndSampleTickets() {
        assertThat(users.findByEmailIgnoreCase("customer@demo.local"))
                .hasValueSatisfying(u -> assertThat(u.getRole()).isEqualTo(Role.CUSTOMER));
        assertThat(users.findByEmailIgnoreCase("agent@demo.local"))
                .hasValueSatisfying(u -> assertThat(u.getRole()).isEqualTo(Role.AGENT));
        assertThat(users.findByEmailIgnoreCase("admin@demo.local"))
                .hasValueSatisfying(u -> assertThat(u.getRole()).isEqualTo(Role.ADMIN));
        assertThat(tickets.count()).isEqualTo(5);
    }
}
