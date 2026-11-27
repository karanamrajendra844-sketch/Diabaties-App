"""FastAPI entry point connecting auth, validation, ML prediction, and consent-gated DB."""
import time
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

from . import auth, database, ml_predictor, result_processor
from .validation import HealthScreeningRequest

app = FastAPI(title="Diabetes Risk Screening Assistant API", version="1.0.0")
database.init_db()


class RegisterPayload(BaseModel):
    full_name: str
    phone_number: str
    passcode: str


class LoginPayload(BaseModel):
    phone_number: str
    passcode: str


@app.post("/api/auth/register")
def register(payload: RegisterPayload):
    try:
        user_id = auth.register_user(payload.full_name, payload.phone_number, payload.passcode)
        return {"user_id": user_id, "message": "Registered securely."}
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc))


@app.post("/api/auth/login")
def login(payload: LoginPayload):
    try:
        user = auth.authenticate_user(payload.phone_number, payload.passcode)
        return {"user_id": user["id"], "full_name": user["full_name"], "phone_number": user["phone_number"]}
    except ValueError as exc:
        raise HTTPException(status_code=401, detail=str(exc))


@app.post("/api/screening/predict")
def predict(req: HealthScreeningRequest):
    bmi = req.calculated_bmi()
    if bmi < 12.0 or bmi > 70.0:
        raise HTTPException(status_code=422, detail=f"Calculated BMI ({bmi} kg/m^2) is outside 12.0-70.0.")
    try:
        prob, model_name, _ = ml_predictor.predict_diabetes_risk(
            req.age_years, req.glucose_mg_dl, bmi, req.blood_pressure_mmhg, req.model_type
        )
    except FileNotFoundError as exc:
        raise HTTPException(status_code=503, detail=str(exc))

    category = ml_predictor.categorize_risk(prob)
    processed = result_processor.process_screening_result(
        prob, category, model_name, req.age_years, req.glucose_mg_dl, bmi, req.blood_pressure_mmhg
    )
    if req.save_with_consent:
        database.save_screening_record({
            "user_id": req.user_id,
            "age_years": req.age_years,
            "glucose_mg_dl": req.glucose_mg_dl,
            "bmi": bmi,
            "blood_pressure_mmhg": req.blood_pressure_mmhg,
            "model_name": model_name,
            "risk_category": category,
            "calibrated_probability": round(prob, 4),
            "created_at": int(time.time()),
        })
    return processed


@app.get("/api/screening/history/{user_id}")
def get_history(user_id: int):
    return {"records": database.list_screening_records(user_id)}


@app.delete("/api/account/{user_id}")
def delete_account(user_id: int):
    database.delete_user_and_data(user_id)
    return {"status": "deleted"}
