package com.aitickettriage.api;

import com.aitickettriage.api.dto.AdminTicketListResponse;
import com.aitickettriage.api.dto.AuditEventResponse;
import com.aitickettriage.api.dto.CommentResponse;
import com.aitickettriage.api.dto.PageResponse;
import com.aitickettriage.api.dto.TicketDetailResponse;
import com.aitickettriage.api.dto.TicketListItemResponse;
import com.aitickettriage.api.dto.TriageResponse;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketComment;
import com.aitickettriage.domain.TriageResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class ApiMapper {

    private final ObjectMapper objectMapper;

    public ApiMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public TicketListItemResponse toTicketListItem(Ticket ticket) {
        return new TicketListItemResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getAssignedTo(),
                ticket.getSlaDueAt(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public CommentResponse toCommentResponse(TicketComment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getAuthor(),
                comment.getAuthorRole(),
                comment.getBody(),
                comment.getCreatedAt()
        );
    }

    public TriageResponse toTriageResponse(TriageResult triageResult) {
        if (triageResult == null) {
            return null;
        }
        return new TriageResponse(
                triageResult.getId(),
                triageResult.getModel(),
                triageResult.getSummary(),
                triageResult.getCategory(),
                triageResult.getSuggestedPriority(),
                triageResult.getSuggestedAssignee(),
                triageResult.getTags().stream().sorted().collect(Collectors.toList()),
                triageResult.getConfidence(),
                triageResult.getCreatedAt()
        );
    }

    public AuditEventResponse toAuditEventResponse(AuditEvent event) {
        JsonNode metadata = null;
        if (event.getMetadataJson() != null && !event.getMetadataJson().isBlank()) {
            try {
                metadata = objectMapper.readTree(event.getMetadataJson());
            } catch (Exception ignored) {
                metadata = null;
            }
        }
        return new AuditEventResponse(
                event.getId(),
                event.getType(),
                event.getActor(),
                event.getOccurredAt(),
                metadata
        );
    }

    public TicketDetailResponse toTicketDetailResponse(Ticket ticket, List<AuditEvent> auditEvents) {
        List<String> tags = ticket.getTags().stream().map(tag -> tag.getName()).sorted().toList();
        Map<UUID, TicketComment> uniqueComments = ticket.getComments().stream()
                .sorted(Comparator.comparing(TicketComment::getCreatedAt))
                .collect(Collectors.toMap(
                        TicketComment::getId,
                        c -> c,
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
        List<CommentResponse> comments = uniqueComments.values().stream()
                .map(this::toCommentResponse)
                .toList();
        List<AuditEventResponse> mappedAudit = auditEvents.stream().map(this::toAuditEventResponse).toList();

        return new TicketDetailResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getSlaDueAt(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getCreatedBy(),
                ticket.getAssignedTo(),
                tags,
                comments,
                toTriageResponse(ticket.getTriageResult()),
                mappedAudit
        );
    }

    public PageResponse<TicketListItemResponse> toPageResponse(Page<Ticket> page) {
        return new PageResponse<>(
                page.getContent().stream().map(this::toTicketListItem).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    public AdminTicketListResponse toAdminTicketListResponse(Page<Ticket> page) {
        return new AdminTicketListResponse(
                page.getContent().stream().map(this::toTicketListItem).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }
}
