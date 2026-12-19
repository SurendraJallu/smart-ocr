import logging
from importlib.metadata import PackageNotFoundError, version
import os
import tempfile
from pathlib import Path
from threading import Lock
from typing import Any

from fastapi import FastAPI, File, HTTPException, UploadFile
from PIL import Image, UnidentifiedImageError
from pydantic import BaseModel
from starlette.concurrency import run_in_threadpool

logging.basicConfig(level=os.getenv("LOG_LEVEL", "INFO"))
logger = logging.getLogger("smart-ocr-ai")

MAX_UPLOAD_BYTES = int(os.getenv("MAX_UPLOAD_BYTES", str(10 * 1024 * 1024)))
OCR_LANG = os.getenv("OCR_LANG", "en")
ALLOWED_FORMATS = {"JPEG", "PNG", "WEBP", "TIFF", "BMP"}

app = FastAPI(title="Smart OCR AI Service", version="1.0.1")
_ocr_instance: Any | None = None
_ocr_lock = Lock()
_predict_lock = Lock()


class OcrLine(BaseModel):
    text: str
    confidence: float | None = None
    boundingBox: Any | None = None


class OcrResponse(BaseModel):
    text: str
    language: str
    engine: str
    lines: list[OcrLine]


def get_ocr() -> Any:
    global _ocr_instance
    if _ocr_instance is None:
        with _ocr_lock:
            if _ocr_instance is None:
                from paddleocr import PaddleOCR
                logger.info("Initializing PaddleOCR; first request may take time")
                _ocr_instance = PaddleOCR(
                    lang=OCR_LANG,
                    device="cpu",
                    enable_mkldnn=False,
                    use_doc_orientation_classify=False,
                    use_doc_unwarping=False,
                    use_textline_orientation=False,
                )
                logger.info("PaddleOCR initialized (CPU, oneDNN disabled)")
    return _ocr_instance


def normalize(value: Any) -> Any:
    if hasattr(value, "tolist"):
        return value.tolist()
    if isinstance(value, dict):
        return {str(k): normalize(v) for k, v in value.items()}
    if isinstance(value, (list, tuple)):
        return [normalize(v) for v in value]
    if hasattr(value, "item"):
        return value.item()
    return value


def extract_lines(result: Any) -> list[dict[str, Any]]:
    raw = getattr(result, "json", None)
    if callable(raw):
        raw = raw()
    if isinstance(raw, str):
        import json
        raw = json.loads(raw)
    if not isinstance(raw, dict):
        try:
            raw = dict(result)
        except (TypeError, ValueError):
            raw = {}
    data = raw.get("res", raw)
    texts = data.get("rec_texts", []) or []
    scores = data.get("rec_scores", []) or []
    boxes = data.get("rec_boxes", []) or []
    lines = []
    for i, text in enumerate(texts):
        score = scores[i] if i < len(scores) else None
        box = boxes[i] if i < len(boxes) else None
        lines.append({
            "text": str(text),
            "confidence": float(score) if score is not None else None,
            "boundingBox": normalize(box) if box is not None else None,
        })
    return lines


def run_ocr(image_path: str) -> dict[str, Any]:
    # Serialize predictor use until a measured, thread-safe worker strategy exists.
    with _predict_lock:
        results = get_ocr().predict(image_path)
    lines: list[dict[str, Any]] = []
    for result in results:
        lines.extend(extract_lines(result))
    return {
        "text": "\n".join(line["text"] for line in lines),
        "language": OCR_LANG,
        "engine": "PaddleOCR",
        "lines": lines,
    }


@app.get("/health")
def _package_version(package: str) -> str | None:
    try:
        return version(package)
    except PackageNotFoundError:
        return None


@app.get("/health")
def health() -> dict[str, Any]:
    return {
        "service": "smart-ocr-ai-service",
        "status": "UP",
        "ocrModelLoaded": _ocr_instance is not None,
        "paddleVersion": _package_version("paddlepaddle"),
        "paddleOcrVersion": _package_version("paddleocr"),
    }


@app.post("/api/v1/ocr/recognize", response_model=OcrResponse)
async def recognize(image: UploadFile = File(...)) -> dict[str, Any]:
    suffix = Path(image.filename or "").suffix.lower() or ".img"
    temp_path: str | None = None
    try:
        contents = await image.read(MAX_UPLOAD_BYTES + 1)
        if not contents:
            raise HTTPException(status_code=400, detail="Uploaded image is empty")
        if len(contents) > MAX_UPLOAD_BYTES:
            raise HTTPException(status_code=413, detail="Image exceeds upload size limit")
        try:
            from io import BytesIO
            with Image.open(BytesIO(contents)) as img:
                image_format = (img.format or "").upper()
                img.verify()
        except (UnidentifiedImageError, OSError):
            raise HTTPException(status_code=415, detail="Upload a valid image file")
        if image_format not in ALLOWED_FORMATS:
            raise HTTPException(status_code=415, detail="Unsupported image format")

        with tempfile.NamedTemporaryFile(delete=False, suffix=suffix) as temp:
            temp.write(contents)
            temp_path = temp.name

        return await run_in_threadpool(run_ocr, temp_path)
    except HTTPException:
        raise
    except Exception as exc:
        logger.exception("OCR processing failed")
        raise HTTPException(status_code=500, detail="OCR processing failed") from exc
    finally:
        await image.close()
        if temp_path:
            Path(temp_path).unlink(missing_ok=True)
