import enum
import uuid
from datetime import datetime

from sqlalchemy import (
    ARRAY,
    Column,
    DateTime,
    Enum,
    Float,
    ForeignKey,
    Integer,
    String,
    Text,
)
from sqlalchemy.dialects.postgresql import UUID

from app.core.db import Base


class CallStatus(str, enum.Enum):
    pending = "pending"          # uploaded, not yet analyzed
    transcribing = "transcribing"
    analyzing = "analyzing"
    complete = "complete"
    failed = "failed"


class Call(Base):
    __tablename__ = "calls"

    id = Column(UUID(as_uuid=True), primary_key=True, default=uuid.uuid4)
    user_id = Column(UUID(as_uuid=True), ForeignKey("users.id"), nullable=False)

    audio_path = Column(String, nullable=False)
    transcript = Column(Text, nullable=True)

    # Feature 2 — Customer Sentiment Analysis
    sentiment = Column(String, nullable=True)  # Positive / Neutral / Negative
    interest_level = Column(Integer, nullable=True)  # 0-100
    buying_intent = Column(String, nullable=True)  # Low / Medium / High

    # Feature 3 — Talk vs. Listen Ratio
    talk_ratio = Column(Float, nullable=True)
    listen_ratio = Column(Float, nullable=True)

    # Feature 4 — Automated AI Sales Tips
    mistakes = Column(ARRAY(String), nullable=True)
    improvements = Column(ARRAY(String), nullable=True)
    score = Column(Integer, nullable=True)  # 0-100

    # Feature 5 — Follow-up Reminder
    follow_up_date = Column(String, nullable=True)  # ISO date string, e.g. "2026-08-17"
    follow_up_time = Column(String, nullable=True)  # e.g. "10:00"

    status = Column(Enum(CallStatus), default=CallStatus.pending, nullable=False)
    created_at = Column(DateTime, default=datetime.utcnow)
