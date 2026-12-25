package com.smartocr.ocr;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OcrRecordRepository extends JpaRepository<OcrRecord, UUID> {}
