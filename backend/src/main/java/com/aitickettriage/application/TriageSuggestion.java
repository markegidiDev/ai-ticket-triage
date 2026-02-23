package com.aitickettriage.application;

import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TriageCategory;
import java.util.List;

public record TriageSuggestion(
        String model,
        String summary,
        TriageCategory category,
        Priority suggestedPriority,
        String suggestedAssignee,
        List<String> tags,
        double confidence,
        String rawResponseJson,
        List<String> validationErrors
) {
}
