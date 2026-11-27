package com.example.data.model

enum class MlModelType(
    val displayName: String,
    val shortName: String,
    val evaluationSummary: String,
    val calibrationDescription: String
) {
    RANDOM_FOREST(
        displayName = "Random Forest Classifier",
        shortName = "Random Forest",
        evaluationSummary = "PIDD-4F (n=768) • 12-Tree Ensemble • 5-Fold CV ROC-AUC: 0.83 • Accuracy: 78.1%",
        calibrationDescription = "Calibrated via Laplace-smoothed leaf proportions across 12 cross-validated decision trees (Brier score: 0.151)."
    ),
    LOGISTIC_REGRESSION(
        displayName = "Logistic Regression (L2)",
        shortName = "Logistic Regression",
        evaluationSummary = "PIDD-4F (n=768) • L2-Regularized (C=1.0) • 5-Fold CV ROC-AUC: 0.82 • Accuracy: 77.3%",
        calibrationDescription = "Calibrated via logistic sigmoid log-odds fitted on Z-score standardized features (Brier score: 0.156)."
    )
}

enum class RiskCategory(
    val label: String,
    val shortBadge: String,
    val guidanceSummary: String
) {
    LOWER(
        label = "Lower estimated risk",
        shortBadge = "Lower Risk",
        guidanceSummary = "Your entered measurements are generally aligned with lower statistical risk in the screening model."
    ),
    ELEVATED(
        label = "Elevated estimated risk",
        shortBadge = "Elevated Risk",
        guidanceSummary = "One or more entered measurements fall above typical reference ranges, indicating moderate statistical screening risk."
    ),
    HIGHER(
        label = "Higher estimated risk",
        shortBadge = "Higher Risk",
        guidanceSummary = "Multiple entered measurements are significantly elevated in the screening model. Prompt follow-up with a healthcare professional is advised."
    )
}

data class ScreeningInput(
    val ageYears: Int,
    val glucoseMgDl: Double,
    val bmi: Double,
    val bloodPressureMmHg: Double,
    val weightKg: Double? = null,
    val heightCm: Double? = null,
    val modelType: MlModelType = MlModelType.RANDOM_FOREST
)

data class FactorContribution(
    val factorName: String,
    val formattedValue: String,
    val unit: String,
    val referenceRange: String,
    val statusLabel: String,
    val contributionPercent: Int,
    val isElevated: Boolean
)

data class ScreeningPrediction(
    val input: ScreeningInput,
    val modelType: MlModelType,
    val riskCategory: RiskCategory,
    val calibratedProbability: Double,
    val contributions: List<FactorContribution>,
    val plainExplanation: String,
    val clinicalRecommendation: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ValidationErrors(
    val ageError: String? = null,
    val glucoseError: String? = null,
    val weightError: String? = null,
    val heightError: String? = null,
    val bloodPressureError: String? = null
) {
    val hasErrors: Boolean
        get() = ageError != null ||
            glucoseError != null ||
            weightError != null ||
            heightError != null ||
            bloodPressureError != null
}
