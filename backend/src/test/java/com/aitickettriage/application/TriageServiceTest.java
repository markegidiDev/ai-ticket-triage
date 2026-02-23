package com.aitickettriage.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aitickettriage.domain.AuditEvent;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Tag;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TriageCategory;
import com.aitickettriage.domain.TriageResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TriageServiceTest {

    @Mock
    private TicketRepositoryPort ticketRepository;
    @Mock
    private TriageResultRepositoryPort triageResultRepository;
    @Mock
    private TagRepositoryPort tagRepository;
    @Mock
    private AssignmentRepositoryPort assignmentRepository;
    @Mock
    private AuditEventRepositoryPort auditEventRepository;
    @Mock
    private LlmClient llmClient;

    private TriageService triageService;

    @BeforeEach
    void setUp() {
        triageService = new TriageService(
                ticketRepository,
                triageResultRepository,
                tagRepository,
                assignmentRepository,
                auditEventRepository,
                llmClient,
                new ObjectMapper()
        );
    }

    @Test
    void triageShouldBeIdempotentWhenAlreadyPresent() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(ticketId, "Title", "Descrizione problema abbastanza lunga", Priority.P2, "user1");
        TriageResult existing = new TriageResult();
        existing.setId(UUID.randomUUID());
        existing.setSummary("already triaged result summary with enough chars");

        when(ticketRepository.findByIdForUpdate(ticketId)).thenReturn(Optional.of(ticket));
        when(triageResultRepository.findByTicketId(ticketId)).thenReturn(Optional.of(existing));

        TriageResult result = triageService.triage(ticketId, "admin");

        assertSame(existing, result);
        verify(llmClient, never()).triageTicket(any());
    }

    @Test
    void triageShouldFallbackOnLlmFailure() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(ticketId, "Crash in checkout", "The checkout screen crashes after selecting payment option.", Priority.P2, "user1");

        when(ticketRepository.findByIdForUpdate(ticketId)).thenReturn(Optional.of(ticket));
        when(triageResultRepository.findByTicketId(ticketId)).thenReturn(Optional.empty());
        when(llmClient.triageTicket(any())).thenThrow(new RuntimeException("timeout"));
        when(tagRepository.findByNameIn(any())).thenReturn(List.of());
        when(tagRepository.save(any(Tag.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(triageResultRepository.save(any(TriageResult.class))).thenAnswer(invocation -> {
            TriageResult triageResult = invocation.getArgument(0);
            triageResult.setId(UUID.randomUUID());
            triageResult.setCreatedAt(Instant.now());
            return triageResult;
        });
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditEventRepository.save(any(AuditEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TriageResult result = triageService.triage(ticketId, "admin");

        assertEquals(TriageCategory.OTHER, result.getCategory());
        assertEquals(Priority.P2, result.getSuggestedPriority());
        assertEquals("support-tier-1", result.getSuggestedAssignee());
        verify(auditEventRepository, atLeastOnce()).save(any(AuditEvent.class));
    }
}
