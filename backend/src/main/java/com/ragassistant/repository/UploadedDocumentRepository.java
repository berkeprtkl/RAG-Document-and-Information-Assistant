package com.ragassistant.repository;

import com.ragassistant.model.UploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UploadedDocumentRepository extends JpaRepository<UploadedDocument, UUID> {

    List<UploadedDocument> findAllByOrderByUploadedAtDesc();
}
