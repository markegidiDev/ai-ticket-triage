package com.aitickettriage.application;

import com.aitickettriage.domain.TriageCategory;
import com.aitickettriage.domain.TriageResult;
import java.util.Optional;
import java.util.UUID;

public interface TriageResultRepositoryPort {

    Optional<TriageResult> findByTicketId(UUID ticketId);

    TriageResult save(TriageResult triageResult);

    void deleteByTicketId(UUID ticketId);

    long count();

    long countByCategory(TriageCategory category);

    Double averageConfidence();
}
