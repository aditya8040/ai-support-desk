package com.aditya.supportdesk.ticket.demo;

import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.User;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import com.aditya.supportdesk.ticket.repository.UserRepository;
import com.aditya.supportdesk.ticket.security.CurrentUser;
import com.aditya.supportdesk.ticket.service.TicketService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * With the {@code demo} profile, creates one user per role and a few sample tickets, so the app
 * can be tried straight away. Runs only on an empty database.
 */
@Component
@Profile("demo")
class DemoDataInitializer implements ApplicationRunner {

    static final String PASSWORD = "demo-password";

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private static final List<SampleTicket> TICKETS = List.of(
            new SampleTicket(
                    "Refund not received",
                    "I returned my headphones 9 days ago and the pickup was done, but I still have no refund."),
            new SampleTicket(
                    "Charged twice for order 48213",
                    "My card statement shows two charges of Rs 2,499 for the same order. Please refund one."),
            new SampleTicket(
                    "Cannot reset my password",
                    "I clicked Forgot password three times and no email arrives. I need to log in to track an order."),
            new SampleTicket(
                    "App crashes when I open my cart",
                    "Since yesterday the Android app closes as soon as I tap the cart. I am on version 5.2."),
            new SampleTicket(
                    "Order is 5 days late",
                    "Order 47790 was promised for Monday and tracking has not changed since it left the warehouse."));

    private final UserRepository users;
    private final TicketRepository tickets;
    private final TicketService ticketService;
    private final PasswordEncoder passwordEncoder;

    DemoDataInitializer(
            UserRepository users,
            TicketRepository tickets,
            TicketService ticketService,
            PasswordEncoder passwordEncoder) {
        this.users = users;
        this.tickets = tickets;
        this.ticketService = ticketService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (tickets.count() > 0) {
            return;
        }
        User customer = createUser("customer@demo.local", "Riya Shah", Role.CUSTOMER);
        createUser("agent@demo.local", "Arjun Mehta", Role.AGENT);
        createUser("admin@demo.local", "Neha Patil", Role.ADMIN);

        CurrentUser author = new CurrentUser(customer.getEmail(), customer.getRole());
        TICKETS.forEach(ticket -> ticketService.create(ticket.title(), ticket.description(), author));
        log.info("Demo data ready: log in as customer@demo.local, agent@demo.local or admin@demo.local");
    }

    private User createUser(String email, String name, Role role) {
        return users.findByEmailIgnoreCase(email)
                .orElseGet(() -> users.save(new User(email, passwordEncoder.encode(PASSWORD), name, role)));
    }

    private record SampleTicket(String title, String description) {}
}
