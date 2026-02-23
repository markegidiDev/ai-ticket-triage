package com.aitickettriage.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aitickettriage.application.AdminTicketFilter;
import com.aitickettriage.application.TicketRepositoryPort;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.Tag;
import com.aitickettriage.domain.Ticket;
import com.aitickettriage.domain.TicketStatus;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TicketRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", postgres::getUsername);
        registry.add("spring.flyway.password", postgres::getPassword);
    }

    @Autowired
    private TicketRepositoryPort ticketRepository;
    @Autowired
    private TagJpaRepository tagJpaRepository;
    @Autowired
    private TicketJpaRepository ticketJpaRepository;

    @AfterEach
    void cleanup() {
        ticketJpaRepository.deleteAll();
        tagJpaRepository.deleteAll();
    }

    @Test
    void shouldFilterAdminListAndSupportMinePagination() {
        Tag billing = tagJpaRepository.save(new Tag(UUID.randomUUID(), "billing"));

        Ticket ticket1 = new Ticket(UUID.randomUUID(), "Billing issue", "Pagamento doppio su fattura cliente.", Priority.P1, "user1");
        ticket1.setStatus(TicketStatus.NEW);
        ticket1.setAssignedTo("team-a");
        ticket1.addTag(billing);
        ticketRepository.save(ticket1);

        Ticket ticket2 = new Ticket(UUID.randomUUID(), "Bug checkout", "Errore in checkout con stacktrace.", Priority.P2, "user2");
        ticket2.setStatus(TicketStatus.TRIAGED);
        ticket2.setAssignedTo("team-b");
        ticketRepository.save(ticket2);

        AdminTicketFilter filter = new AdminTicketFilter(TicketStatus.NEW, null, null, null, "billing", "team-a");
        Page<Ticket> adminPage = ticketRepository.findAdmin(filter, PageRequest.of(0, 10));
        assertEquals(1, adminPage.getTotalElements());
        assertEquals(ticket1.getId(), adminPage.getContent().get(0).getId());

        Page<Ticket> minePage = ticketRepository.findMine("user1", PageRequest.of(0, 10));
        assertEquals(1, minePage.getTotalElements());
        assertTrue(minePage.getContent().stream().allMatch(t -> "user1".equals(t.getCreatedBy())));
    }
}
