#!/usr/bin/env bash
# Seeds a test user so the Android app / Postman has something to log in with.
set -e

cd "$(dirname "$0")/.."
source venv/bin/activate

python3 - << 'PYEOF'
from app.core.db import SessionLocal
from app.models.user import User

db = SessionLocal()
existing = db.query(User).filter(User.mobile == "9999999999").first()
if not existing:
    user = User(mobile="9999999999")
    db.add(user)
    db.commit()
    print("Seeded test user: mobile=9999999999")
else:
    print("Test user already exists.")
db.close()
PYEOF
