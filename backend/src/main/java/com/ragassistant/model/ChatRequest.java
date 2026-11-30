package com.ragassistant.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ChatRequest(
        @NotBlank(message = "Soru alanı boş bırakılamaz.")
        @Size(max = 2000, message = "Soru en fazla 2000 karakter olabilir.")
        String question,
        UUID documentId,
        @Pattern(regexp = "^(?i)(tr|en)$", message = "Desteklenen diller: 'tr' veya 'en'.")
        String language
) {
    public String resolvedLanguage() {
        return (language != null && language.equalsIgnoreCase("en")) ? "en" : "tr";
    }
}
