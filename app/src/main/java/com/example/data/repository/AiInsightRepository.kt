package com.example.data.repository

import com.example.data.model.RiskCategory
import com.example.data.model.ScreeningPrediction

data class AiInsightResult(
    val title: String,
    val narrative: String,
    val lifestyleTips: List<String>,
    val isPlaceholder: Boolean,
    val statusNotice: String?
)

interface AiInsightRepository {
    suspend fun generateEducationalInsight(prediction: ScreeningPrediction): AiInsightResult
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Provides clearly labeled educational sample summaries grounded in the
 * patient's actual ML screening results without fabricated diagnoses.
 */
class PlaceholderAiInsightRepository : AiInsightRepository {
    override suspend fun generateEducationalInsight(
        prediction: ScreeningPrediction
    ): AiInsightResult {
        val topFactor = prediction.contributions.firstOrNull()?.factorName ?: "Blood Glucose"
        val riskLabel = prediction.riskCategory.label

        val narrative = when (prediction.riskCategory) {
            RiskCategory.LOWER ->
                "Sample Educational Insight: Your ${prediction.modelType.shortName} screening shows a $riskLabel profile. " +
                    "Keeping blood glucose steady through fiber-rich meals, daily walking, and routine annual checkups helps maintain metabolic wellness."
            RiskCategory.ELEVATED ->
                "Sample Educational Insight: Your ${prediction.modelType.shortName} screening reflects an $riskLabel estimate, " +
                    "with $topFactor carrying the largest statistical weight. Small sustainable habits—such as a 20-minute walk after meals " +
                    "and limiting sugary beverages—can meaningfully support healthier blood sugar levels."
            RiskCategory.HIGHER ->
                "Sample Educational Insight: Your ${prediction.modelType.shortName} screening places the inputs in the $riskLabel tier, " +
                    "driven primarily by $topFactor. Discussing a formal HbA1c or fasting plasma glucose test with a licensed clinician is the safest next step."
        }

        val tips = listOf(
            "Pair complex carbohydrates with lean protein and non-starchy vegetables to smooth post-meal glucose spikes.",
            "Aim for at least 150 minutes of moderate aerobic activity per week plus light resistance training.",
            "Track sleep quality (7–8 hours) and hydration, both of which support healthy insulin sensitivity."
        )

        return AiInsightResult(
            title = "AI Educational Insight (Sample Preview)",
            narrative = narrative,
            lifestyleTips = tips,
            isPlaceholder = true,
            statusNotice = "AI narrative insights currently display sample educational guidance because Firebase AI Logic is not enabled. Connect Firebase AI Logic to unlock live Gemini-powered personalization."
        )
    }
}
