# Smart OCR — clean rebuild

A modular OCR application with a Spring Boot API, Python FastAPI/PaddleOCR service, PostgreSQL persistence, and Flutter mobile client.

## Architecture

```text
Flutter (Android/iOS) -> Spring Boot API :8081 -> FastAPI/PaddleOCR :8001
                                  |
                                  +----------> PostgreSQL :5432
```

The public API remains `POST /api/v1/ocr/recognize`. Mobile clients call Spring Boot only. Spring Boot owns validation, persistence, and the stable response contract; Python is an internal OCR provider.

## Repository layout

- `backend/` — Java 21, Spring Boot REST API, PostgreSQL persistence and tests.
- `ai-service/` — Python 3.12, FastAPI, PaddleOCR.
- `mobile/` — Flutter client for Android and iOS.
- `docker-compose.yml` — PostgreSQL, AI service and API.

## Quick start with Docker

1. Copy `.env.example` to `.env`.
2. Change `POSTGRES_PASSWORD` and set the same value in `DATABASE_PASSWORD`.
3. Stop any existing local Spring Boot/Python processes using ports 8081 and 8001. PostgreSQL Compose uses host port 5433, so it does not compete for 5432.
4. Run `docker compose up --build`.
5. Open:
   - PostgreSQL is exposed on host port 5433 (container port 5432) to avoid colliding with an existing local PostgreSQL service.\n   - API health: http://localhost:8081/api/v1/health
   - Swagger: http://localhost:8081/swagger-ui/index.html
   - AI health: http://localhost:8001/health
   - AI Swagger: http://localhost:8001/docs

The first OCR request may take longer while PaddleOCR downloads/loads model files.

## Run locally on Windows

### PostgreSQL
Run PostgreSQL 16 and create the database/user configured in `backend/src/main/resources/application.yml`. Keep only one PostgreSQL server bound to port 5432.

### Python AI service
Use 64-bit Python 3.12:

```cmd
cd ai-service
py -3.12 -m venv .venv
.venv\Scripts\activate
python -m pip install --upgrade pip
pip install -r requirements.txt
uvicorn app.main:app --reload --host 0.0.0.0 --port 8001
```

### Spring Boot
Use JDK 21 and Maven 3.9+:

```cmd
cd backend
mvn clean verify
mvn spring-boot:run
```

For a host-run backend, set `SMART_OCR_AI_SERVICE_URL=http://localhost:8001`. Default PostgreSQL URL: `jdbc:postgresql://localhost:5432/smart_ocr`.

### Flutter
Install Flutter and platform tooling. This repository includes the Dart app source; generate the native Android/iOS runner folders once on Windows with `mobile\\bootstrap_windows.bat` (or run the equivalent `flutter create` command). Then:

```cmd
cd mobile
flutter pub get
flutter analyze
flutter run
```

Android emulator API URL: `http://10.0.2.2:8081`. For a physical phone, use the computer's LAN IP. iOS simulator can use `http://localhost:8081`.

## OCR API

`POST /api/v1/ocr/recognize`

- Content type: `multipart/form-data`
- Required part: `image`
- Accepted formats: JPEG, PNG, WEBP, TIFF, BMP
- Default upload limit: 10 MiB

```bash
curl -X POST http://localhost:8081/api/v1/ocr/recognize -F "image=@sample.jpg"
```

Response includes extracted text, language, engine, and per-line confidence/bounding boxes.

## Reliability and extension points

- OCR provider interface isolates PaddleOCR from the public API.
- Spring forwards uploads with a dedicated `RestTemplate` and `HttpEntity` multipart part. It does not manually build boundaries or log/consume request bodies.
- FastAPI validates upload size and image decoding before model invocation.
- Model initialization is lazy and thread-safe.
- PostgreSQL stores result metadata and extracted text; image bytes are not stored.
- Hosted vision/LLM processing is an explicit future adapter boundary and is not enabled by default.

## Verification

- Backend: `mvn verify`
- AI service: `pytest`
- Mobile: `flutter analyze`

Never commit real credentials. Change the local database password before exposing services outside your development machine.
