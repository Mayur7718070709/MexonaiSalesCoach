"""
Feature 2 — Customer Sentiment Analysis.

Sends the transcript to Ollama (Llama 3) and asks for a structured
sentiment / interest / buying-intent result, matching the SRD example:

    Customer says: "This looks interesting. Can you send me pricing?"
    AI Result: Positive, Interest Level: 90%, Buying Intent: High
"""
from app.services.llm import _call_ollama, _extract_json

SENTIMENT_PROMPT = """You are analyzing a sales call transcript to judge the
CUSTOMER's sentiment only (not the salesperson's).

Transcript:
{transcript}

Respond ONLY with valid JSON in this exact shape, nothing else:
{{
  "sentiment": "Positive" | "Neutral" | "Negative",
  "interest_level": 0-100,
  "buying_intent": "Low" | "Medium" | "High"
}}
"""


def analyze_sentiment(transcript: str) -> dict:
    prompt = SENTIMENT_PROMPT.format(transcript=transcript)
    raw = _call_ollama(prompt)
    data = _extract_json(raw)
    return {
        "sentiment": data.get("sentiment", "Neutral"),
        "interest_level": int(data.get("interest_level", 0)),
        "buying_intent": data.get("buying_intent", "Low"),
    }
