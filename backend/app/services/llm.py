"""
Thin client around Ollama's local HTTP API, plus the exact prompt templates
specified in the SRD for Feature 4 (AI Sales Tips) and Feature 5 (Follow-up
Reminder extraction).

Requires Ollama running locally (`ollama serve`) with the model pulled
(`ollama pull llama3`). See README.md "Local Setup".
"""
import json
import re

import httpx

from app.core.config import settings

SALES_TIPS_PROMPT = """You are an expert Sales Coach.
Analyze the conversation.
Suggest:
- 3 mistakes
- 3 improvements
- Overall score out of 100.

Conversation transcript:
{transcript}

Additional context:
- Customer sentiment: {sentiment}
- Talk ratio (salesperson): {talk_ratio}%
- Listen ratio (customer): {listen_ratio}%

Respond ONLY with valid JSON in this exact shape, nothing else:
{{
  "mistakes": ["...", "...", "..."],
  "improvements": ["...", "...", "..."],
  "score": 0
}}
"""

FOLLOW_UP_PROMPT = """Read the sales call transcript below. If the customer mentioned
a specific day and/or time to be contacted again (a follow-up), extract it.
If no follow-up was mentioned, return nulls.

Transcript:
{transcript}

Respond ONLY with valid JSON in this exact shape, nothing else:
{{
  "follow_up_date": "YYYY-MM-DD or null",
  "follow_up_time": "HH:MM or null"
}}
"""


def _call_ollama(prompt: str) -> str:
    response = httpx.post(
        f"{settings.ollama_host}/api/generate",
        json={"model": settings.ollama_model, "prompt": prompt, "stream": False},
        timeout=120,
    )
    response.raise_for_status()
    return response.json().get("response", "")


def _extract_json(raw_text: str) -> dict:
    """LLMs sometimes wrap JSON in prose or code fences — pull the first {...} block."""
    match = re.search(r"\{.*\}", raw_text, re.DOTALL)
    if not match:
        raise ValueError(f"No JSON object found in LLM response: {raw_text[:200]}")
    return json.loads(match.group(0))


def generate_sales_tips(
    transcript: str, sentiment: str, talk_ratio: float, listen_ratio: float
) -> dict:
    prompt = SALES_TIPS_PROMPT.format(
        transcript=transcript,
        sentiment=sentiment,
        talk_ratio=talk_ratio,
        listen_ratio=listen_ratio,
    )
    raw = _call_ollama(prompt)
    data = _extract_json(raw)
    return {
        "mistakes": data.get("mistakes", [])[:3],
        "improvements": data.get("improvements", [])[:3],
        "score": int(data.get("score", 0)),
    }


def extract_follow_up(transcript: str) -> dict:
    prompt = FOLLOW_UP_PROMPT.format(transcript=transcript)
    raw = _call_ollama(prompt)
    data = _extract_json(raw)
    return {
        "follow_up_date": data.get("follow_up_date") or None,
        "follow_up_time": data.get("follow_up_time") or None,
    }
