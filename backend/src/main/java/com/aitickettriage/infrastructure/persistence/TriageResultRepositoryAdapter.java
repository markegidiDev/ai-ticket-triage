package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.TriageResultRepositoryPort;
import com.aitickettriage.domain.TriageCategory;
import com.aitickettriage.domain.TriageResult;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class TriageResultRepositoryAdapter implements TriageResultRepositoryPort {

    private final TriageResultJpaRepository triageResultJpaRepository;

    public TriageResultRepositoryAdapter(TriageResultJpaRepository triageResultJpaRepository) {
        this.triageResultJpaRepository = triageResultJpaRepository;
    }

    @Override
    public Optional<TriageResult> findByTicketId(UUID ticketId) {
        return triageResultJpaRepository.findByTicket_Id(ticketId);
    }

    @Override
    public TriageResult save(TriageResult triageResult) {
        return triageResultJpaRepository.save(triageResult);
    }

    @Override
    public void deleteByTicketId(UUID ticketId) {
        triageResultJpaRepository.deleteByTicket_Id(ticketId);
    }

    @Override
    public long count() {
        return triageResultJpaRepository.count();
    }

    @Override
    public long countByCategory(TriageCategory category) {
        return triageResultJpaRepository.countByCategory(category);
    }

    @Override
    public Double averageConfidence() {
        return triageResultJpaRepository.averageConfidence();
    }
}
