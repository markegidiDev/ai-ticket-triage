package com.aitickettriage.api;

import com.aitickettriage.api.dto.TriageResponse;
import com.aitickettriage.application.TriageService;
import com.aitickettriage.domain.TriageResult;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tickets")
public class TriageController {

    private final TriageService triageService;
    private final ApiMapper apiMapper;

    public TriageController(TriageService triageService, ApiMapper apiMapper) {
        this.triageService = triageService;
        this.apiMapper = apiMapper;
    }

    @PostMapping("/{id}/triage")
    public TriageResponse triage(@PathVariable UUID id, Authentication authentication) {
        TriageResult triageResult = triageService.triage(id, authentication.getName());
        return apiMapper.toTriageResponse(triageResult);
    }
}
