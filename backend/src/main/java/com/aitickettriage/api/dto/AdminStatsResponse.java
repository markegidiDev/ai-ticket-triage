package com.aitickettriage.api.dto;

import java.util.Map;

public record AdminStatsResponse(
        long totalTickets,
        long openTickets,
        long triagedTickets,
        long resolvedTickets,
        long closedTickets,
        Map<String, Long> ticketsByPriority,
        Map<String, Long> ticketsByCategory,
        Double avgConfidence,
        long autoTriagedCount
) {
}
