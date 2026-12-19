package com.smartocr.ocr;
import org.springframework.web.multipart.MultipartFile;
public interface OcrProvider {
    OcrProviderResult recognize(MultipartFile image);
}
