from datetime import date
from enum import Enum
from typing import Optional, List, Dict, Any

from pydantic import BaseModel, Field, field_validator, model_validator


 
# Filters – extended with all metrics that exist on the Image entity
 

class QualityTier(str, Enum):
    """Convenience preset that maps to a score range."""
    LOW = "LOW"           # score < 0.4
    MEDIUM = "MEDIUM"     # 0.4 – 0.7
    HIGH = "HIGH"         # > 0.7


class SortField(str, Enum):
    createdAt = "createdAt"
    peopleCount = "peopleCount"
    score = "score"
    sharpness = "sharpness"
    brightness = "brightness"
    noise = "noise"
    composition = "composition"


class SortOrder(str, Enum):
    ASC = "ASC"
    DESC = "DESC"


class Filters(BaseModel):
    minPeople: Optional[int] = Field(None, ge=0, le=100,
        description="Minimum number of detected faces")
    maxPeople: Optional[int] = Field(None, ge=0, le=100,
        description="Maximum number of detected faces")

    dateFrom: Optional[date] = Field(None,
        description="Earliest upload / processing date (inclusive)")
    dateTo: Optional[date] = Field(None,
        description="Latest upload / processing date (inclusive)")

    minScore: Optional[float] = Field(None, ge=0.0, le=1.0,
        description="Minimum composite quality score")
    maxScore: Optional[float] = Field(None, ge=0.0, le=1.0,
        description="Maximum composite quality score")
    qualityTier: Optional[QualityTier] = Field(None,
        description="Convenience preset; expands to minScore/maxScore when set")

    minSharpness: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxSharpness: Optional[float] = Field(None, ge=0.0, le=1.0)

    minBrightness: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxBrightness: Optional[float] = Field(None, ge=0.0, le=1.0)

    minContrastMidtones: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxContrastMidtones: Optional[float] = Field(None, ge=0.0, le=1.0)

    minContrastIqr: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxContrastIqr: Optional[float] = Field(None, ge=0.0, le=1.0)

    minNoise: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxNoise: Optional[float] = Field(None, ge=0.0, le=1.0)

    minComposition: Optional[float] = Field(None, ge=0.0, le=1.0)
    maxComposition: Optional[float] = Field(None, ge=0.0, le=1.0)

    tags: List[str] = Field(default_factory=list,
        description="Semantic tags extracted from the user message")

    @field_validator("maxPeople")
    @classmethod
    def validate_max_people(cls, v, info):
        mn = info.data.get("minPeople")
        if v is not None and mn is not None and v < mn:
            raise ValueError("maxPeople cannot be less than minPeople")
        return v

    @model_validator(mode="after")
    def expand_quality_tier(self) -> "Filters":
        """Expand a qualityTier preset into concrete score bounds."""
        tier_map = {
            QualityTier.LOW:    (0.0, 0.4),
            QualityTier.MEDIUM: (0.4, 0.7),
            QualityTier.HIGH:   (0.7, 1.0),
        }
        if self.qualityTier is not None and self.qualityTier in tier_map:
            lo, hi = tier_map[self.qualityTier]
            if self.minScore is None:
                self.minScore = lo
            if self.maxScore is None:
                self.maxScore = hi
        return self

    @model_validator(mode="after")
    def validate_ranges(self) -> "Filters":
        pairs = [
            ("minScore", "maxScore"),
            ("minSharpness", "maxSharpness"),
            ("minBrightness", "maxBrightness"),
            ("minContrastMidtones", "maxContrastMidtones"),
            ("minContrastIqr", "maxContrastIqr"),
            ("minNoise", "maxNoise"),
            ("minComposition", "maxComposition"),
        ]
        for lo_key, hi_key in pairs:
            lo = getattr(self, lo_key)
            hi = getattr(self, hi_key)
            if lo is not None and hi is not None and hi < lo:
                raise ValueError(f"{hi_key} cannot be less than {lo_key}")
        return self


class Sort(BaseModel):
    field: SortField = SortField.createdAt
    order: SortOrder = SortOrder.DESC


class Pagination(BaseModel):
    page: int = Field(0, ge=0)
    size: int = Field(20, ge=1, le=100)


class ResponseModel(BaseModel):
    filters: Filters = Field(default_factory=Filters)
    sort: Sort = Field(default_factory=Sort)
    pagination: Pagination = Field(default_factory=Pagination)

class InputTokenDetails(BaseModel):
    audio: int = 0
    cache_read: int = 0


class OutputTokenDetails(BaseModel):
    audio: int = 0
    reasoning: int = 0


class TokenUsage(BaseModel):
    input_tokens: int = 0
    output_tokens: int = 0
    total_tokens: int = 0

    input_token_details: InputTokenDetails | None = None
    output_token_details: OutputTokenDetails | None = None
 
# Generic RabbitMQ envelope
class AiEvent(BaseModel):
    type: str
    payload: Dict[str, Any]

# LangGraph state
from langchain_core.messages import BaseMessage

class AgentState(BaseModel):
    messages: List[BaseMessage]

    class Config:
        arbitrary_types_allowed = True