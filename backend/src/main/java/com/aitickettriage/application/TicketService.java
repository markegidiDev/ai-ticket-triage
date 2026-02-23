package com.aitickettriage.application;

import com.aitickettriage.application.exception.BusinessRuleException;
import com.aitickettriage.application.exception.InvalidRequestException;
import com.aitickettriage.application.exception.NotFoundException;
import com.aitickettriage.domain.AssignedBy;
import com.aitickettriage.domain.Assignment;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.AuditType;
import com.aitickettriage.domain.AuthorRole;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketComment;
import com.aitickettriage.domain.TicketLifecycleRules;
import com.aitickettriage.domain.TicketStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final TicketRepositoryPort ticketRepository;
    private final CommentRepositoryPort commentRepository;
    private final AssignmentRepositoryPort assignmentRepository;
    private final TriageResultRepositoryPort triageResultRepository;
    private final AuditEventRepositoryPort auditEventRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public TicketService(
            TicketRepositoryPort ticketRepository,
            CommentRepositoryPort commentRepository,
            AssignmentRepositoryPort assignmentRepository,
            TriageResultRepositoryPort triageResultRepository,
            AuditEventRepositoryPort auditEventRepository,
            ApplicationEventPublisher eventPublisher,
            ObjectMapper objectMapper
    ) {
        this.ticketRepository = ticketRepository;
        this.commentRepository = commentRepository;
        this.assignmentRepository = assignmentRepository;
        this.triageResultRepository = triageResultRepository;
        this.auditEventRepository = auditEventRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @Transactional
    public Ticket createTicket(String actor, String title, String description, Priority priority) {
        Ticket ticket = new Ticket(UUID.randomUUID(), title, description, priority, actor);
        Ticket saved = ticketRepository.save(ticket);
        recordAudit(
                saved.getId(),
                AuditType.CREATED,
                actor,
                Map.of(
                        "title", saved.getTitle(),
                        "priority", saved.getPriority().name(),
                        "status", saved.getStatus().name()
                )
        );
        eventPublisher.publishEvent(new AutoTriageService.TicketCreatedEvent(saved.getId()));
        return saved;
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @Transactional(readOnly = true)
    public Ticket getTicketForUser(UUID ticketId, String actor, boolean admin) {
        return admin
                ? ticketRepository.findById(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found"))
                : ticketRepository.findByIdAndCreatedBy(ticketId, actor).orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @Transactional(readOnly = true)
    public Page<Ticket> listMine(String actor, Pageable pageable) {
        return ticketRepository.findMine(actor, pageable);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<Ticket> listAdmin(AdminTicketFilter filter, Pageable pageable) {
        return ticketRepository.findAdmin(filter, pageable);
    }

    @PreAuthorize("hasRole('USER')")
    @Transactional
    public TicketComment addUserComment(UUID ticketId, String actor, String body) {
        Ticket ticket = ticketRepository.findByIdAndCreatedBy(ticketId, actor)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
        TicketComment comment = new TicketComment(UUID.randomUUID(), actor, AuthorRole.USER, body);
        comment.setTicket(ticket);
        TicketComment saved = commentRepository.save(comment);
        recordAudit(
                ticketId,
                AuditType.COMMENT_ADDED,
                actor,
                Map.of("commentId", saved.getId().toString(), "authorRole", AuthorRole.USER.name())
        );
        return saved;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public TicketComment addAdminComment(UUID ticketId, String actor, String body) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
        TicketComment comment = new TicketComment(UUID.randomUUID(), actor, AuthorRole.ADMIN, body);
        comment.setTicket(ticket);
        TicketComment saved = commentRepository.save(comment);
        recordAudit(
                ticketId,
                AuditType.COMMENT_ADDED,
                actor,
                Map.of("commentId", saved.getId().toString(), "authorRole", AuthorRole.ADMIN.name())
        );
        return saved;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Ticket patchTicket(UUID ticketId, PatchTicketCommand command, String actor) {
        if (command == null || (command.status() == null && command.priority() == null
                && command.assignee() == null && command.slaDueAt() == null)) {
            throw new InvalidRequestException("At least one field must be provided");
        }

        Ticket ticket = ticketRepository.findById(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found"));

        if (command.status() != null && command.status() != ticket.getStatus()) {
            if (!TicketLifecycleRules.canTransition(ticket.getStatus(), command.status())) {
                throw new BusinessRuleException("Invalid status transition: " + ticket.getStatus() + " -> " + command.status());
            }
            TicketStatus old = ticket.getStatus();
            ticket.setStatus(command.status());
            recordAudit(
                    ticketId,
                    AuditType.STATUS_CHANGED,
                    actor,
                    Map.of("from", old.name(), "to", command.status().name())
            );
        }

        if (command.priority() != null) {
            ticket.setPriority(command.priority());
        }
        if (command.slaDueAt() != null) {
            ticket.setSlaDueAt(command.slaDueAt());
        }
        if (command.assignee() != null && !command.assignee().isBlank()) {
            String normalized = command.assignee().trim();
            String previous = ticket.getAssignedTo();
            if (!normalized.equals(previous)) {
                ticket.setAssignedTo(normalized);
                assignmentRepository.save(new Assignment(UUID.randomUUID(), ticketId, normalized, AssignedBy.ADMIN));
                Map<String, Object> metadata = new LinkedHashMap<>();
                metadata.put("from", previous);
                metadata.put("to", normalized);
                metadata.put("assignedBy", AssignedBy.ADMIN.name());
                recordAudit(ticketId, AuditType.ASSIGNED, actor, metadata);
            }
        }

        return ticketRepository.save(ticket);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteTicket(UUID ticketId, String actor) {
        Ticket ticket = ticketRepository.findById(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found"));

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("title", ticket.getTitle());
        snapshot.put("description", ticket.getDescription());
        snapshot.put("status", ticket.getStatus().name());
        snapshot.put("priority", ticket.getPriority().name());
        snapshot.put("createdBy", ticket.getCreatedBy());
        snapshot.put("assignedTo", ticket.getAssignedTo());
        snapshot.put("deletedAt", Instant.now().toString());

        commentRepository.deleteByTicketId(ticketId);
        triageResultRepository.deleteByTicketId(ticketId);
        assignmentRepository.deleteByTicketId(ticketId);
        auditEventRepository.deleteByTicketId(ticketId);
        ticketRepository.delete(ticket);

        recordAudit(ticketId, AuditType.DELETED, actor, snapshot);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<AuditEvent> getAuditEvents(UUID ticketId) {
        List<AuditEvent> events = auditEventRepository.findByTicketId(ticketId);
        if (events.isEmpty() && ticketRepository.findById(ticketId).isEmpty()) {
            throw new NotFoundException("Ticket not found");
        }
        return events;
    }

    @PreAuthorize("hasAnyRole('USER','ADMIN')")
    @Transactional(readOnly = true)
    public List<AuditEvent> getAuditEventsForTicket(UUID ticketId, String actor, boolean admin) {
        if (!admin && ticketRepository.findByIdAndCreatedBy(ticketId, actor).isEmpty()) {
            throw new NotFoundException("Ticket not found");
        }
        return auditEventRepository.findByTicketId(ticketId);
    }

    private void recordAudit(UUID ticketId, AuditType type, String actor, Map<String, Object> metadata) {
        String metadataJson = null;
        if (metadata != null && !metadata.isEmpty()) {
            try {
                metadataJson = objectMapper.writeValueAsString(metadata);
            } catch (JsonProcessingException e) {
                metadataJson = "{\"error\":\"metadata-serialization-failed\"}";
            }
        }
        AuditEvent event = new AuditEvent(UUID.randomUUID(), ticketId, type, actor, metadataJson);
        auditEventRepository.save(event);
    }
}
