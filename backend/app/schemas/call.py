import uuid
from datetime import datetime

from pydantic import BaseModel


class CallSummary(BaseModel):
    id: uuid.UUID
    status: str
    sentiment: str | None = None
    score: int | None = None
    created_at: datetime

    class Config:
        from_attributes = True


class CallDetail(BaseModel):
    id: uuid.UUID
    status: str
    transcript: str | None = None

    sentiment: str | None = None
    interest_level: int | None = None
    buying_intent: str | None = None

    talk_ratio: float | None = None
    listen_ratio: float | None = None

    mistakes: list[str] | None = None
    improvements: list[str] | None = None
    score: int | None = None

    follow_up_date: str | None = None
    follow_up_time: str | None = None

    created_at: datetime

    class Config:
        from_attributes = True


class UploadResponse(BaseModel):
    call_id: uuid.UUID
    status: str
