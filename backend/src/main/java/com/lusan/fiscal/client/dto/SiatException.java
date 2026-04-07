package com.lusan.fiscal.client.dto;

public class SiatException extends RuntimeException {
    private final String errorCode;

    public SiatException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public SiatException(String message) {
        this(message, "SIAT_ERROR");
    }

    public String getErrorCode() { return errorCode; }
}
