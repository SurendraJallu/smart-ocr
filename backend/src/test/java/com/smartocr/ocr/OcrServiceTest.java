
package com.smartocr.ocr;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class OcrServiceTest {

    @Mock
    private OcrProvider provider;

    @Mock
    private OcrRecordRepository repository;

    @InjectMocks
    private OcrService ocrService;

    private OcrRecord sampleRecord;

    @BeforeEach
    void setUp() {
        sampleRecord = new OcrRecord(
                UUID.randomUUID(),
                "certificate.jpg",
                "PaddleOCR",
                "en",
                "Certificate extracted text",
                Instant.parse("2026-12-22T10:00:00Z")
        );
    }

    @Test
    void recognizeProcessesImageAndSavesRecord() {
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "certificate.jpg",
                "image/jpeg",
                new byte[]{1, 2, 3}
        );

        OcrProviderResult providerResult = new OcrProviderResult(
                "Certificate extracted text",
                "en",
                "PaddleOCR",
                List.of()
        );

        when(provider.recognize(image)).thenReturn(providerResult);

        OcrRecognitionResponse response = ocrService.recognize(image);

        assertNotNull(response.id());
        assertEquals("Certificate extracted text", response.text());
        assertEquals("PaddleOCR", response.engine());
        assertEquals("en", response.language());

        ArgumentCaptor<OcrRecord> captor =
                ArgumentCaptor.forClass(OcrRecord.class);

        verify(repository).save(captor.capture());

        OcrRecord saved = captor.getValue();

        assertEquals(response.id(), saved.getId());
        assertEquals("certificate.jpg", saved.getFilename());
        assertEquals("PaddleOCR", saved.getEngine());
        assertEquals("en", saved.getLanguage());
        assertEquals("Certificate extracted text", saved.getExtractedText());

        verify(provider).recognize(image);
    }

    @Test
    void historyReturnsPaginatedRecordsInDescendingOrder() {
        when(repository.findAll(any(PageRequest.class)))
                .thenReturn(new PageImpl<>(
                        List.of(sampleRecord),
                        PageRequest.of(
                                0, 20,
                                Sort.by(Sort.Direction.DESC, "createdAt")
                        ),
                        1
                ));

        OcrHistoryPageResponse response =
                ocrService.getHistory(0, 20);

        assertEquals(1, response.content().size());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(1, response.totalElements());
        assertEquals(1, response.totalPages());

        assertEquals(
                sampleRecord.getId(),
                response.content().get(0).id()
        );

        assertEquals(
                "certificate.jpg",
                response.content().get(0).filename()
        );

        assertEquals(
                "PaddleOCR",
                response.content().get(0).engine()
        );

        verify(repository).findAll(
                PageRequest.of(
                        0, 20,
                        Sort.by(Sort.Direction.DESC, "createdAt")
                )
        );
    }

    @Test
    void historyRejectsInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ocrService.getHistory(0, 101)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void historyRejectsNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ocrService.getHistory(-1, 20)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void getRecordReturnsCompleteSavedRecord() {
        when(repository.findById(sampleRecord.getId()))
                .thenReturn(Optional.of(sampleRecord));

        OcrRecordDetailResponse response =
                ocrService.getRecord(sampleRecord.getId());

        assertEquals(sampleRecord.getId(), response.id());
        assertEquals("certificate.jpg", response.filename());
        assertEquals("PaddleOCR", response.engine());
        assertEquals("en", response.language());
        assertEquals(
                "Certificate extracted text",
                response.text()
        );
        assertEquals(sampleRecord.getCreatedAt(), response.createdAt());

        verify(repository).findById(sampleRecord.getId());
    }

    @Test
    void getRecordThrowsExceptionWhenRecordDoesNotExist() {
        UUID unknownId = UUID.randomUUID();

        when(repository.findById(unknownId))
                .thenReturn(Optional.empty());

        assertThrows(
                OcrRecordNotFoundException.class,
                () -> ocrService.getRecord(unknownId)
        );

        verify(repository).findById(unknownId);
    }
}
