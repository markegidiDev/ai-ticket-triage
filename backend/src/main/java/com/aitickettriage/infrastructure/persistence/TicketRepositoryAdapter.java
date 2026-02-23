package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.AdminTicketFilter;
import com.aitickettriage.application.TicketRepositoryPort;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketStatus;
import jakarta.persistence.criteria.JoinType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

@Repository
public class TicketRepositoryAdapter implements TicketRepositoryPort {

    private final TicketJpaRepository ticketJpaRepository;

    public TicketRepositoryAdapter(TicketJpaRepository ticketJpaRepository) {
        this.ticketJpaRepository = ticketJpaRepository;
    }

    @Override
    public Ticket save(Ticket ticket) {
        return ticketJpaRepository.save(ticket);
    }

    @Override
    public Optional<Ticket> findById(UUID id) {
        return ticketJpaRepository.findById(id);
    }

    @Override
    public Optional<Ticket> findByIdForUpdate(UUID id) {
        return ticketJpaRepository.findByIdForUpdate(id);
    }

    @Override
    public Optional<Ticket> findByIdAndCreatedBy(UUID id, String createdBy) {
        return ticketJpaRepository.findByIdAndCreatedBy(id, createdBy);
    }

    @Override
    public Page<Ticket> findMine(String createdBy, Pageable pageable) {
        return ticketJpaRepository.findByCreatedBy(createdBy, pageable);
    }

    @Override
    public Page<Ticket> findAdmin(AdminTicketFilter filter, Pageable pageable) {
        Specification<Ticket> specification = Specification.where(null);
        if (filter == null) {
            return ticketJpaRepository.findAll(specification, pageable);
        }

        if (filter.status() != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("status"), filter.status()));
        }
        if (filter.priority() != null) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("priority"), filter.priority()));
        }
        if (filter.createdFrom() != null) {
            specification = specification.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), filter.createdFrom()));
        }
        if (filter.createdTo() != null) {
            specification = specification.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), filter.createdTo()));
        }
        if (filter.assignee() != null && !filter.assignee().isBlank()) {
            specification = specification.and((root, query, cb) -> cb.equal(root.get("assignedTo"), filter.assignee()));
        }
        if (filter.tag() != null && !filter.tag().isBlank()) {
            specification = specification.and((root, query, cb) -> {
                query.distinct(true);
                return cb.equal(
                        cb.lower(root.join("tags", JoinType.LEFT).get("name")),
                        filter.tag().trim().toLowerCase()
                );
            });
        }

        return ticketJpaRepository.findAll(specification, pageable);
    }

    @Override
    public void delete(Ticket ticket) {
        ticketJpaRepository.delete(ticket);
    }

    @Override
    public long count() {
        return ticketJpaRepository.count();
    }

    @Override
    public long countByStatus(TicketStatus status) {
        return ticketJpaRepository.countByStatus(status);
    }

    @Override
    public long countByPriority(Priority priority) {
        return ticketJpaRepository.countByPriority(priority);
    }
}
