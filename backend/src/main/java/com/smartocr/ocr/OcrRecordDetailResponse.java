package com.smartocr.ocr;

import java.time.Instant;
import java.util.UUID;

public record OcrRecordDetailResponse(
        UUID id,
        String filename,
        String engine,
        String language,
        String text,
        Instant createdAt
) {
    public static OcrRecordDetailResponse from(OcrRecord record) {
        return new OcrRecordDetailResponse(
                record.getId(),
                record.getFilename(),
                record.getEngine(),
                record.getLanguage(),
                record.getExtractedText(),
                record.getCreatedAt()
        );
    }
}