package com.smartocr.ocr;

import org.springframework.http.HttpStatusCode;

public class OcrProviderException extends RuntimeException {
    private final HttpStatusCode upstreamStatus;

    public OcrProviderException(String message) {
        this(message, null, null);
    }

    public OcrProviderException(String message, Throwable cause) {
        this(message, cause, null);
    }

    public OcrProviderException(String message, Throwable cause, HttpStatusCode upstreamStatus) {
        super(message, cause);
        this.upstreamStatus = upstreamStatus;
    }

    public HttpStatusCode getUpstreamStatus() {
        return upstreamStatus;
    }
}
