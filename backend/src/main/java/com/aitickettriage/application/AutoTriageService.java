package com.aitickettriage.application;

import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

/**
 * Triggers AI triage automatically and asynchronously after ticket creation.
 * Uses @TransactionalEventListener to ensure the ticket is committed before triage runs.
 */
@Service
public class AutoTriageService {

    private static final Logger log = LoggerFactory.getLogger(AutoTriageService.class);

    private final TriageService triageService;

    public AutoTriageService(TriageService triageService) {
        this.triageService = triageService;
    }

    /**
     * Event record published after a ticket is created and committed.
     */
    public record TicketCreatedEvent(UUID ticketId) {}

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketCreated(TicketCreatedEvent event) {
        try {
            log.info("Auto-triage started for ticket {}", event.ticketId());
            triageService.triageInternal(event.ticketId(), "system");
            log.info("Auto-triage completed for ticket {}", event.ticketId());
        } catch (Exception e) {
            log.warn("Auto-triage failed for ticket {}: {}", event.ticketId(), e.getMessage());
        }
    }
}
