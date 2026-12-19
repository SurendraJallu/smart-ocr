package com.smartocr.ocr;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InvalidImageException.class)
    public ResponseEntity<Map<String, String>> invalidImage(InvalidImageException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "INVALID_IMAGE", "message", ex.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> missingImagePart(MissingServletRequestPartException ex) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "MISSING_FILE", "message", "Required multipart field 'image' is missing"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> uploadTooLarge(MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of("error", "UPLOAD_TOO_LARGE", "message", "Uploaded image exceeds the configured size limit"));
    }

    @ExceptionHandler(OcrProviderException.class)
    public ResponseEntity<Map<String, String>> providerError(OcrProviderException ex) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "OCR_PROVIDER_ERROR", "message", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> unexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "INTERNAL_ERROR", "message", "Unexpected server error"));
    }
}
