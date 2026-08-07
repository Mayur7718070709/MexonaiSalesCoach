"""
Wraps the Whisper.cpp CLI binary to transcribe an uploaded audio file.

Requires Whisper.cpp built/installed locally and a model downloaded to
WHISPER_MODEL_PATH (see README.md "Local Setup" for exact commands).
"""
import json
import subprocess
from pathlib import Path

from app.core.config import settings


class WhisperError(RuntimeError):
    pass


def transcribe(audio_path: str) -> str:
    """
    Runs whisper.cpp on the given audio file and returns the plain-text transcript.

    Equivalent CLI call:
        ./whisper-cli -m models/ggml-base.en.bin -f audio.mp3 -oj -of output
    (-oj asks whisper.cpp to also write a .json file we parse for a clean transcript)
    """
    audio_file = Path(audio_path)
    if not audio_file.exists():
        raise WhisperError(f"Audio file not found: {audio_path}")

    output_stem = audio_file.with_suffix("")
    cmd = [
        settings.whisper_binary_path,
        "-m", settings.whisper_model_path,
        "-f", str(audio_file),
        "-oj",
        "-of", str(output_stem),
        "-nt",  # no timestamps in stdout
    ]

    try:
        subprocess.run(cmd, check=True, capture_output=True, text=True, timeout=600)
    except FileNotFoundError as exc:
        raise WhisperError(
            "whisper.cpp binary not found. Check WHISPER_BINARY_PATH in .env "
            "and that it's built (see README.md)."
        ) from exc
    except subprocess.CalledProcessError as exc:
        raise WhisperError(f"whisper.cpp failed: {exc.stderr}") from exc

    json_path = output_stem.with_suffix(".json")
    if not json_path.exists():
        raise WhisperError("whisper.cpp did not produce the expected output JSON.")

    with open(json_path, "r") as f:
        data = json.load(f)

    # whisper.cpp JSON output nests segments under "transcription"
    segments = data.get("transcription", [])
    transcript = " ".join(seg.get("text", "").strip() for seg in segments).strip()
    return transcript
