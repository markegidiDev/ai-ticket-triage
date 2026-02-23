package com.aitickettriage.domain;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class SlaPolicy {

    private SlaPolicy() {
    }

    public static Instant defaultDueAt(Priority priority, Instant createdAt) {
        Priority resolvedPriority = priority == null ? Priority.P2 : priority;
        Instant base = createdAt == null ? Instant.now() : createdAt;
        return switch (resolvedPriority) {
            case P0 -> base.plus(4, ChronoUnit.HOURS);
            case P1 -> base.plus(24, ChronoUnit.HOURS);
            case P2 -> base.plus(72, ChronoUnit.HOURS);
            case P3 -> base.plus(120, ChronoUnit.HOURS);
        };
    }
}
