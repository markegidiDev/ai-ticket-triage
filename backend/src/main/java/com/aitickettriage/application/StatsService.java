package com.aitickettriage.application;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TicketStatus;
import com.aitickettriage.domain.TriageCategory;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatsService {

    private static final Logger log = LoggerFactory.getLogger(StatsService.class);

    private final TicketRepositoryPort ticketRepository;
    private final TriageResultRepositoryPort triageResultRepository;

    public StatsService(TicketRepositoryPort ticketRepository, TriageResultRepositoryPort triageResultRepository) {
        this.ticketRepository = ticketRepository;
        this.triageResultRepository = triageResultRepository;
    }

    @Transactional(readOnly = true)
    public AdminStats getStats() {
        try {
            long total = ticketRepository.count();
            long open = ticketRepository.countByStatus(TicketStatus.NEW);
            long triaged = ticketRepository.countByStatus(TicketStatus.TRIAGED);
            long inReview = ticketRepository.countByStatus(TicketStatus.IN_REVIEW);
            long resolved = ticketRepository.countByStatus(TicketStatus.RESOLVED);
            long closed = ticketRepository.countByStatus(TicketStatus.CLOSED);

            Map<String, Long> byPriority = new LinkedHashMap<>();
            for (Priority p : Priority.values()) {
                byPriority.put(p.name(), ticketRepository.countByPriority(p));
            }

            Map<String, Long> byCategory = new LinkedHashMap<>();
            for (TriageCategory c : TriageCategory.values()) {
                byCategory.put(c.name(), triageResultRepository.countByCategory(c));
            }

            Double avgConfidence = triageResultRepository.averageConfidence();
            long autoTriagedCount = triageResultRepository.count();

            return new AdminStats(total, open + inReview, triaged, resolved, closed, byPriority, byCategory, avgConfidence, autoTriagedCount);
        } catch (Exception e) {
            log.error("Failed to compute admin stats", e);
            throw e;
        }
    }

    public record AdminStats(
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
}
