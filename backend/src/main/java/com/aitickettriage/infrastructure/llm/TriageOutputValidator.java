package com.aitickettriage.infrastructure.llm;

import com.aitickettriage.application.exception.ExternalServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class TriageOutputValidator {

    private final ObjectMapper objectMapper;
    private final JsonNode schemaNode;
    private final JsonNode geminiSchemaNode;
    private final JsonSchema schema;

    public TriageOutputValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.schemaNode = loadSchemaNode();
        this.geminiSchemaNode = sanitizeSchemaForGemini(schemaNode, false);
        this.schema = loadSchema(schemaNode);
    }

    public List<String> validate(String rawJson) {
        try {
            JsonNode jsonNode = objectMapper.readTree(rawJson);
            Set<ValidationMessage> validationMessages = schema.validate(jsonNode);
            return validationMessages.stream().map(ValidationMessage::getMessage).toList();
        } catch (Exception e) {
            throw new ExternalServiceException("Cannot validate triage JSON", e);
        }
    }

    public JsonNode schemaAsJsonNode() {
        return schemaNode.deepCopy();
    }

    public JsonNode schemaForGemini() {
        return geminiSchemaNode.deepCopy();
    }

    private JsonNode loadSchemaNode() {
        try (InputStream inputStream = new ClassPathResource("schemas/triage-output.schema.json").getInputStream()) {
            return objectMapper.readTree(inputStream);
        } catch (Exception e) {
            throw new ExternalServiceException("Cannot read triage schema", e);
        }
    }

    private JsonNode sanitizeSchemaForGemini(JsonNode node, boolean insidePropertiesContainer) {
        if (node == null || node.isNull()) {
            return node;
        }
        if (node.isArray()) {
            ArrayNode array = objectMapper.createArrayNode();
            node.forEach(item -> array.add(sanitizeSchemaForGemini(item, false)));
            return array;
        }
        if (!node.isObject()) {
            return node.deepCopy();
        }

        ObjectNode source = (ObjectNode) node;
        ObjectNode target = objectMapper.createObjectNode();
        source.fields().forEachRemaining(entry -> {
            String key = entry.getKey();
            JsonNode value = entry.getValue();

            if ("$schema".equals(key)) {
                return;
            }
            if (insidePropertiesContainer) {
                target.set(key, sanitizeSchemaForGemini(value, false));
                return;
            }
            if ("properties".equals(key) && value.isObject()) {
                target.set("properties", sanitizeSchemaForGemini(value, true));
                return;
            }
            if ("type".equals(key) && value.isTextual()) {
                target.put("type", normalizeGeminiType(value.asText()));
                return;
            }
            target.set(key, sanitizeSchemaForGemini(value, false));
        });
        return target;
    }

    private JsonSchema loadSchema(JsonNode schemaNode) {
        try {
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
            return factory.getSchema(schemaNode);
        } catch (Exception e) {
            throw new ExternalServiceException("Cannot load triage schema", e);
        }
    }

    private String normalizeGeminiType(String type) {
        return switch (type.toLowerCase(Locale.ROOT)) {
            case "object" -> "OBJECT";
            case "array" -> "ARRAY";
            case "string" -> "STRING";
            case "number" -> "NUMBER";
            case "integer" -> "INTEGER";
            case "boolean" -> "BOOLEAN";
            default -> type.toUpperCase(Locale.ROOT);
        };
    }
}
