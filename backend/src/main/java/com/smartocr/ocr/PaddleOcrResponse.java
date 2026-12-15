package com.smartocr.ocr;

import java.util.List;

public record PaddleOcrResponse(
        String engine,
        String text,
        List<OcrLine> lines
) {
    public record OcrLine(
            String text,
            Double confidence,
            Object boundingBox
    ) {
    }
}
