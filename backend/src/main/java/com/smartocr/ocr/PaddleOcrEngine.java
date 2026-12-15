
package com.smartocr.ocr;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PaddleOcrEngine implements OcrEngine {

    private final PaddleOcrClient paddleOcrClient;

    public PaddleOcrEngine(PaddleOcrClient paddleOcrClient) {
        this.paddleOcrClient = paddleOcrClient;
    }

    @Override
    public OcrRecognitionResponse recognize(MultipartFile image) {

        PaddleOcrResponse response =
                paddleOcrClient.recognize(image);

        return new OcrRecognitionResponse(
                response.text(),
                "unknown",
                getEngineName()
        );
    }

    @Override
    public String getEngineName() {
        return "PaddleOCR";
    }
}
