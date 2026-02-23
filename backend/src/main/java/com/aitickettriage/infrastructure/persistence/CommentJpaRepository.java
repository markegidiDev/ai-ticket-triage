package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.domain.TicketComment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentJpaRepository extends JpaRepository<TicketComment, UUID> {

    void deleteByTicket_Id(UUID ticketId);
}
