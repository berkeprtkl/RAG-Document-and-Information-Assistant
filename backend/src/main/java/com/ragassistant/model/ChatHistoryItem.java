package com.ragassistant.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChatHistoryItem(
        UUID id,
        String role,
        String content,
        Boolean grounded,
        List<SourceReference> sources,
        Instant createdAt
) {
}
