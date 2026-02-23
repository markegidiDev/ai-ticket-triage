package com.aitickettriage.application;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import java.time.Instant;

public record AdminTicketFilter(
        TicketStatus status,
        Priority priority,
        Instant createdFrom,
        Instant createdTo,
        String tag,
        String assignee
) {
}
