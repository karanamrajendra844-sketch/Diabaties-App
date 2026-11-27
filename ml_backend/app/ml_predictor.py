"""Machine Learning inference module loading trained Scikit-learn joblib models."""
from pathlib import Path
from typing import Dict, Tuple
import joblib
import pandas as pd

ARTIFACTS_DIR = Path(__file__).resolve().parent.parent / "artifacts"


def predict_diabetes_risk(
    age_years: int,
    glucose_mg_dl: float,
    bmi: float,
    blood_pressure_mmhg: float,
    model_type: str,
) -> Tuple[float, str, bool]:
    model_file = (
        ARTIFACTS_DIR / "random_forest.joblib"
        if model_type == "random_forest"
        else ARTIFACTS_DIR / "logistic_regression.joblib"
    )
    if not model_file.exists():
        raise FileNotFoundError(
            f"Validated ML artifact not found at {model_file}. Run train_models.py first."
        )
    model = joblib.load(model_file)
    frame = pd.DataFrame([{
        "Glucose": glucose_mg_dl,
        "BloodPressure": blood_pressure_mmhg,
        "BMI": bmi,
        "Age": age_years,
    }])
    probability = float(model.predict_proba(frame)[0, 1])
    model_label = "Random Forest Classifier (PIDD-4F)" if model_type == "random_forest" else "Logistic Regression (PIDD-4F)"
    return probability, model_label, True


def categorize_risk(probability: float) -> str:
    if probability < 0.30:
        return "Lower estimated risk"
    if probability < 0.60:
        return "Elevated estimated risk"
    return "Higher estimated risk"
