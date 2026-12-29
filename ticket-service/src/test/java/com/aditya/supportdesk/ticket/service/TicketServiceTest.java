package com.aditya.supportdesk.ticket.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.repository.CommentRepository;
import com.aditya.supportdesk.ticket.repository.TicketRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    TicketRepository tickets;

    @Mock
    CommentRepository comments;

    @InjectMocks
    TicketService service;

    @Test
    void newTicketIsOpenWithUnsetPriority() {
        when(tickets.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        Ticket ticket = service.create("Login fails", "I get a 500 error", "riya@example.com");

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getPriority()).isEqualTo(TicketPriority.UNSET);
        assertThat(ticket.getCreatedBy()).isEqualTo("riya@example.com");
    }

    @Test
    void missingTicketThrowsNotFound() {
        when(tickets.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessage("Ticket 42 not found");
    }

    @Test
    void closedTicketCannotBeReopened() {
        Ticket ticket = new Ticket("Old issue", "Done", "riya@example.com");
        ticket.setStatus(TicketStatus.CLOSED);
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.changeStatus(1L, TicketStatus.OPEN))
                .isInstanceOf(InvalidStatusChangeException.class);
    }

    @Test
    void statusCanMoveForward() {
        Ticket ticket = new Ticket("Payment stuck", "Money debited, no order", "riya@example.com");
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));

        Ticket updated = service.changeStatus(1L, TicketStatus.IN_PROGRESS);

        assertThat(updated.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }
}
