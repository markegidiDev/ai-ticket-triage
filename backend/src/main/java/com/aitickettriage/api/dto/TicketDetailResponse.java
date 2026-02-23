package com.aitickettriage.api.dto;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TicketDetailResponse(
        UUID id,
        String title,
        String description,
        TicketStatus status,
        Priority priority,
        Instant slaDueAt,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String assignedTo,
        List<String> tags,
        List<CommentResponse> comments,
        TriageResponse triageResult,
        List<AuditEventResponse> auditEvents
) {
}
