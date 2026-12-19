package com.smartocr.ocr;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
@Service
public class OcrService {
    private final OcrProvider provider;
    private final OcrRecordRepository repository;
    public OcrService(OcrProvider provider, OcrRecordRepository repository) {
        this.provider=provider; this.repository=repository;
    }
    public OcrRecognitionResponse recognize(MultipartFile image) {
        OcrProviderResult result=provider.recognize(image);
        UUID id=UUID.randomUUID();
        String filename=image.getOriginalFilename()==null ? "upload.bin" : image.getOriginalFilename();
        repository.save(new OcrRecord(id, filename, result.engine(), result.language(), result.text(), Instant.now()));
        return new OcrRecognitionResponse(id, result.text(), result.language(), result.engine(), result.lines());
    }
}
