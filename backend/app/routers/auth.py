"""
Auth endpoints. Per the SRD's Login screen spec (Mobile + Password), and the
tech stack's "Firebase Authentication (Free Tier)".

Flow implemented here:
1. Android app authenticates the user directly against Firebase Auth SDK
   (mobile/password) and gets a Firebase ID token.
2. App sends that Firebase ID token to /auth/login here.
3. Backend verifies it with firebase_admin, creates/finds the local User row,
   and issues its own short-lived API JWT for subsequent requests.

This keeps Firebase as the source of truth for credentials (matches the
free-tier requirement) while backend routes stay simple to test with a
normal Bearer token.
"""
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.core.db import get_db
from app.core.security import create_access_token
from app.models.user import User
from app.schemas.auth import LoginRequest, RegisterRequest, TokenResponse

router = APIRouter(prefix="/auth", tags=["auth"])


def _verify_firebase_token(id_token: str) -> str:
    """Returns the Firebase UID for a valid ID token. Raises 401 if invalid."""
    import firebase_admin
    from firebase_admin import auth as firebase_auth, credentials

    from app.core.config import settings

    if not firebase_admin._apps:
        cred = credentials.Certificate(settings.firebase_credentials_path)
        firebase_admin.initialize_app(cred)

    try:
        decoded = firebase_auth.verify_id_token(id_token)
        return decoded["uid"]
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid Firebase token",
        ) from exc


@router.post("/register", response_model=TokenResponse)
def register(payload: RegisterRequest, db: Session = Depends(get_db)):
    """
    Registration record kept locally for mobile-number lookup / dashboard
    queries. Actual credential creation happens client-side via the Firebase
    Auth SDK; the Android app calls this right after Firebase sign-up succeeds,
    passing the Firebase ID token as `password` field is NOT how this works in
    production — see NOTE below.
    """
    existing = db.query(User).filter(User.mobile == payload.mobile).first()
    if existing:
        raise HTTPException(status_code=400, detail="Mobile number already registered")

    user = User(mobile=payload.mobile)
    db.add(user)
    db.commit()
    db.refresh(user)

    token = create_access_token(subject=str(user.id))
    return TokenResponse(access_token=token)


@router.post("/login", response_model=TokenResponse)
def login(payload: LoginRequest, db: Session = Depends(get_db)):
    """
    NOTE: `payload.password` here is expected to be the Firebase ID token the
    Android app already obtained from the Firebase Auth SDK (field name kept
    as `password` to match the SRD's two-field Login screen spec — rename to
    `firebase_id_token` if that's confusing for the team).
    """
    firebase_uid = _verify_firebase_token(payload.password)

    user = db.query(User).filter(User.mobile == payload.mobile).first()
    if not user:
        user = User(mobile=payload.mobile, firebase_uid=firebase_uid)
        db.add(user)
        db.commit()
        db.refresh(user)
    elif not user.firebase_uid:
        user.firebase_uid = firebase_uid
        db.commit()

    token = create_access_token(subject=str(user.id))
    return TokenResponse(access_token=token)
