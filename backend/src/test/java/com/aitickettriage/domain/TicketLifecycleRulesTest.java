package com.aitickettriage.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TicketLifecycleRulesTest {

    @Test
    void shouldAllowConfiguredTransitions() {
        assertTrue(TicketLifecycleRules.canTransition(TicketStatus.NEW, TicketStatus.TRIAGED));
        assertTrue(TicketLifecycleRules.canTransition(TicketStatus.TRIAGED, TicketStatus.RESOLVED));
        assertTrue(TicketLifecycleRules.canTransition(TicketStatus.CLOSED, TicketStatus.IN_REVIEW));
    }

    @Test
    void shouldRejectInvalidTransitions() {
        assertFalse(TicketLifecycleRules.canTransition(TicketStatus.NEW, TicketStatus.RESOLVED));
        assertFalse(TicketLifecycleRules.canTransition(TicketStatus.RESOLVED, TicketStatus.NEW));
    }

    @Test
    void shouldComputeDefaultSlaByPriority() {
        Instant now = Instant.parse("2025-01-01T00:00:00Z");
        assertTrue(SlaPolicy.defaultDueAt(Priority.P0, now).equals(now.plusSeconds(4 * 3600)));
        assertTrue(SlaPolicy.defaultDueAt(Priority.P2, now).equals(now.plusSeconds(72 * 3600)));
    }
}
