package com.aitickettriage.api.dto;

import com.aitickettriage.domain.AuthorRole;
import java.time.Instant;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        String author,
        AuthorRole authorRole,
        String body,
        Instant createdAt
) {
}
