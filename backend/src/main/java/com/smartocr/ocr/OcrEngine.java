package com.smartocr.ocr;

import org.springframework.web.multipart.MultipartFile;

public interface OcrEngine {

    OcrRecognitionResponse recognize(MultipartFile image);

    String getEngineName();
}