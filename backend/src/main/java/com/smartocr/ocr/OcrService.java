
package com.smartocr.ocr;

import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OcrService {

    private final List<OcrEngine> ocrEngines;
    private final String selectedEngine;

    public OcrService(
            List<OcrEngine> ocrEngines,
            @Value("${smart-ocr.ocr.engine:tesseract}")
            String selectedEngine) {

        this.ocrEngines = ocrEngines;
        this.selectedEngine = selectedEngine.toLowerCase(Locale.ROOT);
    }

    public OcrRecognitionResponse recognize(MultipartFile image) {

        OcrEngine engine = ocrEngines.stream()
                .filter(candidate -> candidate.getEngineName()
                        .equalsIgnoreCase(selectedEngine))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Configured OCR engine is not available: "
                                + selectedEngine));

        return engine.recognize(image);
    }

    // Temporary compatibility method for the existing controller.
    public OcrRecognitionResponse recognizeEnglish(MultipartFile image) {
        return recognize(image);
    }
}
