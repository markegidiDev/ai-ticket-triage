package com.aitickettriage.api;

import com.aitickettriage.api.dto.AddCommentRequest;
import com.aitickettriage.api.dto.AdminStatsResponse;
import com.aitickettriage.api.dto.AdminTicketListResponse;
import com.aitickettriage.api.dto.AuditEventResponse;
import com.aitickettriage.api.dto.PatchTicketRequest;
import com.aitickettriage.api.dto.TicketDetailResponse;
import com.aitickettriage.application.AdminTicketFilter;
import com.aitickettriage.application.PatchTicketCommand;
import com.aitickettriage.application.StatsService;
import com.aitickettriage.application.TicketService;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketComment;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/tickets")
public class AdminTicketController {

    private final TicketService ticketService;
    private final StatsService statsService;
    private final ApiMapper apiMapper;

    public AdminTicketController(TicketService ticketService, StatsService statsService, ApiMapper apiMapper) {
        this.ticketService = ticketService;
        this.statsService = statsService;
        this.apiMapper = apiMapper;
    }

    @GetMapping
    public AdminTicketListResponse listAdminTickets(
            @RequestParam(required = false) com.aitickettriage.domain.TicketStatus status,
            @RequestParam(required = false) com.aitickettriage.domain.Priority priority,
            @RequestParam(required = false) Instant createdFrom,
            @RequestParam(required = false) Instant createdTo,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String assignee,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable
    ) {
        AdminTicketFilter filter = new AdminTicketFilter(status, priority, createdFrom, createdTo, tag, assignee);
        return apiMapper.toAdminTicketListResponse(ticketService.listAdmin(filter, pageable));
    }

    @PatchMapping("/{id}")
    public TicketDetailResponse patchTicket(
            @PathVariable UUID id,
            @RequestBody PatchTicketRequest request,
            Authentication authentication
    ) {
        Ticket updated = ticketService.patchTicket(
                id,
                new PatchTicketCommand(request.status(), request.priority(), request.assignee(), request.slaDueAt()),
                authentication.getName()
        );
        List<AuditEvent> auditEvents = ticketService.getAuditEvents(id);
        return apiMapper.toTicketDetailResponse(updated, auditEvents);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTicket(@PathVariable UUID id, Authentication authentication) {
        ticketService.deleteTicket(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<com.aitickettriage.api.dto.CommentResponse> addAdminComment(
            @PathVariable UUID id,
            @Valid @RequestBody AddCommentRequest request,
            Authentication authentication
    ) {
        TicketComment comment = ticketService.addAdminComment(id, authentication.getName(), request.body());
        return ResponseEntity.status(HttpStatus.CREATED).body(apiMapper.toCommentResponse(comment));
    }

    @GetMapping("/{id}/audit")
    public List<AuditEventResponse> getAudit(@PathVariable UUID id) {
        return ticketService.getAuditEvents(id).stream().map(apiMapper::toAuditEventResponse).toList();
    }

    @GetMapping("/stats")
    public AdminStatsResponse getStats() {
        StatsService.AdminStats stats = statsService.getStats();
        return new AdminStatsResponse(
                stats.totalTickets(),
                stats.openTickets(),
                stats.triagedTickets(),
                stats.resolvedTickets(),
                stats.closedTickets(),
                stats.ticketsByPriority(),
                stats.ticketsByCategory(),
                stats.avgConfidence(),
                stats.autoTriagedCount()
        );
    }
}
