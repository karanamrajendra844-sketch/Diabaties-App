"""Strict 4-feature health input validation module."""
from typing import Literal
from pydantic import BaseModel, Field


class HealthScreeningRequest(BaseModel):
    user_id: int
    age_years: int = Field(..., ge=18, le=120, description="Age in years")
    glucose_mg_dl: float = Field(..., ge=40.0, le=500.0, description="Blood glucose in mg/dL")
    weight_kg: float = Field(..., ge=25.0, le=300.0, description="Weight in kg")
    height_cm: float = Field(..., ge=100.0, le=250.0, description="Height in cm")
    blood_pressure_mmhg: float = Field(..., ge=40.0, le=150.0, description="Diastolic blood pressure in mmHg")
    model_type: Literal["random_forest", "logistic_regression"] = "random_forest"
    save_with_consent: bool = False

    def calculated_bmi(self) -> float:
        height_m = self.height_cm / 100.0
        return round(self.weight_kg / (height_m * height_m), 2)
