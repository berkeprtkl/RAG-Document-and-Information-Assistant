package com.ragassistant.controller;

import com.ragassistant.config.RagProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final String chatModel;
    private final String embeddingModel;
    private final String ollamaBaseUrl;
    private final RagProperties ragProperties;

    public HealthController(
            @Value("${spring.ai.ollama.chat.options.model}") String chatModel,
            @Value("${spring.ai.ollama.embedding.options.model}") String embeddingModel,
            @Value("${spring.ai.ollama.base-url}") String ollamaBaseUrl,
            RagProperties ragProperties
    ) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.ollamaBaseUrl = ollamaBaseUrl;
        this.ragProperties = ragProperties;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "timestamp", Instant.now().toString(),
                "ai", Map.of(
                        "provider", "ollama",
                        "baseUrl", ollamaBaseUrl,
                        "chatModel", chatModel,
                        "embeddingModel", embeddingModel
                ),
                "rag", Map.of(
                        "similarityThreshold", ragProperties.similarityThreshold(),
                        "topK", ragProperties.topK(),
                        "maxFileSizeMb", ragProperties.maxFileSizeMb()
                )
        ));
    }
}
