# Smart OCR — clean rebuild

A modular OCR application with Java 25 / Spring Boot, Python FastAPI + PaddleOCR, PostgreSQL, and Flutter for Android/iOS.

## Architecture

```text
Flutter (Android/iOS) -> Spring Boot API :8081 -> selected OCR provider
                                  |                 |-- PaddleOCR via FastAPI :8001 (default)
                                  |                 |-- Tesseract CLI (local fallback/provider)
                                  +----------> PostgreSQL
```

The public API remains `POST /api/v1/ocr/recognize`. Mobile clients call Spring Boot only. Spring Boot owns validation, persistence, and the stable response contract. The provider is selected by configuration; clients do not need a different endpoint.

## Repository layout

- `backend/` — Java 25, Spring Boot 3.5.16 REST API, PostgreSQL persistence, Paddle and Tesseract providers.
- `ai-service/` — Python 3.12, FastAPI, PaddleOCR CPU inference.
- `mobile/` — Flutter client for Android and iOS.
- `docker-compose.yml` — PostgreSQL, AI service and API.

## Quick start with Docker

1. Copy `.env.example` to `.env`.
2. Change `POSTGRES_PASSWORD` and set the same value in `DATABASE_PASSWORD`.
3. Stop any existing local processes using ports 8081 and 8001. PostgreSQL Compose uses host port 5433 to avoid colliding with a local PostgreSQL service.
4. Run `docker compose build --no-cache ai-service` once to guarantee a fresh pinned OCR image, then run `docker compose up -d --build`.
5. Open:
   - API health: http://localhost:8081/api/v1/health
   - Spring Swagger: http://localhost:8081/swagger-ui/index.html
   - AI health: http://localhost:8001/health (reports the installed PaddlePaddle and PaddleOCR versions)
   - AI Swagger: http://localhost:8001/docs

The first PaddleOCR request downloads model files. They are persisted in Docker volumes. The service is configured for CPU inference with oneDNN disabled to avoid the PaddlePaddle 3.3.x PIR/oneDNN crash observed in CPU inference. PaddlePaddle is pinned to 3.2.2 for reproducibility.

## OCR provider selection

The default is PaddleOCR. Set `OCR_PROVIDER=tesseract` in `.env` to use Tesseract instead. Both providers serve the same public endpoint: `POST /api/v1/ocr/recognize`.

Tesseract is installed in the backend Docker image with the English language pack. Configure `TESSERACT_COMMAND`, `TESSERACT_LANGUAGE`, `TESSERACT_PSM`, and `TESSERACT_TIMEOUT` if needed. Tesseract is a separate provider selection, not an automatic accuracy fallback; choose it explicitly. PaddleOCR remains the default.

## OCR API

- Method: `POST`
- Path: `/api/v1/ocr/recognize`
- Content type: `multipart/form-data`
- Required part: `image`
- Accepted formats: JPEG, PNG, WEBP, TIFF, BMP
- Default upload limit: 10 MiB

```bash
curl -X POST http://localhost:8081/api/v1/ocr/recognize -F "image=@sample.jpg"
```

Response includes extracted text, language, engine, and per-line confidence/bounding boxes when supplied by the provider.

## Local development

Use JDK 25 and Maven 3.9+. Python service uses 64-bit Python 3.12. For local Tesseract provider execution, install Tesseract OCR and ensure `tesseract.exe` is on PATH.

## Verification

- Backend: `mvn clean verify` (JDK 25)
- AI service: `pytest`
- Mobile: `flutter analyze` and Android debug APK build

The CI workflow verifies Java 25 backend tests, Python API tests, Flutter analysis and Android APK build. It also installs Tesseract on the backend runner.

Never commit real credentials. Change the local database password before exposing services outside your development machine.
