package com.ragassistant.model;

public record SourceReference(
        String documentId,
        String fileName,
        int pageNumber,
        String snippet,
        Double score
) {
}
