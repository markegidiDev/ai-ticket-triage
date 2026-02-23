package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.domain.Assignment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentJpaRepository extends JpaRepository<Assignment, UUID> {

    void deleteByTicketId(UUID ticketId);
}
