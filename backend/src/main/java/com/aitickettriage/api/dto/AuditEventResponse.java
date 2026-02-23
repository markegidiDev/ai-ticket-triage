package com.aitickettriage.api.dto;

import com.aitickettriage.domain.AuditType;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        AuditType type,
        String actor,
        Instant occurredAt,
        JsonNode metadata
) {
}
