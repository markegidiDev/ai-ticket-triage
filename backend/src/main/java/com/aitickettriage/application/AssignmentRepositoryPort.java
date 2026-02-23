package com.aitickettriage.application;

import com.aitickettriage.domain.Assignment;
import java.util.UUID;

public interface AssignmentRepositoryPort {

    Assignment save(Assignment assignment);

    void deleteByTicketId(UUID ticketId);
}
