# Deployment Guide — Backend (VPS, no containers)

This backend runs natively on a VPS (no Docker), matching local dev exactly:
plain Python venv, PostgreSQL, and Ollama all installed directly on the machine.

## 1. Provision a VPS

- DigitalOcean or Hetzner droplet, **4-8 GB RAM minimum** (Llama 3 needs ~5GB
  to load; Whisper.cpp needs headroom on top of that).
- Ubuntu 22.04 or 24.04 LTS recommended.

## 2. Install system dependencies

```bash
sudo apt update && sudo apt install -y python3-venv python3-pip postgresql \
    postgresql-contrib build-essential git
```

## 3. Install Ollama natively

```bash
curl -fsSL https://ollama.com/install.sh | sh
sudo systemctl enable ollama
sudo systemctl start ollama
ollama pull llama3
```

## 4. Set up PostgreSQL

```bash
sudo -u postgres createdb sales_coach
sudo -u postgres psql -c "ALTER USER postgres PASSWORD 'your-secure-password';"
```

## 5. Build Whisper.cpp

```bash
git clone https://github.com/ggerganov/whisper.cpp.git
cd whisper.cpp
make
bash ./models/download-ggml-model.sh base.en
```
Copy the resulting binary and model file paths into your `.env` on the server
(`WHISPER_BINARY_PATH`, `WHISPER_MODEL_PATH`).

## 6. Deploy the app code

```bash
git clone <your-github-repo-url> ai-sales-coach
cd ai-sales-coach/backend
bash scripts/setup.sh   # creates venv, installs deps, runs migrations
cp .env.example .env    # then edit with production DB/Ollama/Whisper/JWT values
```

## 7. Run FastAPI under systemd (always-on, auto-restart)

Create `/etc/systemd/system/sales-coach-api.service`:

```ini
[Unit]
Description=AI Sales Coach FastAPI backend
After=network.target postgresql.service ollama.service

[Service]
User=www-data
WorkingDirectory=/home/deploy/ai-sales-coach/backend
Environment="PATH=/home/deploy/ai-sales-coach/backend/venv/bin"
ExecStart=/home/deploy/ai-sales-coach/backend/venv/bin/gunicorn app.main:app \
    -k uvicorn.workers.UvicornWorker --bind 0.0.0.0:8000 --workers 2
Restart=always

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable sales-coach-api
sudo systemctl start sales-coach-api
sudo systemctl status sales-coach-api
```

## 8. (Optional) Put Nginx in front for TLS

```bash
sudo apt install -y nginx certbot python3-certbot-nginx
# Configure a reverse proxy from your domain to localhost:8000, then:
sudo certbot --nginx -d api.yourdomain.com
```

## 9. Redeploying on new pushes

```bash
cd ai-sales-coach && git pull
cd backend && source venv/bin/activate
pip install -r requirements.txt
alembic upgrade head
sudo systemctl restart sales-coach-api
```

## 10. Vercel (docs / web dashboard only)

If the team wants a public web dashboard or docs site separate from the
Android app, connect this GitHub repo to Vercel and point it at that
subfolder. **Do not** attempt to deploy the FastAPI/Whisper/Ollama backend to
Vercel — its serverless functions cannot run a persistent Ollama process or
the Whisper.cpp binary.

## Android release

See §7 of the build prompt (Week 4: production deployment, Play Store release
prep). Generate a signed AAB from Android Studio (`Build > Generate Signed
Bundle`), pointing `BASE_URL` in `NetworkModule.kt` at this VPS's domain
before building the release variant.
