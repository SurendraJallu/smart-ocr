from io import BytesIO

from fastapi.testclient import TestClient
from PIL import Image

import app.main as main

client = TestClient(main.app)


def make_png() -> bytes:
    buffer = BytesIO()
    Image.new("RGB", (2, 2), color="white").save(buffer, format="PNG")
    return buffer.getvalue()


def test_recognize_passes_valid_image_to_engine(monkeypatch):
    def fake_run_ocr(path: str):
        assert path
        return {
            "text": "sample text",
            "language": "en",
            "engine": "PaddleOCR",
            "lines": [{"text": "sample text", "confidence": 0.99, "boundingBox": [0, 0, 2, 2]}],
        }

    monkeypatch.setattr(main, "run_ocr", fake_run_ocr)
    response = client.post(
        "/api/v1/ocr/recognize",
        files={"image": ("sample.png", make_png(), "image/png")},
    )

    assert response.status_code == 200
    assert response.json()["text"] == "sample text"
    assert response.json()["lines"][0]["confidence"] == 0.99


def test_recognize_rejects_empty_upload():
    response = client.post(
        "/api/v1/ocr/recognize",
        files={"image": ("empty.png", b"", "image/png")},
    )
    assert response.status_code == 400


def test_recognize_rejects_non_image_upload():
    response = client.post(
        "/api/v1/ocr/recognize",
        files={"image": ("notes.txt", b"not an image", "text/plain")},
    )
    assert response.status_code == 415


def test_recognize_enforces_upload_limit(monkeypatch):
    monkeypatch.setattr(main, "MAX_UPLOAD_BYTES", 8)
    response = client.post(
        "/api/v1/ocr/recognize",
        files={"image": ("large.png", make_png(), "image/png")},
    )
    assert response.status_code == 413
