package com.aditya.supportdesk.ticket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aditya.supportdesk.common.events.TicketCreatedEvent;
import com.aditya.supportdesk.common.events.TicketEnrichedEvent;
import com.aditya.supportdesk.ticket.domain.Role;
import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.repository.CommentRepository;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import com.aditya.supportdesk.ticket.security.CurrentUser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final CurrentUser RIYA = new CurrentUser("riya@example.com", Role.CUSTOMER);
    private static final CurrentUser ARJUN = new CurrentUser("arjun@example.com", Role.CUSTOMER);
    private static final CurrentUser AGENT = new CurrentUser("agent@example.com", Role.AGENT);

    @Mock
    TicketRepository tickets;

    @Mock
    CommentRepository comments;

    @Mock
    ApplicationEventPublisher events;

    @InjectMocks
    TicketService service;

    @Test
    void newTicketIsOpenWithUnsetPriorityAndOwnedByCreator() {
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket ticket = service.create("Login fails", "I get a 500 error", RIYA);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.UNSET);
        assertThat(ticket.getCreatedBy()).isEqualTo("riya@example.com");
        verify(events).publishEvent(any(TicketCreatedEvent.class));
    }

    @Test
    void missingTicketThrowsNotFound() {
        when(tickets.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(42L, AGENT))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessage("Ticket 42 not found");
    }

    @Test
    void customerCannotSeeAnotherCustomersTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(new Ticket("Refund", "Where is it?", "riya@example.com")));

        assertThatThrownBy(() -> service.get(1L, ARJUN)).isInstanceOf(TicketNotFoundException.class);
    }

    @Test
    void agentCanSeeAnyTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(new Ticket("Refund", "Where is it?", "riya@example.com")));

        assertThat(service.get(1L, AGENT).getTitle()).isEqualTo("Refund");
    }

    @Test
    void customerSearchIsLimitedToOwnTickets() {
        service.search(null, null, RIYA, Pageable.unpaged());
        verify(tickets).search(isNull(), isNull(), eq("riya@example.com"), any());

        service.search(null, null, AGENT, Pageable.unpaged());
        verify(tickets).search(isNull(), isNull(), isNull(), any());
    }

    @Test
    void closedTicketCannotBeReopened() {
        Ticket ticket = new Ticket("Old issue", "Done", "riya@example.com");
        ticket.setStatus(TicketStatus.CLOSED);
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.changeStatus(1L, TicketStatus.OPEN, AGENT))
                .isInstanceOf(InvalidStatusChangeException.class);
    }

    @Test
    void enrichmentSetsCategorySummaryAndPriority() {
        Ticket ticket = new Ticket("Refund", "Where is it?", "riya@example.com");
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));

        service.applyEnrichment(
                new TicketEnrichedEvent(1L, "BILLING", "HIGH", "Refund delayed.", true, null, List.of()));

        assertThat(ticket.getCategory()).isEqualTo("BILLING");
        assertThat(ticket.getSummary()).isEqualTo("Refund delayed.");
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.HIGH);
    }

    @Test
    void enrichmentDoesNotOverrideAnAgentsPriority() {
        Ticket ticket = new Ticket("Refund", "Where is it?", "riya@example.com");
        ticket.setPriority(TicketPriority.URGENT);
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));

        service.applyEnrichment(
                new TicketEnrichedEvent(1L, "BILLING", "LOW", "Refund delayed.", true, null, List.of()));

        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.URGENT);
    }
}
