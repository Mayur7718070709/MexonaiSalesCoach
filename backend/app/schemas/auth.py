from pydantic import BaseModel


class RegisterRequest(BaseModel):
    mobile: str
    password: str


class LoginRequest(BaseModel):
    mobile: str
    password: str


class TokenResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
