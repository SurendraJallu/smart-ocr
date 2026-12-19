package com.smartocr.ocr;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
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
    @Autowired MockMvc mockMvc;
    @MockBean OcrService ocrService;

    @Test
    void missingImagePartReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart("/api/v1/ocr/recognize"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MISSING_FILE"));
    }

    @Test
    void recognizeAcceptsMultipartImage() throws Exception {
        when(ocrService.recognize(any())).thenReturn(new OcrRecognitionResponse(
                UUID.randomUUID(), "Hello OCR", "en", "PaddleOCR", List.of()));
        MockMultipartFile image = new MockMultipartFile("image", "sample.jpg", "image/jpeg", new byte[]{1,2,3});
        mockMvc.perform(multipart("/api/v1/ocr/recognize").file(image))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Hello OCR"))
                .andExpect(jsonPath("$.engine").value("PaddleOCR"));
    }
}
