
package com.smartocr.ocr;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OcrController.class)
@Import(ApiExceptionHandler.class)
class OcrControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    OcrService ocrService;

    @Test
    void missingImagePartReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/v1/ocr/recognize"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MISSING_FILE"));
    }

    @Test
    void recognizeAcceptsMultipartImage() throws Exception {
        when(ocrService.recognize(any())).thenReturn(
                new OcrRecognitionResponse(
                        UUID.randomUUID(),
                        "Hello OCR",
                        "en",
                        "PaddleOCR",
                        List.of()
                )
        );

        MockMultipartFile image = new MockMultipartFile(
                "image", "sample.jpg", "image/jpeg", new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/v1/ocr/recognize").file(image))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Hello OCR"))
                .andExpect(jsonPath("$.engine").value("PaddleOCR"));
    }

    @Test
    void historyReturnsPaginatedRecords() throws Exception {
        when(ocrService.getHistory(0, 20)).thenReturn(
                new OcrHistoryPageResponse(
                        List.of(new OcrHistoryItemResponse(
                                UUID.randomUUID(),
                                "sample.jpg",
                                "PaddleOCR",
                                "en",
                                Instant.parse("2026-12-22T10:00:00Z")
                        )),
                        0, 20, 1, 1
                )
        );

        mockMvc.perform(get("/api/v1/ocr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].filename").value("sample.jpg"))
                .andExpect(jsonPath("$.content[0].engine").value("PaddleOCR"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void getRecordReturnsCompleteOcrResult() throws Exception {
        UUID id = UUID.randomUUID();

        when(ocrService.getRecord(id)).thenReturn(
                new OcrRecordDetailResponse(
                        id,
                        "certificate.jpg",
                        "PaddleOCR",
                        "en",
                        "Extracted certificate text",
                        Instant.parse("2026-12-22T10:00:00Z")
                )
        );

        mockMvc.perform(get("/api/v1/ocr/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.text").value("Extracted certificate text"))
                .andExpect(jsonPath("$.engine").value("PaddleOCR"));
    }

    @Test
    void unknownRecordReturnsNotFound() throws Exception {
        UUID id = UUID.randomUUID();

        when(ocrService.getRecord(id))
                .thenThrow(new OcrRecordNotFoundException(id));

        mockMvc.perform(get("/api/v1/ocr/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("OCR_RECORD_NOT_FOUND"));
    }

    @Test
    void invalidPageSizeReturnsBadRequest() throws Exception {
        when(ocrService.getHistory(0, 101))
                .thenThrow(new IllegalArgumentException(
                        "Page must be non-negative and size must be between 1 and 100"
                ));

        mockMvc.perform(get("/api/v1/ocr")
                        .param("page", "0")
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
    }
}
