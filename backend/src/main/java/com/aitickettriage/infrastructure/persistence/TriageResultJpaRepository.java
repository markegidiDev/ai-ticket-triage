package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.domain.TriageCategory;
import com.aitickettriage.domain.TriageResult;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TriageResultJpaRepository extends JpaRepository<TriageResult, UUID> {

    Optional<TriageResult> findByTicket_Id(UUID ticketId);

    void deleteByTicket_Id(UUID ticketId);

    long countByCategory(TriageCategory category);

    @Query("SELECT AVG(t.confidence) FROM TriageResult t")
    Double averageConfidence();
}
