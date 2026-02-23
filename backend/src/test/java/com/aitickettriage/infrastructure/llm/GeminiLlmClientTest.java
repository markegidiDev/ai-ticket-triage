package com.aitickettriage.infrastructure.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.aitickettriage.application.TriagePrompt;
import com.aitickettriage.application.TriageSuggestion;
import com.aitickettriage.application.exception.ExternalServiceException;
import com.aitickettriage.domain.Priority;
import com.aitickettriage.domain.TriageCategory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

class GeminiLlmClientTest {

    private MockWebServer mockWebServer;
    private GeminiLlmClient geminiLlmClient;

    @BeforeEach
    void setUp() throws Exception {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        ObjectMapper objectMapper = new ObjectMapper();
        GeminiProperties properties = new GeminiProperties(
                mockWebServer.url("/").toString(),
                "gemini-test",
                "demo-key",
                2,
                0
        );
        TriageOutputValidator validator = new TriageOutputValidator(objectMapper);
        WebClient webClient = WebClient.builder().baseUrl(properties.baseUrl()).build();
        geminiLlmClient = new GeminiLlmClient(webClient, properties, validator, objectMapper);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (mockWebServer != null) {
            mockWebServer.shutdown();
        }
    }

    @Test
    void shouldMapValidGeminiResponse() throws Exception {
        String triageJson = "{\"summary\":\"Il ticket descrive un bug critico in checkout con impatto utente.\",\"category\":\"BUG\",\"suggested_priority\":\"P1\",\"suggested_assignee\":\"payments-team\",\"tags\":[\"checkout\",\"bug\"],\"confidence\":0.81}";
        String responseBody = "{\"modelVersion\":\"gemini-test\",\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + quote(triageJson) + "}]}}]}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).addHeader("Content-Type", "application/json").setBody(responseBody));

        TriageSuggestion suggestion = geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()));

        assertEquals(TriageCategory.BUG, suggestion.category());
        assertEquals(Priority.P1, suggestion.suggestedPriority());
        assertEquals("payments-team", suggestion.suggestedAssignee());

        RecordedRequest request = mockWebServer.takeRequest(1, TimeUnit.SECONDS);
        assertTrue(request != null && request.getPath() != null && request.getPath().contains("key=demo-key"));
    }

    @Test
    void shouldSendGeminiCompatibleResponseSchema() throws Exception {
        String triageJson = "{\"summary\":\"Il ticket descrive un bug critico in checkout con impatto utente.\",\"category\":\"BUG\",\"suggested_priority\":\"P1\",\"suggested_assignee\":\"payments-team\",\"tags\":[\"checkout\",\"bug\"],\"confidence\":0.81}";
        String responseBody = "{\"modelVersion\":\"gemini-test\",\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + quote(triageJson) + "}]}}]}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).addHeader("Content-Type", "application/json").setBody(responseBody));

        geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()));

        RecordedRequest request = mockWebServer.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        ObjectMapper mapper = new ObjectMapper();
        JsonNode payload = mapper.readTree(request.getBody().readUtf8());
        JsonNode responseSchema = payload.at("/generationConfig/responseSchema");
        assertFalse(responseSchema.has("$schema"));
        assertEquals("OBJECT", responseSchema.path("type").asText());
        assertEquals("STRING", responseSchema.at("/properties/summary/type").asText());
    }

    @Test
    void shouldReturnValidationErrorsWhenSchemaIsInvalid() {
        String invalidJson = "{\"summary\":\"troppo corta\",\"category\":\"BUG\",\"suggested_priority\":\"P1\",\"suggested_assignee\":\"a\",\"tags\":[],\"confidence\":1.2}";
        String responseBody = "{\"modelVersion\":\"gemini-test\",\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + quote(invalidJson) + "}]}}]}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).addHeader("Content-Type", "application/json").setBody(responseBody));

        TriageSuggestion suggestion = geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()));

        assertFalse(suggestion.validationErrors().isEmpty());
    }

    @Test
    void shouldExtractJsonFromPromptOnlyResponseWithExtraText() {
        String badRequestBody = "{\"error\":{\"code\":400,\"status\":\"INVALID_ARGUMENT\",\"message\":\"Unknown name \\\"$schema\\\" at 'generation_config.response_schema'\"}}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(400).addHeader("Content-Type", "application/json").setBody(badRequestBody));

        String wrappedJson = "Ecco il JSON richiesto:\\n"
                + "{\"summary\":\"Il ticket descrive un bug critico in checkout con impatto utente.\",\"category\":\"BUG\",\"suggested_priority\":\"P1\",\"suggested_assignee\":\"payments-team\",\"tags\":[\"checkout\",\"bug\"],\"confidence\":0.81}\\n"
                + "Fine.";
        String successBody = "{\"modelVersion\":\"gemini-test\",\"candidates\":[{\"content\":{\"parts\":[{\"text\":" + quote(wrappedJson) + "}]}}]}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).addHeader("Content-Type", "application/json").setBody(successBody));

        TriageSuggestion suggestion = geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()));

        assertEquals(TriageCategory.BUG, suggestion.category());
        assertEquals(Priority.P1, suggestion.suggestedPriority());
        assertEquals("payments-team", suggestion.suggestedAssignee());
        assertTrue(suggestion.validationErrors().isEmpty());
    }

    @Test
    void shouldNotRetryPromptOnlyWhenRateLimited() throws Exception {
        String rateLimitBody = "{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\",\"message\":\"Too Many Requests\"}}";
        mockWebServer.enqueue(new MockResponse().setResponseCode(429).addHeader("Content-Type", "application/json").setBody(rateLimitBody));
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).addHeader("Content-Type", "application/json").setBody("{}"));

        ExternalServiceException ex = assertThrows(
                ExternalServiceException.class,
                () -> geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()))
        );

        assertTrue(ex.getMessage().contains("429"));
        RecordedRequest first = mockWebServer.takeRequest(1, TimeUnit.SECONDS);
        RecordedRequest second = mockWebServer.takeRequest(200, TimeUnit.MILLISECONDS);
        assertNotNull(first);
        assertTrue(second == null);
    }

    @Test
    void shouldThrowOnTimeout() {
        mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBodyDelay(3, TimeUnit.SECONDS).setBody("{}"));

        assertThrows(
                ExternalServiceException.class,
                () -> geminiLlmClient.triageTicket(new TriagePrompt("Bug", "Descrizione ticket molto lunga per triage", java.util.List.of()))
        );
    }

    private String quote(String value) {
        return "\"" + value.replace("\"", "\\\"") + "\"";
    }
}
