
package com.smartocr.ocr;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.client.ClientHttpRequestInterceptor;

@Component
public class PaddleOcrClient {

    private final RestClient restClient;

    public PaddleOcrClient(
            RestClient.Builder restClientBuilder,
            @Value("${smart-ocr.ai-service.base-url:http://localhost:8001}")
            String baseUrl) {

       this.restClient = restClientBuilder
        .baseUrl(baseUrl)
       .requestInterceptor((request, body, execution) -> {
                System.out.println("========== OUTGOING PYTHON REQUEST ==========");
                System.out.println("URL: " + request.getURI());
                System.out.println("Method: " + request.getMethod());
                System.out.println("Headers: " + request.getHeaders());
                System.out.println("Body size: " + body.length);

                String bodyText = new String(
                        body,
                        java.nio.charset.StandardCharsets.ISO_8859_1
                );

                System.out.println(
                        "Contains image field: " +
                        bodyText.contains("name=\"image\"")
                );

                System.out.println(
                        "Contains filename: " +
                        bodyText.contains("rare-pentel-mark-sheet-template-vh65n.png")
                );

                System.out.println("Body prefix:");

                int prefixLength = Math.min(body.length, 500);

                System.out.println(
                        new String(
                                body,
                                0,
                                prefixLength,
                                java.nio.charset.StandardCharsets.ISO_8859_1
                        )
                );

                System.out.println("==============================================");

                return execution.execute(request, body);
            })
        .build();
    }


public PaddleOcrResponse recognize(MultipartFile image) {
    if (image == null || image.isEmpty()) {
        throw new IllegalArgumentException("Image must not be empty.");
    }

    try {
        String filename = image.getOriginalFilename() != null
                ? image.getOriginalFilename()
                : "upload.png";

        ByteArrayResource resource =
                new ByteArrayResource(image.getBytes()) {
                    @Override
                    public String getFilename() {
                        return filename;
                    }
                };

        MultipartBodyBuilder builder = new MultipartBodyBuilder();

        builder.part("image", resource)
                .filename(filename)
                .contentType(image.getContentType() != null
                        ? MediaType.parseMediaType(image.getContentType())
                        : MediaType.APPLICATION_OCTET_STREAM);

       PaddleOcrResponse response = restClient.post()
        .uri("/api/v1/ocr/recognize")
        .contentType(MediaType.MULTIPART_FORM_DATA)
        .body(builder.build())
        .retrieve()
        .body(PaddleOcrResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Python OCR service returned an empty response.");
        }

        return response;

    } catch (IOException ex) {
        throw new IllegalStateException(
                "Could not read the uploaded image.", ex);
    }
}

}
