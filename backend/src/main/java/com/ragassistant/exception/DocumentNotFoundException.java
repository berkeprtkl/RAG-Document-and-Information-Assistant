package com.ragassistant.exception;

import java.util.UUID;

public class DocumentNotFoundException extends RuntimeException {

    public DocumentNotFoundException(UUID id) {
        super("Belirtilen doküman bulunamadı: " + id);
    }
}
