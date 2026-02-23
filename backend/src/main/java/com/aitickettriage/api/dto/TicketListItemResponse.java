package com.aitickettriage.api.dto;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import java.time.Instant;
import java.util.UUID;

public record TicketListItemResponse(
        UUID id,
        String title,
        TicketStatus status,
        Priority priority,
        String assignedTo,
        Instant slaDueAt,
        Instant createdAt,
        Instant updatedAt
) {
}
