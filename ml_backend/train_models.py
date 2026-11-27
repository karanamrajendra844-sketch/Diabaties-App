"""
Training & Evaluation Pipeline for Diabetes Risk Screening Assistant
Dataset: Pima Indians Diabetes Dataset (768 rows, 4 selected screening features:
Glucose, BloodPressure, BMI, Age)
Models: Logistic Regression (L2) and Random Forest Classifier (calibrated)
"""
from pathlib import Path
import json
import joblib
import numpy as np
import pandas as pd
from sklearn.calibration import CalibratedClassifierCV
from sklearn.ensemble import RandomForestClassifier
from sklearn.impute import SimpleImputer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, brier_score_loss, roc_auc_score
from sklearn.model_selection import StratifiedKFold, cross_val_score, train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

FEATURES = ["Glucose", "BloodPressure", "BMI", "Age"]
TARGET = "Outcome"
ZERO_AS_MISSING = ["Glucose", "BloodPressure", "BMI"]


def train_and_evaluate(csv_path: str = "data/diabetes.csv", output_dir: str = "artifacts") -> None:
    df = pd.read_csv(csv_path)
    missing_cols = [col for col in FEATURES + [TARGET] if col not in df.columns]
    if missing_cols:
        raise ValueError(f"Dataset missing required columns: {missing_cols}")

    X = df[FEATURES].copy()
    y = df[TARGET].astype(int)

    # In clinical Pima dataset, 0 in Glucose, BloodPressure, BMI represents missing measurements
    for col in ZERO_AS_MISSING:
        X[col] = X[col].replace(0, np.nan)

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.20, random_state=42, stratify=y
    )

    lr_pipeline = Pipeline([
        ("imputer", SimpleImputer(strategy="median")),
        ("scaler", StandardScaler()),
        ("model", LogisticRegression(C=1.0, max_iter=1000, random_state=42)),
    ])

    rf_base = Pipeline([
        ("imputer", SimpleImputer(strategy="median")),
        ("model", RandomForestClassifier(
            n_estimators=200, max_depth=5, min_samples_leaf=8, random_state=42
        )),
    ])
    rf_calibrated = CalibratedClassifierCV(rf_base, method="isotonic", cv=5)

    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
    lr_cv_auc = cross_val_score(lr_pipeline, X_train, y_train, cv=cv, scoring="roc_auc").mean()
    rf_cv_auc = cross_val_score(rf_calibrated, X_train, y_train, cv=cv, scoring="roc_auc").mean()

    lr_pipeline.fit(X_train, y_train)
    rf_calibrated.fit(X_train, y_train)

    lr_probs = lr_pipeline.predict_proba(X_test)[:, 1]
    rf_probs = rf_calibrated.predict_proba(X_test)[:, 1]

    metrics = {
        "logistic_regression": {
            "cv_roc_auc": round(float(lr_cv_auc), 4),
            "test_roc_auc": round(float(roc_auc_score(y_test, lr_probs)), 4),
            "test_accuracy": round(float(accuracy_score(y_test, lr_probs >= 0.5)), 4),
            "brier_score": round(float(brier_score_loss(y_test, lr_probs)), 4),
        },
        "random_forest": {
            "cv_roc_auc": round(float(rf_cv_auc), 4),
            "test_roc_auc": round(float(roc_auc_score(y_test, rf_probs)), 4),
            "test_accuracy": round(float(accuracy_score(y_test, rf_probs >= 0.5)), 4),
            "brier_score": round(float(brier_score_loss(y_test, rf_probs)), 4),
        },
    }

    out = Path(output_dir)
    out.mkdir(parents=True, exist_ok=True)
    joblib.dump(lr_pipeline, out / "logistic_regression.joblib")
    joblib.dump(rf_calibrated, out / "random_forest.joblib")
    (out / "metrics.json").write_text(json.dumps(metrics, indent=2))
    print("Training complete. Evaluation metrics:", json.dumps(metrics, indent=2))


if __name__ == "__main__":
    train_and_evaluate()
