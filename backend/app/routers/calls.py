import uuid
from pathlib import Path

from fastapi import APIRouter, Depends, HTTPException, UploadFile
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.db import get_db
from app.core.deps import get_current_user
from app.models.call import Call, CallStatus
from app.models.user import User
from app.schemas.call import CallDetail, CallSummary, UploadResponse
from app.services.analysis_pipeline import run_pipeline

router = APIRouter(prefix="/calls", tags=["calls"])


@router.post("/upload", response_model=UploadResponse)
def upload_call(
    file: UploadFile,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    """
    Feature 1 — Call Recording (server side of the flow).
    Android has already recorded + saved the file locally; this endpoint
    receives it and stores it as `meeting_{call_id}.mp3` per the SRD's
    output-artifact naming convention.
    """
    call_id = uuid.uuid4()
    storage_dir = Path(settings.audio_storage_dir)
    storage_dir.mkdir(parents=True, exist_ok=True)

    dest_path = storage_dir / f"meeting_{call_id}.mp3"
    with open(dest_path, "wb") as f:
        f.write(file.file.read())

    call = Call(
        id=call_id,
        user_id=user.id,
        audio_path=str(dest_path),
        status=CallStatus.pending,
    )
    db.add(call)
    db.commit()

    return UploadResponse(call_id=call.id, status=call.status.value)


@router.get("", response_model=list[CallSummary])
def list_calls(db: Session = Depends(get_db), user: User = Depends(get_current_user)):
    calls = (
        db.query(Call)
        .filter(Call.user_id == user.id)
        .order_by(Call.created_at.desc())
        .all()
    )
    return calls


@router.get("/{call_id}", response_model=CallDetail)
def get_call(
    call_id: uuid.UUID,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    call = (
        db.query(Call).filter(Call.id == call_id, Call.user_id == user.id).first()
    )
    if not call:
        raise HTTPException(status_code=404, detail="Call not found")
    return call


@router.post("/{call_id}/analyze", response_model=CallDetail)
def analyze_call(
    call_id: uuid.UUID,
    db: Session = Depends(get_db),
    user: User = Depends(get_current_user),
):
    """
    Runs the full pipeline: Whisper transcription -> diarization
    (talk/listen ratio) -> sentiment -> AI sales tips -> follow-up extraction.
    Populates the fields shown on the Android "AI Analysis Screen".
    """
    call = (
        db.query(Call).filter(Call.id == call_id, Call.user_id == user.id).first()
    )
    if not call:
        raise HTTPException(status_code=404, detail="Call not found")

    try:
        call = run_pipeline(db, call)
    except Exception as exc:
        raise HTTPException(
            status_code=500, detail=f"Analysis pipeline failed: {exc}"
        ) from exc

    return call
