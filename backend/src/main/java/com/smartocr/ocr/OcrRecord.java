package com.smartocr.ocr;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
@Entity
@Table(name = "ocr_records")
public class OcrRecord {
    @Id private UUID id;
    @Column(nullable = false, length = 512) private String filename;
    @Column(nullable = false, length = 100) private String engine;
    @Column(nullable = false, length = 20) private String language;
    @Column(columnDefinition = "text") private String extractedText;
    @Column(nullable = false) private Instant createdAt;
    protected OcrRecord() {}
    public OcrRecord(UUID id, String filename, String engine, String language, String extractedText, Instant createdAt) {
        this.id=id; this.filename=filename; this.engine=engine; this.language=language; this.extractedText=extractedText; this.createdAt=createdAt;
    }
    public UUID getId(){return id;}
    public String getFilename(){return filename;}
    public String getEngine(){return engine;}
    public String getLanguage(){return language;}
    public String getExtractedText(){return extractedText;}
    public Instant getCreatedAt(){return createdAt;}
}
