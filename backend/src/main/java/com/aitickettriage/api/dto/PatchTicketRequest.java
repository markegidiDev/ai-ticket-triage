package com.aitickettriage.api.dto;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import java.time.Instant;

public record PatchTicketRequest(
        TicketStatus status,
        Priority priority,
        String assignee,
        Instant slaDueAt
) {
}
