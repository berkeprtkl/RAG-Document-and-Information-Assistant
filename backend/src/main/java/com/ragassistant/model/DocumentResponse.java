package com.ragassistant.model;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        String fileName,
        long fileSizeBytes,
        int pageCount,
        int chunkCount,
        Instant uploadedAt,
        String message
) {
    public static DocumentResponse from(UploadedDocument entity, String message) {
        return new DocumentResponse(
                entity.getId(),
                entity.getFileName(),
                entity.getFileSizeBytes(),
                entity.getPageCount(),
                entity.getChunkCount(),
                entity.getUploadedAt(),
                message
        );
    }

    public static DocumentResponse from(UploadedDocument entity) {
        return from(entity, null);
    }
}
