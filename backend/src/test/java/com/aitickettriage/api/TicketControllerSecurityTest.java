package com.aitickettriage.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.aitickettriage.api.dto.AdminTicketListResponse;
import com.aitickettriage.api.dto.PageResponse;
import com.aitickettriage.application.StatsService;
import com.aitickettriage.application.TicketService;
import com.aitickettriage.application.TriageService;
import com.aitickettriage.infrastructure.security.ProblemAccessDeniedHandler;
import com.aitickettriage.infrastructure.security.ProblemAuthenticationEntryPoint;
import com.aitickettriage.infrastructure.security.SecurityConfig;
import com.aitickettriage.infrastructure.web.CorrelationIdFilter;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {UserTicketController.class, AdminTicketController.class, TriageController.class})
@Import({SecurityConfig.class, CorrelationIdFilter.class, ProblemAuthenticationEntryPoint.class, ProblemAccessDeniedHandler.class})
class TicketControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TicketService ticketService;
    @MockBean
    private TriageService triageService;
    @MockBean
    private StatsService statsService;
    @MockBean
    private ApiMapper apiMapper;

    @Test
    void userCannotAccessAdminTicketsEndpoint() throws Exception {
        mockMvc.perform(get("/admin/tickets").with(httpBasic("user1", "password")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminTicketsEndpoint() throws Exception {
        when(ticketService.listAdmin(any(), any())).thenReturn(new PageImpl<>(List.of()));
        when(apiMapper.toAdminTicketListResponse(any())).thenReturn(
                new AdminTicketListResponse(List.of(), 0, 20, 0, 0, true, true)
        );

        mockMvc.perform(get("/admin/tickets").with(httpBasic("admin", "password")))
                .andExpect(status().isOk());
    }

    @Test
    void userCanAccessMineEndpoint() throws Exception {
        when(ticketService.listMine(eq("user1"), any())).thenReturn(new PageImpl<>(List.of()));
        when(apiMapper.toPageResponse(any())).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true, true));

        mockMvc.perform(get("/tickets?mine=true").with(httpBasic("user1", "password")))
                .andExpect(status().isOk());
    }

    @Test
    void createTicketShouldValidateInput() throws Exception {
        String invalidRequest = """
                {
                  "title": "Bug",
                  "description": "short"
                }
                """;

        mockMvc.perform(
                        post("/tickets")
                                .with(httpBasic("user1", "password"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(invalidRequest)
                )
                .andExpect(status().isUnprocessableEntity());
    }
}
