package com.smartocr.ocr;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
@RestController
@RequestMapping("/api/v1")
public class OcrController {
    private final OcrService ocrService;
    public OcrController(OcrService ocrService) { this.ocrService=ocrService; }
    @GetMapping("/health")
    public Map<String,String> health() { return Map.of("status","UP","service","smart-ocr-api"); }
    @PostMapping(value="/ocr/recognize", consumes=MediaType.MULTIPART_FORM_DATA_VALUE, produces=MediaType.APPLICATION_JSON_VALUE)
    public OcrRecognitionResponse recognize(@RequestPart("image") MultipartFile image) {
        if (image.isEmpty()) throw new InvalidImageException("Uploaded image is empty");
        return ocrService.recognize(image);
    }
}
