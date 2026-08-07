"""
Central app configuration. Reads from environment variables / .env file.
Copy .env.example to .env locally and fill in real values before running.
"""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    # Database
    database_url: str = "postgresql://postgres:postgres@localhost:5432/sales_coach"

    # Firebase
    firebase_project_id: str = "your-firebase-project-id"
    firebase_credentials_path: str = "./firebase-service-account.json"

    # Whisper.cpp
    whisper_binary_path: str = "./bin/whisper-cli"
    whisper_model_path: str = "./models/ggml-base.en.bin"

    # Ollama
    ollama_host: str = "http://localhost:11434"
    ollama_model: str = "llama3"

    # Security
    jwt_secret: str = "change-this-in-production"
    jwt_algorithm: str = "HS256"
    access_token_expire_minutes: int = 60

    # Storage
    audio_storage_dir: str = "./storage/audio"

    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8")


settings = Settings()
