# AI Sales Coach — MVP

An Android app that records sales calls (with consent), transcribes them,
analyzes communication patterns, and delivers actionable AI coaching after
every call. Built strictly against the project SRD — see
`AI_Sales_Coach_Build_Prompt.md` for the full feature spec this codebase
implements.

## Structure

```
ai-sales-coach/
├── android-app/    # Kotlin + Jetpack Compose client (primary deliverable)
├── backend/        # FastAPI service (Whisper, diarization, Ollama pipeline)
├── docs/           # deployment.md
└── .github/workflows/ci.yml
```

## Local Setup

### 1. Backend

Prerequisites (all free, installed natively — no Docker):
- Python 3.11+
- PostgreSQL running locally
- [Ollama](https://ollama.com) installed, with `ollama pull llama3` run once
- [Whisper.cpp](https://github.com/ggerganov/whisper.cpp) built from source,
  with a model downloaded (e.g. `bash ./models/download-ggml-model.sh base.en`)
- A Firebase project with Authentication enabled, service account JSON
  downloaded (for `FIREBASE_CREDENTIALS_PATH`)

```bash
cd backend
bash scripts/setup.sh     # creates venv, installs deps, runs DB migrations
cp .env.example .env      # edit with your local Postgres/Firebase/Whisper paths
bash scripts/seed.sh      # optional: seeds a test user (mobile: 9999999999)
bash scripts/run_dev.sh   # starts Ollama (if needed) + FastAPI on :8000
```

Visit `http://localhost:8000/docs` for interactive API docs (Swagger UI).

**Minimum machine spec:** ~8GB free RAM (Llama 3 needs ~5GB to load).

### 2. Android App

Open `android-app/` in Android Studio (Hedgehog or newer).

- Emulator → backend on the same machine: leave `BASE_URL` in
  `NetworkModule.kt` as `http://10.0.2.2:8000/` (default).
- Physical device → backend on your LAN: change `BASE_URL` to your machine's
  local IP, e.g. `http://192.168.1.42:8000/`.
- Add your `google-services.json` (from the same Firebase project as the
  backend) to `android-app/app/`.

Run on an emulator or device (min SDK 26 / Android 8.0+).

## Feature Map

| SRD Feature | Backend | Android |
|---|---|---|
| 1. Call Recording | `POST /calls/upload` | `RecordingScreen.kt`, `UploadCallWorker.kt` |
| 2. Customer Sentiment Analysis | `app/services/sentiment.py` | `AnalysisScreen.kt` |
| 3. Talk vs. Listen Ratio | `app/services/diarization.py` | `AnalysisScreen.kt` |
| 4. Automated AI Sales Tips | `app/services/llm.py` | `AnalysisScreen.kt` |
| 5. Follow-up Reminder | `app/services/llm.py` (extraction) | `ReminderScheduler.kt`, `ReminderReceiver.kt` |
| Dashboard | `GET /dashboard/summary` | `DashboardScreen.kt` |

## Deployment

See [`docs/deployment.md`](docs/deployment.md) for the full VPS setup
(systemd services, no containers) plus notes on what Vercel is/isn't used for.

## GitHub → CI

Push this repo to GitHub; `.github/workflows/ci.yml` runs backend tests and
attempts an Android debug build on every push/PR. Note: run `gradle wrapper`
once locally and commit the generated `gradlew` + `gradle/wrapper/` files —
they're intentionally not included here since they're binary/generated.

## What's implemented vs. what needs your input

Implemented and testable as-is:
- Full backend: models, migrations, all API routes, AI pipeline orchestration
  (verified: imports cleanly, all routes registered, smoke test passes)
- Full Android source: all 5 screens, navigation, Retrofit client, background
  upload worker, reminder scheduling

Needs your setup before running end-to-end:
- Firebase project (Authentication + `google-services.json` / service account)
- Whisper.cpp binary + model file on your machine
- Ollama installed with `llama3` pulled
- Gradle wrapper generation for the Android project (one-time, in Android Studio)
- `n8n` was listed in the original SRD's tech stack but had no defined
  workflow — it is **not** wired into this build. Add it later once its
  purpose is defined.
