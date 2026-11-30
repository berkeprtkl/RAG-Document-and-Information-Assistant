package com.ragassistant.repository;

import com.ragassistant.model.ChatMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, UUID> {

    List<ChatMessageEntity> findAllByOrderByCreatedAtAsc();

    List<ChatMessageEntity> findTop6ByOrderByCreatedAtDesc();
}
