package com.aitickettriage.infrastructure.persistence;

import com.aitickettriage.application.CommentRepositoryPort;
import com.aitickettriage.domain.TicketComment;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class CommentRepositoryAdapter implements CommentRepositoryPort {

    private final CommentJpaRepository commentJpaRepository;

    public CommentRepositoryAdapter(CommentJpaRepository commentJpaRepository) {
        this.commentJpaRepository = commentJpaRepository;
    }

    @Override
    public TicketComment save(TicketComment comment) {
        return commentJpaRepository.save(comment);
    }

    @Override
    public void deleteByTicketId(UUID ticketId) {
        commentJpaRepository.deleteByTicket_Id(ticketId);
    }
}
