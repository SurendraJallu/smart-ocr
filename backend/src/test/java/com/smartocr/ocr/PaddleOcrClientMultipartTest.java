package com.smartocr.ocr;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class PaddleOcrClientMultipartTest {

    @Test
    void forwardsImageAsMultipartFormData() throws Exception {
        AtomicReference<byte[]> receivedBody = new AtomicReference<>();
        AtomicReference<String> receivedContentType = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/ocr/recognize", exchange -> {
            receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            receivedBody.set(exchange.getRequestBody().readAllBytes());
            byte[] response = """
                    {"text":"test text","language":"en","engine":"PaddleOCR","lines":[]}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();

        try {
            byte[] imageBytes = new byte[]{(byte) 0xff, (byte) 0xd8, 0x01, 0x02, 0x03};
            MockMultipartFile image = new MockMultipartFile(
                    "image", "sample image.jpg", "image/jpeg", imageBytes);

            PaddleOcrClient client = new PaddleOcrClient(
                    "http://127.0.0.1:" + server.getAddress().getPort(),
                    Duration.ofSeconds(2),
                    Duration.ofSeconds(5));

            OcrProviderResult result = client.recognize(image);
            String body = new String(receivedBody.get(), StandardCharsets.ISO_8859_1);

            assertTrue(result.text().contains("test text"));
            assertTrue(receivedContentType.get().startsWith("multipart/form-data;"));
            assertTrue(receivedBody.get().length > imageBytes.length);
            assertTrue(body.contains("name=\"image\""));
            assertTrue(body.contains("filename=\"sample image.jpg\""));
            assertTrue(body.contains("\u00ff\u00d8"));
        } finally {
            server.stop(0);
        }
    }
}
