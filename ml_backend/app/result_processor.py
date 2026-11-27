"""Result formatting and educational recommendation processor."""
from typing import Any, Dict, List


def process_screening_result(
    probability: float,
    risk_category: str,
    model_name: str,
    age_years: int,
    glucose_mg_dl: float,
    bmi: float,
    blood_pressure_mmhg: float,
) -> Dict[str, Any]:
    factors: List[Dict[str, Any]] = [
        {"factor": "Blood Glucose", "value": glucose_mg_dl, "unit": "mg/dL", "elevated": glucose_mg_dl >= 100.0},
        {"factor": "BMI", "value": bmi, "unit": "kg/m^2", "elevated": bmi >= 25.0},
        {"factor": "Age", "value": age_years, "unit": "years", "elevated": age_years >= 45},
        {"factor": "Blood Pressure", "value": blood_pressure_mmhg, "unit": "mmHg", "elevated": blood_pressure_mmhg >= 80.0},
    ]
    recommendation = (
        "Consult a qualified healthcare professional promptly for clinical lab testing (HbA1c or fasting glucose)."
        if risk_category == "Higher estimated risk"
        else "Maintain healthy lifestyle habits and discuss routine preventive screenings with a healthcare professional."
    )
    return {
        "disclaimer": "Educational and preliminary screening only. Not a medical diagnosis.",
        "risk_category": risk_category,
        "calibrated_probability": round(probability, 4),
        "model_name": model_name,
        "factors": factors,
        "recommendation": recommendation,
    }
