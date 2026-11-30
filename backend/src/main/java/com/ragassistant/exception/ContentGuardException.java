package com.ragassistant.exception;

public class ContentGuardException extends RuntimeException {

    private final String code;

    public ContentGuardException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
