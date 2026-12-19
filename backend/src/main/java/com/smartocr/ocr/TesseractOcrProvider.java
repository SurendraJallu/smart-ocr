package com.smartocr.ocr;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@ConditionalOnProperty(name = "ocr.provider", havingValue = "tesseract")
public class TesseractOcrProvider implements OcrProvider {
    private final String command;
    private final String language;
    private final int pageSegmentationMode;
    private final Duration timeout;

    public TesseractOcrProvider(
            @Value("${ocr.tesseract.command:tesseract}") String command,
            @Value("${ocr.tesseract.language:eng}") String language,
            @Value("${ocr.tesseract.page-segmentation-mode:3}") int pageSegmentationMode,
            @Value("${ocr.tesseract.timeout:120s}") Duration timeout) {
        this.command = command;
        this.language = language;
        this.pageSegmentationMode = pageSegmentationMode;
        this.timeout = timeout;
    }

    @Override
    public OcrProviderResult recognize(MultipartFile image) {
        Path input = null;
        Path output = null;
        Path errorLog = null;
        try {
            String original = image.getOriginalFilename() == null ? "upload.png" : image.getOriginalFilename();
            String suffix = original.lastIndexOf('.') >= 0 ? original.substring(original.lastIndexOf('.')) : ".img";
            input = Files.createTempFile("smart-ocr-", suffix);
            output = Files.createTempFile("smart-ocr-tesseract-", ".txt");
            errorLog = Files.createTempFile("smart-ocr-tesseract-", ".log");
            Files.write(input, image.getBytes());

            Process process = new ProcessBuilder(
                    command, input.toAbsolutePath().toString(), "stdout",
                    "-l", language, "--psm", Integer.toString(pageSegmentationMode))
                    .redirectOutput(output.toFile())
                    .redirectError(errorLog.toFile())
                    .start();

            boolean finished = process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new OcrProviderException("Tesseract timed out after " + timeout);
            }
            String text = Files.readString(output, StandardCharsets.UTF_8).trim();
            if (process.exitValue() != 0) {
                String diagnostic = Files.readString(errorLog, StandardCharsets.UTF_8);
                throw new OcrProviderException("Tesseract failed (exit " + process.exitValue() + "): " + diagnostic);
            }
            List<OcrLine> lines = Arrays.stream(text.split("\\R"))
                    .map(String::trim).filter(line -> !line.isEmpty())
                    .map(line -> new OcrLine(line, null, null)).toList();
            return new OcrProviderResult(text, language, "Tesseract", lines);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new OcrProviderException("Tesseract execution was interrupted", ex);
        } catch (IOException ex) {
            throw new OcrProviderException("Could not execute Tesseract. Verify the executable path and installation.", ex);
        } finally {
            try { if (input != null) Files.deleteIfExists(input); } catch (IOException ignored) { }
            try { if (output != null) Files.deleteIfExists(output); } catch (IOException ignored) { }
            try { if (errorLog != null) Files.deleteIfExists(errorLog); } catch (IOException ignored) { }
        }
    }
}
