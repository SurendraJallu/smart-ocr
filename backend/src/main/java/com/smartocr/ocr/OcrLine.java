package com.smartocr.ocr;
import com.fasterxml.jackson.databind.JsonNode;
public record OcrLine(String text, Double confidence, JsonNode boundingBox) {}
