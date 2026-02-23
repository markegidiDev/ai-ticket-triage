package com.aitickettriage.application;

import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TicketRepositoryPort {

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(UUID id);

    Optional<Ticket> findByIdForUpdate(UUID id);

    Optional<Ticket> findByIdAndCreatedBy(UUID id, String createdBy);

    Page<Ticket> findMine(String createdBy, Pageable pageable);

    Page<Ticket> findAdmin(AdminTicketFilter filter, Pageable pageable);

    void delete(Ticket ticket);

    long count();

    long countByStatus(TicketStatus status);

    long countByPriority(com.aitickettriage.domain.Priority priority);
}
