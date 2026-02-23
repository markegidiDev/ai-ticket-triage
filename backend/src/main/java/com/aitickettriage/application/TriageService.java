package com.aitickettriage.application;

import com.aitickettriage.application.exception.NotFoundException;
import com.aitickettriage.domain.AssignedBy;
import com.aitickettriage.domain.Assignment;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.AuditType;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Tag;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketComment;
import com.aitickettriage.domain.TicketStatus;
import com.aitickettriage.domain.TriageCategory;
import com.aitickettriage.domain.TriageResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TriageService {

    private final TicketRepositoryPort ticketRepository;
    private final TriageResultRepositoryPort triageResultRepository;
    private final TagRepositoryPort tagRepository;
    private final AssignmentRepositoryPort assignmentRepository;
    private final AuditEventRepositoryPort auditEventRepository;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    public TriageService(
            TicketRepositoryPort ticketRepository,
            TriageResultRepositoryPort triageResultRepository,
            TagRepositoryPort tagRepository,
            AssignmentRepositoryPort assignmentRepository,
            AuditEventRepositoryPort auditEventRepository,
            LlmClient llmClient,
            ObjectMapper objectMapper
    ) {
        this.ticketRepository = ticketRepository;
        this.triageResultRepository = triageResultRepository;
        this.tagRepository = tagRepository;
        this.assignmentRepository = assignmentRepository;
        this.auditEventRepository = auditEventRepository;
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public TriageResult triage(UUID ticketId, String actor) {
        return triageInternal(ticketId, actor);
    }

    /**
     * Internal triage logic without security check — used by async auto-triage on ticket creation.
     */
    @Transactional
    public TriageResult triageInternal(UUID ticketId, String actor) {
        Ticket ticket = ticketRepository.findByIdForUpdate(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found"));

        TriageResult existing = triageResultRepository.findByTicketId(ticketId).orElse(null);
        if (existing != null) {
            return existing;
        }

        List<String> recentComments = ticket.getComments().stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .limit(5)
                .map(TicketComment::getBody)
                .toList();

        TriageSuggestion suggestion;
        boolean fallback = false;
        String errorCode = null;
        List<String> validationErrors = List.of();

        try {
            suggestion = llmClient.triageTicket(new TriagePrompt(ticket.getTitle(), ticket.getDescription(), recentComments));
            validationErrors = validateSuggestion(suggestion);
            if (!validationErrors.isEmpty()) {
                fallback = true;
                errorCode = "INVALID_TRIAGE_OUTPUT";
                suggestion = buildFallback(ticket, errorCode, validationErrors);
            }
        } catch (RuntimeException ex) {
            fallback = true;
            errorCode = "LLM_FAILURE";
            validationErrors = List.of(ex.getMessage());
            suggestion = buildFallback(ticket, errorCode, validationErrors);
        }

        List<String> normalizedTags = normalizeTags(suggestion.tags());
        Set<Tag> persistedTags = resolveTags(normalizedTags);
        for (Tag tag : persistedTags) {
            ticket.addTag(tag);
        }

        TriageResult triageResult = new TriageResult();
        triageResult.setTicket(ticket);
        triageResult.setModel(suggestion.model());
        triageResult.setSummary(suggestion.summary());
        triageResult.setCategory(suggestion.category());
        triageResult.setSuggestedPriority(suggestion.suggestedPriority());
        triageResult.setSuggestedAssignee(suggestion.suggestedAssignee());
        triageResult.setTags(normalizedTags);
        triageResult.setConfidence(suggestion.confidence());
        triageResult.setRawResponseJson(suggestion.rawResponseJson());
        TriageResult saved = triageResultRepository.save(triageResult);

        ticket.setTriageResult(saved);
        if (ticket.getStatus() == TicketStatus.NEW) {
            ticket.setStatus(TicketStatus.TRIAGED);
        }

        if (ticket.getAssignedTo() == null || ticket.getAssignedTo().isBlank()) {
            ticket.setAssignedTo(suggestion.suggestedAssignee());
            assignmentRepository.save(new Assignment(UUID.randomUUID(), ticketId, suggestion.suggestedAssignee(), AssignedBy.AI));
            recordAudit(
                    ticketId,
                    AuditType.ASSIGNED,
                    actor,
                    Map.of("assignedBy", AssignedBy.AI.name(), "assignee", suggestion.suggestedAssignee())
            );
        }

        ticketRepository.save(ticket);

        Map<String, Object> triageMetadata = new LinkedHashMap<>();
        triageMetadata.put("mode", fallback ? "FALLBACK" : "MODEL");
        triageMetadata.put("model", suggestion.model());
        triageMetadata.put("errorCode", errorCode);
        triageMetadata.put("validationErrors", validationErrors);
        triageMetadata.put("category", suggestion.category().name());
        triageMetadata.put("suggestedPriority", suggestion.suggestedPriority().name());
        triageMetadata.put("confidence", suggestion.confidence());
        recordAudit(ticketId, AuditType.TRIAGED, actor, triageMetadata);
        return saved;
    }

    private TriageSuggestion buildFallback(Ticket ticket, String errorCode, List<String> validationErrors) {
        String description = ticket.getDescription() == null ? "" : ticket.getDescription().trim();
        String excerpt = description.length() > 250 ? description.substring(0, 250) + "..." : description;
        String summary = "Fallback triage for \"" + ticket.getTitle() + "\": " + excerpt;
        return new TriageSuggestion(
                "fallback",
                summary,
                TriageCategory.OTHER,
                Priority.P2,
                "support-tier-1",
                List.of("needs-review"),
                0.2,
                "{\"mode\":\"fallback\",\"errorCode\":\"" + errorCode + "\"}",
                validationErrors
        );
    }

    private List<String> validateSuggestion(TriageSuggestion suggestion) {
        List<String> errors = new ArrayList<>();
        if (suggestion == null) {
            errors.add("Triage suggestion is null");
            return errors;
        }
        if (suggestion.summary() == null || suggestion.summary().length() < 20 || suggestion.summary().length() > 500) {
            errors.add("summary length must be between 20 and 500");
        }
        if (suggestion.category() == null) {
            errors.add("category is required");
        }
        if (suggestion.suggestedPriority() == null) {
            errors.add("suggested_priority is required");
        }
        if (suggestion.suggestedAssignee() == null || suggestion.suggestedAssignee().trim().length() < 2
                || suggestion.suggestedAssignee().trim().length() > 80) {
            errors.add("suggested_assignee length must be between 2 and 80");
        }
        if (suggestion.tags() == null || suggestion.tags().isEmpty() || suggestion.tags().size() > 5) {
            errors.add("tags size must be between 1 and 5");
        } else if (suggestion.tags().stream().anyMatch(t -> t == null || t.trim().length() < 2 || t.trim().length() > 30)) {
            errors.add("each tag length must be between 2 and 30");
        }
        if (suggestion.confidence() < 0.0 || suggestion.confidence() > 1.0) {
            errors.add("confidence must be between 0 and 1");
        }
        if (suggestion.validationErrors() != null && !suggestion.validationErrors().isEmpty()) {
            errors.addAll(suggestion.validationErrors());
        }
        return errors;
    }

    private List<String> normalizeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of("needs-review");
        }
        return tags.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\- ]", "").replace(' ', '-'))
                .filter(t -> !t.isBlank())
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
    }

    private Set<Tag> resolveTags(Collection<String> names) {
        if (names == null || names.isEmpty()) {
            return Set.of();
        }
        List<Tag> existing = tagRepository.findByNameIn(names);
        Map<String, Tag> map = existing.stream().collect(Collectors.toMap(Tag::getName, t -> t));
        Set<Tag> result = new LinkedHashSet<>(existing);
        for (String name : names) {
            if (!map.containsKey(name)) {
                Tag created = tagRepository.save(new Tag(UUID.randomUUID(), name));
                result.add(created);
                map.put(name, created);
            }
        }
        return result;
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
        auditEventRepository.save(new AuditEvent(UUID.randomUUID(), ticketId, type, actor, metadataJson));
    }
}
