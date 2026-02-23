package com.aitickettriage.application;

import com.aitickettriage.domain.TicketComment;
import java.util.UUID;

public interface CommentRepositoryPort {

    TicketComment save(TicketComment comment);

    void deleteByTicketId(UUID ticketId);
}
