package com.smartocr.ocr;
import java.util.List;
import java.util.UUID;
public record OcrRecognitionResponse(UUID id, String text, String language, String engine, List<OcrLine> lines) {}
