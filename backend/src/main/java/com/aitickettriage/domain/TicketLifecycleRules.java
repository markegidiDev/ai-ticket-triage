package com.aitickettriage.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class TicketLifecycleRules {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(TicketStatus.NEW, EnumSet.of(TicketStatus.TRIAGED, TicketStatus.IN_REVIEW, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.TRIAGED, EnumSet.of(TicketStatus.IN_REVIEW, TicketStatus.RESOLVED, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.IN_REVIEW, EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.RESOLVED, EnumSet.of(TicketStatus.CLOSED, TicketStatus.IN_REVIEW));
        ALLOWED_TRANSITIONS.put(TicketStatus.CLOSED, EnumSet.of(TicketStatus.IN_REVIEW));
    }

    private TicketLifecycleRules() {
    }

    public static boolean canTransition(TicketStatus from, TicketStatus to) {
        if (from == null || to == null) {
            return false;
        }
        if (from == to) {
            return true;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }
}
