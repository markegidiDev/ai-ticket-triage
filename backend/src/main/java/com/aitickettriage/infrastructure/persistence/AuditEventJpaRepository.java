package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.domain.AuditEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventJpaRepository extends JpaRepository<AuditEvent, UUID> {

    List<AuditEvent> findByTicketIdOrderByOccurredAtAsc(UUID ticketId);

    void deleteByTicketId(UUID ticketId);
}
