package com.ragassistant.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ragassistant.model.ChatHistoryItem;
import com.ragassistant.model.ChatMessageEntity;
import com.ragassistant.model.ChatResponse;
import com.ragassistant.model.SourceReference;
import com.ragassistant.repository.ChatMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ChatHistoryService {

    private static final Logger log = LoggerFactory.getLogger(ChatHistoryService.class);

    private final ChatMessageRepository repository;
    private final ObjectMapper objectMapper;

    public ChatHistoryService(ChatMessageRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveExchange(String question, ChatResponse response, UUID documentId) {
        Instant now = Instant.now();

        ChatMessageEntity userMsg = new ChatMessageEntity(
                UUID.randomUUID(),
                "user",
                question.trim(),
                null,
                null,
                documentId,
                now
        );

        String sourcesJson = serializeSources(response.sources());
        ChatMessageEntity assistantMsg = new ChatMessageEntity(
                UUID.randomUUID(),
                "assistant",
                response.answer(),
                response.grounded(),
                sourcesJson,
                documentId,
                now.plusMillis(1)
        );

        repository.save(userMsg);
        repository.save(assistantMsg);
    }

    public List<ChatHistoryItem> getAllHistory() {
        return repository.findAllByOrderByCreatedAtAsc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    public List<ChatHistoryItem> getRecentMessages() {
        List<ChatMessageEntity> latestDesc = new ArrayList<>(repository.findTop6ByOrderByCreatedAtDesc());
        Collections.reverse(latestDesc);
        return latestDesc.stream().map(this::toDto).toList();
    }

    @Transactional
    public void clearHistory() {
        repository.deleteAll();
    }

    private ChatHistoryItem toDto(ChatMessageEntity entity) {
        return new ChatHistoryItem(
                entity.getId(),
                entity.getRole(),
                entity.getContent(),
                entity.getGrounded(),
                deserializeSources(entity.getSourcesJson()),
                entity.getCreatedAt()
        );
    }

    private String serializeSources(List<SourceReference> sources) {
        if (sources == null || sources.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(sources);
        } catch (Exception e) {
            log.warn("Kaynak listesi JSON'a dönüştürülemedi: {}", e.getMessage());
            return null;
        }
    }

    private List<SourceReference> deserializeSources(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Kaynak listesi JSON'dan okunamadı: {}", e.getMessage());
            return List.of();
        }
    }
}
