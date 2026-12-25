
package com.smartocr.ocr;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class OcrController {

    private final OcrService ocrService;

    public OcrController(OcrService ocrService) {
        this.ocrService = ocrService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "smart-ocr-api");
    }

    @PostMapping(
            value = "/ocr/recognize",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public OcrRecognitionResponse recognize(@RequestPart("image") MultipartFile image) {
        if (image.isEmpty()) {
            throw new InvalidImageException("Uploaded image is empty");
        }
        return ocrService.recognize(image);
    }

    @GetMapping("/ocr")
    public OcrHistoryPageResponse getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ocrService.getHistory(page, size);
    }

    @GetMapping("/ocr/{id}")
    public OcrRecordDetailResponse getRecord(@PathVariable UUID id) {
        return ocrService.getRecord(id);
    }
}
