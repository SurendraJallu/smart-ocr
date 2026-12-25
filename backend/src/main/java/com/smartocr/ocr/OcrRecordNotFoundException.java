package com.smartocr.ocr;

import java.util.UUID;

public class OcrRecordNotFoundException extends RuntimeException {

    public OcrRecordNotFoundException(UUID id) {
        super("OCR record was not found: " + id);
    }
}