package com.aitickettriage.infrastructure.llm;

import com.aitickettriage.application.LlmClient;
import com.aitickettriage.application.TriagePrompt;
import com.aitickettriage.application.TriageSuggestion;
import com.aitickettriage.application.exception.ExternalServiceException;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TriageCategory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

@Component
public class GeminiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiLlmClient.class);

    private final WebClient geminiWebClient;
    private final GeminiProperties properties;
    private final TriageOutputValidator triageOutputValidator;
    private final ObjectMapper objectMapper;

    public GeminiLlmClient(
            WebClient geminiWebClient,
            GeminiProperties properties,
            TriageOutputValidator triageOutputValidator,
            ObjectMapper objectMapper
    ) {
        this.geminiWebClient = geminiWebClient;
        this.properties = properties;
        this.triageOutputValidator = triageOutputValidator;
        this.objectMapper = objectMapper;
    }

    @Override
    public TriageSuggestion triageTicket(TriagePrompt prompt) {
        ExternalServiceException primaryFailure = null;
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new ExternalServiceException("GEMINI_API_KEY is not configured");
        }

        try {
            return requestWithSchema(prompt, true);
        } catch (ExternalServiceException ex) {
            primaryFailure = ex;
        }

        if (shouldFallbackToPromptOnly(primaryFailure)) {
            try {
                log.warn(
                        "Gemini structured output failed for model {}. Retrying with prompt-only JSON mode. reason={}",
                        properties.model(),
                        primaryFailure.getMessage()
                );
                String responseBody = geminiWebClient
                        .post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/v1beta/models/{model}:generateContent")
                                .queryParam("key", properties.apiKey())
                                .build(properties.model()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.APPLICATION_JSON)
                        .bodyValue(buildRequest(prompt, false))
                        .retrieve()
                        .bodyToMono(String.class)
                        .timeout(Duration.ofSeconds(properties.timeoutSeconds()))
                        .retryWhen(Retry.max(properties.retryAttempts()).filter(this::isRetryable))
                        .block();

                return parseResponse(responseBody);
            } catch (RuntimeException ex) {
                String details = ex.getMessage() == null ? ex.getClass().getName() : ex.getClass().getSimpleName() + ": " + ex.getMessage();
                throw new ExternalServiceException("Gemini request failed (prompt-only mode): " + details, ex);
            }
        }
        throw primaryFailure;
    }

    private TriageSuggestion requestWithSchema(TriagePrompt prompt, boolean includeSchema) {
        try {
            String responseBody = geminiWebClient
                    .post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1beta/models/{model}:generateContent")
                            .queryParam("key", properties.apiKey())
                            .build(properties.model()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .bodyValue(buildRequest(prompt, includeSchema))
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(properties.timeoutSeconds()))
                    .retryWhen(Retry.max(properties.retryAttempts()).filter(this::isRetryable))
                    .block();

            if (responseBody == null || responseBody.isBlank()) {
                throw new ExternalServiceException("Gemini returned empty response");
            }
            return parseResponse(responseBody);
        } catch (WebClientResponseException ex) {
            String body = ex.getResponseBodyAsString();
            String details = body == null || body.isBlank() ? "" : " body=" + body;
            throw new ExternalServiceException("Gemini request failed: HTTP " + ex.getStatusCode() + details, ex);
        } catch (RuntimeException ex) {
            if (ex instanceof ExternalServiceException) {
                throw ex;
            }
            String details = ex.getMessage() == null ? ex.getClass().getName() : ex.getClass().getSimpleName() + ": " + ex.getMessage();
            throw new ExternalServiceException("Gemini request failed: " + details, ex);
        }
    }

    private Map<String, Object> buildRequest(TriagePrompt prompt, boolean includeSchema) {
        String comments = prompt.recentComments() == null || prompt.recentComments().isEmpty()
                ? "Nessun commento recente"
                : String.join("\n- ", prompt.recentComments());

        String schemaHint = includeSchema ? "" : """

                Rispondi con un JSON con ESATTAMENTE questi campi:
                {
                  "summary": "<stringa 20-500 caratteri che riassume il ticket>",
                  "category": "<uno tra: BILLING, BUG, FEATURE_REQUEST, ACCOUNT, OTHER>",
                  "suggested_priority": "<uno tra: P0, P1, P2, P3>",
                  "suggested_assignee": "<stringa 2-80 caratteri, es. support-tier-1, billing-team, dev-backend>",
                  "tags": ["<1-5 tag, ogni tag 2-30 caratteri>"],
                  "confidence": <numero decimale tra 0.0 e 1.0>
                }
                NON aggiungere altri campi. NON usare markdown. Rispondi SOLO con il JSON.
                """;

        String userPrompt = """
                Sei un assistente di triage ticket.
                Produci SOLO JSON valido.
                Non includere dati sensibili e non inventare PII.
                %s
                Ticket title: %s
                Ticket description: %s
                Ultimi commenti:
                - %s
                """.formatted(schemaHint, prompt.title(), prompt.description(), comments);

        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", 0.1);
        generationConfig.put("responseMimeType", "application/json");
        if (includeSchema) {
            generationConfig.put("responseSchema", triageOutputValidator.schemaForGemini());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userPrompt))
        )));
        payload.put("generationConfig", generationConfig);
        return payload;
    }

    private TriageSuggestion parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            String model = root.path("modelVersion").asText(properties.model());
            String rawJson = extractCandidatePayload(root);
            if (rawJson == null || rawJson.isBlank()) {
                throw new ExternalServiceException("Gemini response does not contain a JSON candidate");
            }
            rawJson = sanitizeJsonPayload(rawJson);

            List<String> validationErrors = triageOutputValidator.validate(rawJson);
            if (!validationErrors.isEmpty()) {
                return new TriageSuggestion(
                        model,
                        "",
                        TriageCategory.OTHER,
                        Priority.P2,
                        "support-tier-1",
                        List.of("needs-review"),
                        0.0,
                        rawJson,
                        validationErrors
                );
            }

            JsonNode output = objectMapper.readTree(rawJson);
            List<String> tags = new ArrayList<>();
            if (output.has("tags") && output.get("tags").isArray()) {
                output.get("tags").forEach(tag -> tags.add(tag.asText()));
            }

            return new TriageSuggestion(
                    model,
                    output.path("summary").asText(),
                    TriageCategory.valueOf(output.path("category").asText()),
                    Priority.valueOf(output.path("suggested_priority").asText()),
                    output.path("suggested_assignee").asText(),
                    tags,
                    output.path("confidence").asDouble(),
                    rawJson,
                    List.of()
            );
        } catch (IllegalArgumentException ex) {
            throw new ExternalServiceException("Gemini output has invalid enum values", ex);
        } catch (Exception ex) {
            if (ex instanceof ExternalServiceException) {
                throw (ExternalServiceException) ex;
            }
            throw new ExternalServiceException("Failed to parse Gemini response", ex);
        }
    }

    private String extractCandidatePayload(JsonNode root) {
        JsonNode parts = root.at("/candidates/0/content/parts");
        if (parts != null && parts.isArray()) {
            for (JsonNode part : parts) {
                if (part.has("text")) {
                    return part.get("text").asText();
                }
            }
        }
        return root.at("/candidates/0/content/parts/0/text").asText(null);
    }

    private String sanitizeJsonPayload(String payload) {
        String trimmed = payload.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```json\\s*", "");
            trimmed = trimmed.replaceFirst("^```\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        trimmed = trimmed.trim();
        String extractedJson = extractFirstJsonObject(trimmed);
        return extractedJson == null ? trimmed : extractedJson;
    }

    private String extractFirstJsonObject(String text) {
        int start = text.indexOf('{');
        if (start < 0) {
            return null;
        }

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                    continue;
                }
                if (ch == '\\') {
                    escaped = true;
                    continue;
                }
                if (ch == '"') {
                    inString = false;
                }
                continue;
            }
            if (ch == '"') {
                inString = true;
                continue;
            }
            if (ch == '{') {
                depth++;
                continue;
            }
            if (ch == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1).trim();
                }
            }
        }
        return null;
    }

    private boolean shouldFallbackToPromptOnly(ExternalServiceException ex) {
        if (ex == null || ex.getMessage() == null) {
            return false;
        }
        String msg = ex.getMessage().toLowerCase();
        if (msg.contains("gemini_api_key is not configured")
                || msg.contains("401")
                || msg.contains("403")
                || msg.contains("429")
                || msg.contains("permission_denied")
                || msg.contains("unauthenticated")
                || msg.contains("resource_exhausted")
                || msg.contains("too many requests")
                || msg.contains("quota")
                || msg.contains("forbidden")) {
            return false;
        }
        return true;
    }

    private boolean isRetryable(Throwable throwable) {
        if (throwable instanceof TimeoutException) {
            return true;
        }
        if (throwable instanceof WebClientRequestException) {
            return true;
        }
        if (throwable instanceof WebClientResponseException responseException) {
            return responseException.getStatusCode().is5xxServerError();
        }
        return false;
    }

}
