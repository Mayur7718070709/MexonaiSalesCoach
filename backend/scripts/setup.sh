#!/usr/bin/env bash
# One-time local setup: creates venv, installs deps, runs DB migrations.
# Prereqs (see README.md): PostgreSQL running locally, Ollama installed,
# Whisper.cpp built with model downloaded.
set -e

cd "$(dirname "$0")/.."

if [ ! -d "venv" ]; then
    echo "Creating virtual environment..."
    python3 -m venv venv
fi

source venv/bin/activate
echo "Installing Python dependencies..."
pip install --upgrade pip
pip install -r requirements.txt

if [ ! -f ".env" ]; then
    echo "Creating .env from .env.example — edit it with your local values."
    cp .env.example .env
fi

echo "Running database migrations..."
alembic upgrade head

echo "Setup complete. Run scripts/run_dev.sh to start the backend."
