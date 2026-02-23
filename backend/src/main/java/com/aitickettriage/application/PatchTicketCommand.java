package com.aitickettriage.application;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import java.time.Instant;

public record PatchTicketCommand(
        TicketStatus status,
        Priority priority,
        String assignee,
        Instant slaDueAt
) {
}
