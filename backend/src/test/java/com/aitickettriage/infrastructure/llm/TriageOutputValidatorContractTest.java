package com.aitickettriage.infrastructure.llm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class TriageOutputValidatorContractTest {

    private final TriageOutputValidator validator = new TriageOutputValidator(new ObjectMapper());

    @Test
    void shouldAcceptValidJsonAgainstSchema() {
        String validJson = """
                {
                  "summary": "Il ticket riguarda un errore di fatturazione con addebito duplicato e necessita verifica rapida.",
                  "category": "BILLING",
                  "suggested_priority": "P1",
                  "suggested_assignee": "billing-team",
                  "tags": ["billing", "payment"],
                  "confidence": 0.73
                }
                """;

        assertTrue(validator.validate(validJson).isEmpty());
    }

    @Test
    void shouldRejectInvalidJsonAgainstSchema() {
        String invalidJson = """
                {
                  "summary": "short",
                  "category": "WRONG",
                  "suggested_priority": "P9",
                  "suggested_assignee": "x",
                  "tags": [],
                  "confidence": 1.7
                }
                """;

        assertFalse(validator.validate(invalidJson).isEmpty());
    }

    @Test
    void shouldProvideGeminiCompatibleSchema() {
        JsonNode geminiSchema = validator.schemaForGemini();

        assertFalse(geminiSchema.has("$schema"));
        assertEquals("OBJECT", geminiSchema.path("type").asText());
        assertEquals("STRING", geminiSchema.at("/properties/summary/type").asText());
    }
}
