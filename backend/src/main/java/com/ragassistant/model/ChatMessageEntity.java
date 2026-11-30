package com.ragassistant.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chat_messages")
public class ChatMessageEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column
    private Boolean grounded;

    @Column(columnDefinition = "TEXT")
    private String sourcesJson;

    @Column
    private UUID documentId;

    @Column(nullable = false)
    private Instant createdAt;

    protected ChatMessageEntity() {
    }

    public ChatMessageEntity(
            UUID id,
            String role,
            String content,
            Boolean grounded,
            String sourcesJson,
            UUID documentId,
            Instant createdAt
    ) {
        this.id = id;
        this.role = role;
        this.content = content;
        this.grounded = grounded;
        this.sourcesJson = sourcesJson;
        this.documentId = documentId;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public Boolean getGrounded() {
        return grounded;
    }

    public String getSourcesJson() {
        return sourcesJson;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
