package com.aitickettriage.application;

import java.util.List;

public record TriagePrompt(
        String title,
        String description,
        List<String> recentComments
) {
}
