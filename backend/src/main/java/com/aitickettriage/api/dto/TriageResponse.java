package com.aitickettriage.api.dto;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TriageCategory;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TriageResponse(
        UUID id,
        String model,
        String summary,
        TriageCategory category,
        Priority suggestedPriority,
        String suggestedAssignee,
        List<String> tags,
        double confidence,
        Instant createdAt
) {
}
