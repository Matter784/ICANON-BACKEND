from typing import Dict, Optional

from pydantic import BaseModel

class RabbitEvent(BaseModel):
    type: str
    payload: dict

class ImageProcessEvent(BaseModel):
    imageId: str
    filePath: str
    batchId: str

class ImageUpscaleEvent(BaseModel):
    imageId: str
    customerId: str
    batchId: str
    rawPath: str
    upscalePath: str
    upscaleViewPath: str
    contentType: str

class ImageBatchRequest(BaseModel):
    batch_id: str

    # key = image_id
    # value = file path/url
    images: Dict[str, str]

class ImageBatchResponse(BaseModel):
    message: str
    batch_id: str
    task_id: str

class AssessmentResult(BaseModel):
    score: float
    face_count: int
    sharpness: float
    contrast_mid: float
    contrast_iqr: float
    noise: float
    composition: float
    brightness: float

class ProcessImageResult(BaseModel):
    image_id: str
    status: str
    result: Optional[AssessmentResult] = None
    error: Optional[str] = None

class ProcessImageError(BaseModel):
    image_id: str
    status: str
    error: str