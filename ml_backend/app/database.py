"""Database management with PBKDF2 password hashing and consent-gated history."""
import os
import sqlite3
from pathlib import Path
from typing import Any, Dict, List, Optional

DB_PATH = Path(os.getenv("SCREENING_DB_PATH", "screening_assistant.db"))


def get_connection() -> sqlite3.Connection:
    conn = sqlite3.connect(DB_PATH, check_same_thread=False)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn


def init_db() -> None:
    with get_connection() as conn:
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                full_name TEXT NOT NULL,
                phone_number TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                password_salt TEXT NOT NULL,
                created_at INTEGER NOT NULL
            );
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS screening_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL,
                age_years INTEGER NOT NULL,
                glucose_mg_dl REAL NOT NULL,
                bmi REAL NOT NULL,
                blood_pressure_mmhg REAL NOT NULL,
                model_name TEXT NOT NULL,
                risk_category TEXT NOT NULL,
                calibrated_probability REAL NOT NULL,
                created_at INTEGER NOT NULL,
                FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
            );
            """
        )
        conn.commit()


def create_user(full_name: str, phone: str, pw_hash: str, salt: str, ts: int) -> int:
    with get_connection() as conn:
        cur = conn.execute(
            "INSERT INTO users (full_name, phone_number, password_hash, password_salt, created_at) VALUES (?, ?, ?, ?, ?)",
            (full_name, phone, pw_hash, salt, ts),
        )
        conn.commit()
        return int(cur.lastrowid)


def get_user_by_phone(phone: str) -> Optional[Dict[str, Any]]:
    with get_connection() as conn:
        row = conn.execute("SELECT * FROM users WHERE phone_number = ?", (phone,)).fetchone()
        return dict(row) if row else None


def save_screening_record(record: Dict[str, Any]) -> int:
    with get_connection() as conn:
        cur = conn.execute(
            """
            INSERT INTO screening_records
            (user_id, age_years, glucose_mg_dl, bmi, blood_pressure_mmhg, model_name, risk_category, calibrated_probability, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                record["user_id"],
                record["age_years"],
                record["glucose_mg_dl"],
                record["bmi"],
                record["blood_pressure_mmhg"],
                record["model_name"],
                record["risk_category"],
                record["calibrated_probability"],
                record["created_at"],
            ),
        )
        conn.commit()
        return int(cur.lastrowid)


def list_screening_records(user_id: int) -> List[Dict[str, Any]]:
    with get_connection() as conn:
        rows = conn.execute(
            "SELECT * FROM screening_records WHERE user_id = ? ORDER BY created_at DESC",
            (user_id,),
        ).fetchall()
        return [dict(r) for r in rows]


def delete_user_and_data(user_id: int) -> None:
    with get_connection() as conn:
        conn.execute("DELETE FROM screening_records WHERE user_id = ?", (user_id,))
        conn.execute("DELETE FROM users WHERE id = ?", (user_id,))
        conn.commit()
