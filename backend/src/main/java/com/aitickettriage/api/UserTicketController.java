package com.aitickettriage.api;

import com.aitickettriage.api.dto.AddCommentRequest;
import com.aitickettriage.api.dto.CommentResponse;
import com.aitickettriage.api.dto.CreateTicketRequest;
import com.aitickettriage.api.dto.PageResponse;
import com.aitickettriage.api.dto.TicketDetailResponse;
import com.aitickettriage.api.dto.TicketListItemResponse;
import com.aitickettriage.application.TicketService;
import com.aitickettriage.application.exception.InvalidRequestException;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketComment;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tickets")
public class UserTicketController {

    private final TicketService ticketService;
    private final ApiMapper apiMapper;

    public UserTicketController(TicketService ticketService, ApiMapper apiMapper) {
        this.ticketService = ticketService;
        this.apiMapper = apiMapper;
    }

    @PostMapping
    public ResponseEntity<TicketDetailResponse> createTicket(@Valid @RequestBody CreateTicketRequest request, Authentication authentication) {
        Ticket created = ticketService.createTicket(authentication.getName(), request.title(), request.description(), request.priority());
        Ticket ticket = ticketService.getTicketForUser(created.getId(), authentication.getName(), isAdmin(authentication));
        List<AuditEvent> auditEvents = ticketService.getAuditEventsForTicket(ticket.getId(), authentication.getName(), isAdmin(authentication));
        return ResponseEntity.status(HttpStatus.CREATED).body(apiMapper.toTicketDetailResponse(ticket, auditEvents));
    }

    @GetMapping("/{id}")
    public TicketDetailResponse getTicket(@PathVariable UUID id, Authentication authentication) {
        boolean admin = isAdmin(authentication);
        Ticket ticket = ticketService.getTicketForUser(id, authentication.getName(), admin);
        List<AuditEvent> auditEvents = ticketService.getAuditEventsForTicket(id, authentication.getName(), admin);
        return apiMapper.toTicketDetailResponse(ticket, auditEvents);
    }

    @GetMapping
    public PageResponse<TicketListItemResponse> listMine(
            @RequestParam(defaultValue = "true") boolean mine,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable,
            Authentication authentication
    ) {
        if (!mine) {
            throw new InvalidRequestException("Only mine=true is supported for USER endpoint");
        }
        return apiMapper.toPageResponse(ticketService.listMine(authentication.getName(), pageable));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentResponse> addComment(
            @PathVariable UUID id,
            @Valid @RequestBody AddCommentRequest request,
            Authentication authentication
    ) {
        TicketComment comment = ticketService.addUserComment(id, authentication.getName(), request.body());
        return ResponseEntity.status(HttpStatus.CREATED).body(apiMapper.toCommentResponse(comment));
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));
    }
}
