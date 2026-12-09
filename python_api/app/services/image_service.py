import io
import cv2
import asyncio
import numpy as np
from PIL import Image

from app.core.storage_client import get_image, upload_image
from image_scorer.services.quality_assessment import QualityAssessment
from image_scorer.services.upscale import UpscaleService

_assessment = QualityAssessment()
_upscaler = UpscaleService()

def process_single_image(image_path: str):
    image_bytes = get_image(image_path)

    # bytes -> np array
    np_array = np.frombuffer(image_bytes, dtype=np.uint8)

    # covert np array to image
    image = cv2.imdecode(np_array, cv2.IMREAD_COLOR)

    if image is None:
        raise ValueError(f"Could not decode image at path: {image_path}")

    result: dict  = _assessment.assess(image)

    return result

def upscale_single_image(
    raw_path: str,
    upscale_path: str,
    upscale_view_path: str,
    mime_type: str = "image/jpeg"
) -> bool:
    # download original image bytes from storage
    image_bytes = get_image(raw_path)

    # decode image into OpenCV BGR format
    image = Image.open(io.BytesIO(image_bytes)).convert("RGB")
    image = cv2.cvtColor(np.array(image), cv2.COLOR_RGB2BGR)

    if image is None:
        raise ValueError(f"Could not decode image at path: {raw_path}")

    upscaled_image = _upscaler.upscale(image)

    _upload(path=upscale_path, image=upscaled_image, mime_type=mime_type)
    _upload(path=upscale_view_path, image=upscaled_image, mime_type="image/webp")


    return True

def _get_extension(mime_type: str) -> str:
    ext_types = {
        "image/jpeg": ".jpg",
        "image/png": ".png",
        "image/tiff": ".tiff",
        "image/webp": ".webp",
    }

    return ext_types.get(mime_type, ".png")

def _upload(
    path: str,
    image: np.ndarray,
    mime_type: str,
) -> None:

    encode_params = []

    if mime_type == "image/webp":
        encode_params = [
            cv2.IMWRITE_WEBP_QUALITY,
            80
        ]

    elif mime_type == "image/jpeg":
        encode_params = [
            cv2.IMWRITE_JPEG_QUALITY,
            90
        ]

    success, encoded_image =cv2.imencode(
        _get_extension(mime_type),
        image,
        encode_params
    )

    if not success:
        raise ValueError("Failed to encode upscaled image")

        # run blocking boto3 upload in thread

    upload_image(
        image_path=path,
        content_type=mime_type,
        image_bytes=encoded_image.tobytes()
    )