package com.aitickettriage.infrastructure.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.gemini")
public record GeminiProperties(
        String baseUrl,
        String model,
        String apiKey,
        int timeoutSeconds,
        int retryAttempts
) {
}
