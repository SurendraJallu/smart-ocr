package com.smartocr.ocr;
import java.util.List;
public record OcrProviderResult(String text, String language, String engine, List<OcrLine> lines) {}
