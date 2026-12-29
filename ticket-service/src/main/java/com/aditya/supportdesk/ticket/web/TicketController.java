package com.aditya.supportdesk.ticket.web;

import com.aditya.supportdesk.ticket.domain.Ticket;
import com.aditya.supportdesk.ticket.domain.TicketPriority;
import com.aditya.supportdesk.ticket.domain.TicketStatus;
import com.aditya.supportdesk.ticket.security.CurrentUser;
import com.aditya.supportdesk.ticket.service.TicketService;
import com.aditya.supportdesk.ticket.web.dto.AddCommentRequest;
import com.aditya.supportdesk.ticket.web.dto.CommentResponse;
import com.aditya.supportdesk.ticket.web.dto.CreateTicketRequest;
import com.aditya.supportdesk.ticket.web.dto.PageResponse;
import com.aditya.supportdesk.ticket.web.dto.SuggestionResponse;
import com.aditya.supportdesk.ticket.web.dto.TicketResponse;
import com.aditya.supportdesk.ticket.web.dto.UpdatePriorityRequest;
import com.aditya.supportdesk.ticket.web.dto.UpdateStatusRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @Valid @RequestBody CreateTicketRequest request, @AuthenticationPrincipal Jwt jwt) {
        Ticket ticket = service.create(request.title(), request.description(), CurrentUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/tickets/" + ticket.getId()))
                .body(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return TicketResponse.from(service.get(id, CurrentUser.from(jwt)));
    }

    @GetMapping
    public PageResponse<TicketResponse> search(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal Jwt jwt) {
        return PageResponse.of(service.search(status, priority, CurrentUser.from(jwt), pageable), TicketResponse::from);
    }

    @GetMapping("/{id}/suggestion")
    public SuggestionResponse suggestion(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return SuggestionResponse.from(service.get(id, CurrentUser.from(jwt)));
    }

    @PatchMapping("/{id}/status")
    public TicketResponse changeStatus(
            @PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request, @AuthenticationPrincipal Jwt jwt) {
        return TicketResponse.from(service.changeStatus(id, request.status(), CurrentUser.from(jwt)));
    }

    @PatchMapping("/{id}/priority")
    public TicketResponse changePriority(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePriorityRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return TicketResponse.from(service.changePriority(id, request.priority(), CurrentUser.from(jwt)));
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(
            @PathVariable Long id, @Valid @RequestBody AddCommentRequest request, @AuthenticationPrincipal Jwt jwt) {
        return CommentResponse.from(service.addComment(id, request.body(), CurrentUser.from(jwt)));
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> comments(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.commentsFor(id, CurrentUser.from(jwt)).stream()
                .map(CommentResponse::from)
                .toList();
    }
}
