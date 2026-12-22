package com.smartocr.ocr;

import java.util.List;

public record OcrHistoryPageResponse(
        List<OcrHistoryItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {}