# Smart OCR mobile

Flutter client for the Smart OCR Spring Boot API.

- Material 3 blue-and-white interface with light, dark and system themes.
- Theme preference saved locally on device.
- Camera capture and gallery selection with image preview.
- Multipart upload to POST /api/v1/ocr/recognize.
- Selectable OCR text and copy-to-clipboard.
- OCR history, refresh and saved-result detail view.

Android emulator build:
    flutter build apk --debug --dart-define=API_BASE_URL=http://10.0.2.2:8081

For a physical device, set API_BASE_URL to the reachable LAN address of the server.

Security: this increment does not add authentication; the API has no user identity or per-user record ownership. Treat it as a development build. Before production, use HTTPS, remove cleartext exceptions, add authentication and user-scoped history, and protect signing credentials with GitHub Actions secrets.

Validation:
    flutter pub get
    flutter analyze
    flutter test
    flutter build apk --debug --dart-define=API_BASE_URL=http://10.0.2.2:8081
