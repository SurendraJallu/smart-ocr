# Architecture and test matrix

## Request lifecycle

1. Flutter chooses an image and sends multipart field `image` to Spring Boot.
2. Spring Boot validates the upload and applies the configured request-size limit.
3. `OcrProvider` selects the configured provider. PaddleOCR uses a dedicated `RestTemplate` and multipart `HttpEntity<Resource>`; Tesseract uses the local CLI installed in the backend container.
4. FastAPI validates/decode-checks the image and runs PaddleOCR in a worker thread. CPU oneDNN is disabled and PaddlePaddle is pinned to 3.2.2 to avoid the observed PIR/oneDNN regression.
5. Spring persists OCR result metadata/text and returns the stable response contract.
6. Flutter displays selectable recognized text.

The public endpoint remains `POST /api/v1/ocr/recognize` for either provider. No provider-specific endpoint is exposed to mobile clients.

## Failure scenarios

| Scenario | Expected behavior |
|---|---|
| Missing file part | 4xx validation response |
| Empty file | 400 |
| Unsupported/corrupt image | 415 |
| Upload above configured limit | 413 |
| Paddle AI service unavailable | Spring provider error |
| Paddle AI service exceeds read timeout | Spring provider error |
| Tesseract binary missing | Clear provider execution error |
| Tesseract exceeds timeout | Provider timeout error |
| Database unavailable | API startup/request fails; restore PostgreSQL |
| First PaddleOCR call | May be slower while model files download/load |
| No text in image | 200 with empty text and empty lines |

## Automated checks

- Java MVC test verifies the public multipart endpoint contract.
- Java multipart regression test inspects outbound request bytes, field name, filename, boundary and image payload.
- CI compiles/tests on Java 25 and installs Tesseract on its Linux runner.
- Python tests verify health, valid multipart upload handoff, empty file, non-image and upload-size validation without downloading the Paddle model.
- Flutter CI resolves packages, runs analysis and builds an Android debug APK.

## Production hardening still required

This branch is a runnable local foundation, not a production security release. Before public exposure:
- Integrate Firebase JWT verification (or the selected identity provider).
- Restrict CORS to real origins; use HTTPS and remove development cleartext exceptions.
- Store credentials in a secret manager.
- Add per-user quotas, rate limits, retention/deletion controls, audit events and observability.
- Use object storage only if original-image retention is required; current implementation stores extracted text and metadata, not image bytes.
- Add hosted vision/LLM processing behind a separate adapter for advanced document understanding; it is not called by this OCR endpoint yet.
