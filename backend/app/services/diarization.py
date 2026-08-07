"""
Speaker diarization using pyannote.audio — implements Feature 3 (Talk vs. Listen Ratio).

Requires:
    pip install pyannote.audio
    a HuggingFace access token with pyannote/speaker-diarization model terms accepted
    (see README.md "Local Setup" — this is a one-time free signup, not a paid step).

Import is done lazily inside the function so the rest of the backend can run
and be tested even before pyannote is installed/configured.
"""
from dataclasses import dataclass


@dataclass
class DiarizationResult:
    talk_ratio: float   # salesperson speaking time / total speaking time
    listen_ratio: float  # customer speaking time / total speaking time


def diarize(audio_path: str) -> DiarizationResult:
    from pyannote.audio import Pipeline  # local import — heavy dependency

    pipeline = Pipeline.from_pretrained("pyannote/speaker-diarization-3.1")
    diarization = pipeline(audio_path)

    speaker_durations: dict[str, float] = {}
    for turn, _, speaker in diarization.itertracks(yield_label=True):
        speaker_durations[speaker] = speaker_durations.get(speaker, 0.0) + (
            turn.end - turn.start
        )

    if not speaker_durations:
        return DiarizationResult(talk_ratio=0.0, listen_ratio=0.0)

    # Heuristic: the speaker with the most total talk time earlier in the call
    # is assumed to be the salesperson (the one who typically opens the call).
    # For MVP this can be refined later with explicit speaker tagging in the app.
    ordered = sorted(speaker_durations.items(), key=lambda kv: kv[1], reverse=True)
    total = sum(speaker_durations.values())
    salesperson_time = ordered[0][1]
    customer_time = total - salesperson_time

    talk_ratio = round((salesperson_time / total) * 100, 1) if total else 0.0
    listen_ratio = round((customer_time / total) * 100, 1) if total else 0.0

    return DiarizationResult(talk_ratio=talk_ratio, listen_ratio=listen_ratio)
