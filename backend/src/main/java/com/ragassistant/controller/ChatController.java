package com.ragassistant.controller;

import com.ragassistant.model.ChatHistoryItem;
import com.ragassistant.model.ChatRequest;
import com.ragassistant.model.ChatResponse;
import com.ragassistant.service.ChatHistoryService;
import com.ragassistant.service.RagChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final RagChatService ragChatService;
    private final ChatHistoryService chatHistoryService;

    public ChatController(RagChatService ragChatService, ChatHistoryService chatHistoryService) {
        this.ragChatService = ragChatService;
        this.chatHistoryService = chatHistoryService;
    }

    @PostMapping("/ask")
    public ResponseEntity<ChatResponse> ask(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(ragChatService.ask(request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatHistoryItem>> history() {
        return ResponseEntity.ok(chatHistoryService.getAllHistory());
    }

    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        chatHistoryService.clearHistory();
        return ResponseEntity.noContent().build();
    }
}
