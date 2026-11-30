package com.ragassistant.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "uploaded_documents")
public class UploadedDocument {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private long fileSizeBytes;

    @Column(nullable = false)
    private int pageCount;

    @Column(nullable = false)
    private int chunkCount;

    @Column(nullable = false)
    private Instant uploadedAt;

    protected UploadedDocument() {
    }

    public UploadedDocument(UUID id, String fileName, long fileSizeBytes, int pageCount, int chunkCount, Instant uploadedAt) {
        this.id = id;
        this.fileName = fileName;
        this.fileSizeBytes = fileSizeBytes;
        this.pageCount = pageCount;
        this.chunkCount = chunkCount;
        this.uploadedAt = uploadedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public int getPageCount() {
        return pageCount;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
