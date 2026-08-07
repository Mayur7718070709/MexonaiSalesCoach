from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.routers import auth, calls, dashboard

app = FastAPI(
    title="AI Sales Coach API",
    description="Backend for the AI Sales Coach Android app (MVP).",
    version="0.1.0",
)

# Loosened for local dev / Android emulator. Tighten before production.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(auth.router)
app.include_router(calls.router)
app.include_router(dashboard.router)


@app.get("/health")
def health_check():
    return {"status": "ok"}
