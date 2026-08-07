"""
Orchestrates the full per-call AI pipeline described in the SRD's
High-Level Workflow diagram:

    Audio -> Whisper.cpp -> Transcript
          -> Speaker Analysis -> Talk vs Listen
          -> Ollama + Llama 3 -> Sales Tips (+ sentiment, + follow-up)
          -> PostgreSQL

Called synchronously from the /calls/{id}/analyze route. For an MVP this is
fine to run in-request; if calls get long, move this into a background task
(FastAPI BackgroundTasks) or a simple queue — noted in docs/deployment.md.
"""
import logging

from sqlalchemy.orm import Session

from app.models.call import Call, CallStatus
from app.services import diarization, llm, sentiment, whisper

logger = logging.getLogger(__name__)


def run_pipeline(db: Session, call: Call) -> Call:
    try:
        call.status = CallStatus.transcribing
        db.commit()

        transcript = whisper.transcribe(call.audio_path)
        call.transcript = transcript
        db.commit()

        call.status = CallStatus.analyzing
        db.commit()

        diar = diarization.diarize(call.audio_path)
        call.talk_ratio = diar.talk_ratio
        call.listen_ratio = diar.listen_ratio

        sentiment_result = sentiment.analyze_sentiment(transcript)
        call.sentiment = sentiment_result["sentiment"]
        call.interest_level = sentiment_result["interest_level"]
        call.buying_intent = sentiment_result["buying_intent"]

        tips = llm.generate_sales_tips(
            transcript=transcript,
            sentiment=call.sentiment,
            talk_ratio=call.talk_ratio,
            listen_ratio=call.listen_ratio,
        )
        call.mistakes = tips["mistakes"]
        call.improvements = tips["improvements"]
        call.score = tips["score"]

        follow_up = llm.extract_follow_up(transcript)
        call.follow_up_date = follow_up["follow_up_date"]
        call.follow_up_time = follow_up["follow_up_time"]

        call.status = CallStatus.complete
        db.commit()
        db.refresh(call)
        return call

    except Exception:
        logger.exception("Analysis pipeline failed for call %s", call.id)
        call.status = CallStatus.failed
        db.commit()
        raise
