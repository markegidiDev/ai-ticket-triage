package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.AssignmentRepositoryPort;
import com.aitickettriage.domain.Assignment;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class AssignmentRepositoryAdapter implements AssignmentRepositoryPort {

    private final AssignmentJpaRepository assignmentJpaRepository;

    public AssignmentRepositoryAdapter(AssignmentJpaRepository assignmentJpaRepository) {
        this.assignmentJpaRepository = assignmentJpaRepository;
    }

    @Override
    public Assignment save(Assignment assignment) {
        return assignmentJpaRepository.save(assignment);
    }

    @Override
    public void deleteByTicketId(UUID ticketId) {
        assignmentJpaRepository.deleteByTicketId(ticketId);
    }
}
