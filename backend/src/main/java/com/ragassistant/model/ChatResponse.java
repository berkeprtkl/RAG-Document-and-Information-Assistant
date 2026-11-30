package com.ragassistant.model;

import java.time.Instant;
import java.util.List;

public record ChatResponse(
        String answer,
        boolean grounded,
        List<SourceReference> sources,
        Instant timestamp
) {
    public static ChatResponse grounded(String answer, List<SourceReference> sources) {
        return new ChatResponse(answer, true, sources, Instant.now());
    }

    public static ChatResponse ungrounded(String answer) {
        return new ChatResponse(answer, false, List.of(), Instant.now());
    }
}
