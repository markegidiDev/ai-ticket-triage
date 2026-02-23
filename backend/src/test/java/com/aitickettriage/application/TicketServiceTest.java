package com.aitickettriage.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aitickettriage.application.exception.BusinessRuleException;
import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepositoryPort ticketRepository;
    @Mock
    private CommentRepositoryPort commentRepository;
    @Mock
    private AssignmentRepositoryPort assignmentRepository;
    @Mock
    private TriageResultRepositoryPort triageResultRepository;
    @Mock
    private AuditEventRepositoryPort auditEventRepository;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(
                ticketRepository,
                commentRepository,
                assignmentRepository,
                triageResultRepository,
                auditEventRepository,
                eventPublisher,
                new ObjectMapper()
        );
    }

    @Test
    void createTicketShouldPersistAndAudit() {
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditEventRepository.save(any(AuditEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Ticket ticket = ticketService.createTicket("user1", "Pagamento duplicato", "Descrizione problema abbastanza lunga", Priority.P1);

        assertNotNull(ticket.getId());
        assertEquals("user1", ticket.getCreatedBy());
        assertEquals(TicketStatus.NEW, ticket.getStatus());
        assertEquals(Priority.P1, ticket.getPriority());

        ArgumentCaptor<AuditEvent> auditCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditEventRepository).save(auditCaptor.capture());
        assertEquals(ticket.getId(), auditCaptor.getValue().getTicketId());
    }

    @Test
    void patchShouldRejectInvalidStatusTransition() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(ticketId, "Title", "Descrizione valida abbastanza lunga", Priority.P2, "user1");
        ticket.setStatus(TicketStatus.NEW);

        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket));

        assertThrows(
                BusinessRuleException.class,
                () -> ticketService.patchTicket(ticketId, new PatchTicketCommand(TicketStatus.RESOLVED, null, null, null), "admin")
        );

        verify(ticketRepository, never()).save(any(Ticket.class));
    }
}
