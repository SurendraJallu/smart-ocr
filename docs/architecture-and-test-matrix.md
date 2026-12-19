# Architecture and test matrix

## Request lifecycle

1. Flutter chooses an image and sends a multipart request with field name `image` to Spring Boot.
2. Spring Boot validates that a file was provided and applies the configured request-size limit.
3. `OcrProvider` abstracts the OCR engine. `PaddleOcrClient` sends a multipart `HttpEntity<Resource>` using a dedicated `RestTemplate` and Spring's `FormHttpMessageConverter`.
4. FastAPI independently checks size, decodes the image with Pillow, writes a temporary file, and invokes PaddleOCR in a worker thread.
5. FastAPI returns a stable provider DTO. Spring persists the OCR result metadata/text and returns its public DTO.
6. Flutter displays selectable recognized text.

The Spring client deliberately does not share a globally customized RestClient and does not manually assemble boundaries. The multipart regression test starts a local HTTP server and inspects the actual request bytes, part name, filename, boundary header, and file payload.

## Failure scenarios

| Scenario | Expected behavior |
|---|---|
| Missing file part | Spring/FastAPI validation error (4xx) |
| Empty file | 400 |
| Unsupported or corrupt image | 415 |
| Upload above configured limit | 413 |
| AI service unavailable | Spring returns 502 |
| AI service exceeds read timeout | Spring returns 502 with provider error |
| Database unavailable | API startup/request fails; restore PostgreSQL |
| First OCR call | May be slower due to lazy model initialization |
| No text in image | 200 with empty text and empty lines |
| Mobile network failure | Flutter displays a request error; user can retry |

## Automated checks

- Java MVC test verifies the public multipart endpoint contract.
- Java multipart regression test verifies the actual outbound request body and file part.
- Python tests verify health, valid multipart upload handoff, empty file, non-image, and upload-size validation without downloading/loading the Paddle model.
- Flutter CI resolves packages and runs static analysis.

## Production hardening still required

This branch is a local runnable foundation, not a production security release. Before exposing it publicly:
- Integrate Firebase JWT verification (or the selected identity provider) on Spring Boot.
- Restrict CORS to the real mobile/web origins.
- Use HTTPS and remove Android cleartext/iOS ATS development exceptions.
- Store credentials in a secret manager, not source control.
- Add per-user quotas, rate limits, retention/deletion controls, audit events, and observability.
- Use object storage only if original-image retention is required; the current implementation stores extracted text and metadata, not image bytes.
- Add a hosted vision/LLM adapter behind a separate interface for advanced document understanding; it is intentionally not called by the OCR endpoint yet.
