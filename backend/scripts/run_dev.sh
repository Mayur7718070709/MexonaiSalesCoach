#!/usr/bin/env bash
# Starts Ollama (if not already running) and the FastAPI dev server.
# PostgreSQL is expected to already be running as a local service.
set -e

cd "$(dirname "$0")/.."
source venv/bin/activate

if ! curl -s http://localhost:11434 > /dev/null; then
    echo "Starting Ollama server in the background..."
    ollama serve &
    sleep 2
fi

echo "Starting FastAPI dev server on http://localhost:8000 ..."
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
