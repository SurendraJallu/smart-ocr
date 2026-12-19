package com.smartocr.ocr;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Component
@ConditionalOnProperty(name = "ocr.provider", havingValue = "paddle", matchIfMissing = true)
public class PaddleOcrClient implements OcrProvider {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public PaddleOcrClient(
            @Value("${ai-service.base-url:http://localhost:8001}") String baseUrl,
            @Value("${ai-service.connect-timeout:5s}") Duration connectTimeout,
            @Value("${ai-service.read-timeout:180s}") Duration readTimeout) {
        this.baseUrl = baseUrl;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public OcrProviderResult recognize(MultipartFile image) {
        try {
            String filename = image.getOriginalFilename() == null ? "upload.bin" : image.getOriginalFilename();
            ByteArrayResource fileResource = new ByteArrayResource(image.getBytes()) {
                @Override public String getFilename() { return filename; }
            };

            HttpHeaders partHeaders = new HttpHeaders();
            partHeaders.setContentType(image.getContentType() == null
                    ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(image.getContentType()));
            partHeaders.setContentDispositionFormData("image", filename);

            MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
            form.add("image", new HttpEntity<>(fileResource, partHeaders));

            HttpHeaders requestHeaders = new HttpHeaders();
            requestHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);
            HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(form, requestHeaders);

            OcrProviderResult response = restTemplate.postForObject(
                    baseUrl + "/api/v1/ocr/recognize", request, OcrProviderResult.class);
            if (response == null) throw new OcrProviderException("AI service returned an empty response");
            return new OcrProviderResult(response.text(), response.language(), response.engine(),
                    response.lines() == null ? List.of() : response.lines());
        } catch (HttpStatusCodeException ex) {
            throw new OcrProviderException("The OCR AI service rejected the uploaded file", ex, ex.getStatusCode());
        } catch (RestClientException ex) {
            throw new OcrProviderException("Could not communicate with the OCR AI service", ex);
        } catch (java.io.IOException ex) {
            throw new OcrProviderException("Could not read uploaded image", ex);
        }
    }
}
