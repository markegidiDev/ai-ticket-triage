package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.AuditEventRepositoryPort;
import com.aitickettriage.domain.AuditEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class AuditEventRepositoryAdapter implements AuditEventRepositoryPort {

    private final AuditEventJpaRepository auditEventJpaRepository;

    public AuditEventRepositoryAdapter(AuditEventJpaRepository auditEventJpaRepository) {
        this.auditEventJpaRepository = auditEventJpaRepository;
    }

    @Override
    public AuditEvent save(AuditEvent event) {
        return auditEventJpaRepository.save(event);
    }

    @Override
    public List<AuditEvent> findByTicketId(UUID ticketId) {
        return auditEventJpaRepository.findByTicketIdOrderByOccurredAtAsc(ticketId);
    }

    @Override
    public void deleteByTicketId(UUID ticketId) {
        auditEventJpaRepository.deleteByTicketId(ticketId);
    }
}
