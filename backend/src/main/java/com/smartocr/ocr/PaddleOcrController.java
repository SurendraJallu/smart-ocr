
package com.smartocr.ocr;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Separate endpoint for testing Python PaddleOCR integration.
 * Existing Tesseract OCR endpoint remains unchanged.
 */
@RestController
@RequestMapping("/api/v1/ocr/paddle")
public class PaddleOcrController {

    private final PaddleOcrClient paddleOcrClient;

    public PaddleOcrController(PaddleOcrClient paddleOcrClient) {
        this.paddleOcrClient = paddleOcrClient;
    }

    @PostMapping(
        value = "/recognize",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public PaddleOcrResponse recognize(
            @RequestPart("image") MultipartFile image) {

        return paddleOcrClient.recognize(image);
    }
}
