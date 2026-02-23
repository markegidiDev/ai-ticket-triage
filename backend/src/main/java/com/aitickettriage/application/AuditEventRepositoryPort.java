package com.aitickettriage.application;

import com.aitickettriage.domain.AuditEvent;
import java.util.List;
import java.util.UUID;

public interface AuditEventRepositoryPort {

    AuditEvent save(AuditEvent event);

    List<AuditEvent> findByTicketId(UUID ticketId);

    void deleteByTicketId(UUID ticketId);
}
