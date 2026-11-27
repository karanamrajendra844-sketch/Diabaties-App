"""Authentication module: PBKDF2-HMAC-SHA256 hashing and real OTP provider hook."""
import base64
import hashlib
import hmac
import os
import re
import time
from typing import Optional, Tuple

from . import database

PBKDF2_ITERATIONS = 120_000


def normalize_phone(raw_phone: str) -> str:
    cleaned = re.sub(r"[^\d+]", "", raw_phone.strip())
    digits = re.sub(r"\D", "", cleaned)
    if len(digits) < 10 or len(digits) > 15:
        raise ValueError("Phone number must contain 10 to 15 digits.")
    return f"+{digits}" if cleaned.startswith("+") else digits


def hash_passcode(passcode: str, salt: Optional[str] = None) -> Tuple[str, str]:
    if len(passcode) < 6:
        raise ValueError("Passcode must be at least 6 characters.")
    salt_bytes = base64.b64decode(salt) if salt else os.urandom(16)
    digest = hashlib.pbkdf2_hmac("sha256", passcode.encode("utf-8"), salt_bytes, PBKDF2_ITERATIONS)
    return base64.b64encode(digest).decode("ascii"), base64.b64encode(salt_bytes).decode("ascii")


def verify_passcode(passcode: str, expected_hash: str, salt: str) -> bool:
    candidate_hash, _ = hash_passcode(passcode, salt=salt)
    return hmac.compare_digest(candidate_hash, expected_hash)


def register_user(full_name: str, phone_number: str, passcode: str) -> int:
    normalized = normalize_phone(phone_number)
    if database.get_user_by_phone(normalized):
        raise ValueError("An account with this phone number already exists.")
    pw_hash, salt = hash_passcode(passcode)
    return database.create_user(full_name.strip(), normalized, pw_hash, salt, int(time.time()))


def authenticate_user(phone_number: str, passcode: str) -> dict:
    normalized = normalize_phone(phone_number)
    user = database.get_user_by_phone(normalized)
    if not user or not verify_passcode(passcode, user["password_hash"], user["password_salt"]):
        raise ValueError("Invalid phone number or passcode.")
    return user
