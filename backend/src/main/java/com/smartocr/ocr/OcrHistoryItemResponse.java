package com.smartocr.ocr;

import java.time.Instant;
import java.util.UUID;

public record OcrHistoryItemResponse(
        UUID id,
        String filename,
        String engine,
        String language,
        Instant createdAt
) {
    public static OcrHistoryItemResponse from(OcrRecord record) {
        return new OcrHistoryItemResponse(
                record.getId(),
                record.getFilename(),
                record.getEngine(),
                record.getLanguage(),
                record.getCreatedAt()
        );
    }
}