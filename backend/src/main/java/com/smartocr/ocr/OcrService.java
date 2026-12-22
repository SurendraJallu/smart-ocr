
package com.smartocr.ocr;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OcrService {

    private final OcrProvider provider;
    private final OcrRecordRepository repository;

    public OcrService(OcrProvider provider, OcrRecordRepository repository) {
        this.provider = provider;
        this.repository = repository;
    }

    public OcrRecognitionResponse recognize(MultipartFile image) {
        OcrProviderResult result = provider.recognize(image);
        UUID id = UUID.randomUUID();

        String filename = image.getOriginalFilename() == null
                ? "upload.bin"
                : image.getOriginalFilename();

        repository.save(new OcrRecord(
                id,
                filename,
                result.engine(),
                result.language(),
                result.text(),
                Instant.now()
        ));

        return new OcrRecognitionResponse(
                id, result.text(), result.language(),
                result.engine(), result.lines()
        );
    }

    public OcrHistoryPageResponse getHistory(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 100"
            );
        }

        Page<OcrRecord> records = repository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return new OcrHistoryPageResponse(
                records.getContent().stream()
                        .map(OcrHistoryItemResponse::from)
                        .toList(),
                records.getNumber(),
                records.getSize(),
                records.getTotalElements(),
                records.getTotalPages()
        );
    }

    public OcrRecordDetailResponse getRecord(UUID id) {
        OcrRecord record = repository.findById(id)
                .orElseThrow(() -> new OcrRecordNotFoundException(id));

        return OcrRecordDetailResponse.from(record);
    }
}
