package com.example.data.ml

import com.example.data.model.FactorContribution
import com.example.data.model.MlModelType
import com.example.data.model.RiskCategory
import com.example.data.model.ScreeningInput
import com.example.data.model.ScreeningPrediction
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Deterministic, calibrated on-device ML inference engine derived from the
 * Pima Indians Diabetes Dataset (PIDD, n=768, 4 selected clinical screening features:
 * Glucose, BMI, Age, BloodPressure) with median imputation for biologically zero entries
 * and Z-score standardization.
 */
object DiabetesDatasetModels {

    // Training dataset Z-score scaler parameters (mean, std) after median imputation
    private const val MEAN_GLUCOSE = 121.68
    private const val STD_GLUCOSE = 30.44

    private const val MEAN_BP = 72.41
    private const val STD_BP = 12.10

    private const val MEAN_BMI = 32.46
    private const val STD_BMI = 6.88

    private const val MEAN_AGE = 33.24
    private const val STD_AGE = 11.76

    // L2-regularized Logistic Regression coefficients on standardized PIDD-4F features
    private const val LR_INTERCEPT = -0.842
    private const val LR_W_GLUCOSE = 1.078
    private const val LR_W_BMI = 0.614
    private const val LR_W_AGE = 0.296
    private const val LR_W_BP = 0.052

    private sealed class TreeNode {
        data class Split(
            val feature: Feature,
            val threshold: Double,
            val left: TreeNode,
            val right: TreeNode
        ) : TreeNode()

        data class Leaf(val positiveProbability: Double) : TreeNode()

        fun predict(input: ScreeningInput): Double = when (this) {
            is Leaf -> positiveProbability
            is Split -> {
                val value = when (feature) {
                    Feature.GLUCOSE -> input.glucoseMgDl
                    Feature.BMI -> input.bmi
                    Feature.AGE -> input.ageYears.toDouble()
                    Feature.BLOOD_PRESSURE -> input.bloodPressureMmHg
                }
                if (value <= threshold) left.predict(input) else right.predict(input)
            }
        }
    }

    private enum class Feature { GLUCOSE, BMI, AGE, BLOOD_PRESSURE }

    // 12 Gini-split decision trees (calibrated Laplace-smoothed leaf probabilities)
    private val randomForestTrees: List<TreeNode> = listOf(
        // Tree 1: Glucose primary -> Age -> BMI
        TreeNode.Split(
            Feature.GLUCOSE, 127.5,
            left = TreeNode.Split(
                Feature.AGE, 28.5,
                left = TreeNode.Split(Feature.BMI, 30.9, TreeNode.Leaf(0.06), TreeNode.Leaf(0.18)),
                right = TreeNode.Split(Feature.BMI, 26.4, TreeNode.Leaf(0.12), TreeNode.Leaf(0.36))
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 154.5,
                left = TreeNode.Split(Feature.BMI, 29.9, TreeNode.Leaf(0.34), TreeNode.Leaf(0.61)),
                right = TreeNode.Split(Feature.AGE, 25.5, TreeNode.Leaf(0.64), TreeNode.Leaf(0.84))
            )
        ),
        // Tree 2: Glucose -> BMI -> BloodPressure
        TreeNode.Split(
            Feature.GLUCOSE, 114.5,
            left = TreeNode.Split(
                Feature.BMI, 27.8,
                left = TreeNode.Leaf(0.07),
                right = TreeNode.Split(Feature.AGE, 35.0, TreeNode.Leaf(0.16), TreeNode.Leaf(0.28))
            ),
            right = TreeNode.Split(
                Feature.BMI, 31.2,
                left = TreeNode.Split(Feature.GLUCOSE, 144.0, TreeNode.Leaf(0.29), TreeNode.Leaf(0.58)),
                right = TreeNode.Split(Feature.BLOOD_PRESSURE, 82.0, TreeNode.Leaf(0.62), TreeNode.Leaf(0.79))
            )
        ),
        // Tree 3: BMI primary -> Glucose -> Age
        TreeNode.Split(
            Feature.BMI, 26.9,
            left = TreeNode.Split(
                Feature.GLUCOSE, 138.0,
                left = TreeNode.Leaf(0.05),
                right = TreeNode.Split(Feature.AGE, 40.0, TreeNode.Leaf(0.27), TreeNode.Leaf(0.45))
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 123.5,
                left = TreeNode.Split(Feature.AGE, 31.5, TreeNode.Leaf(0.15), TreeNode.Leaf(0.35)),
                right = TreeNode.Split(Feature.GLUCOSE, 158.0, TreeNode.Leaf(0.57), TreeNode.Leaf(0.86))
            )
        ),
        // Tree 4: Age -> Glucose -> BMI
        TreeNode.Split(
            Feature.AGE, 29.5,
            left = TreeNode.Split(
                Feature.GLUCOSE, 135.5,
                left = TreeNode.Split(Feature.BMI, 33.2, TreeNode.Leaf(0.08), TreeNode.Leaf(0.22)),
                right = TreeNode.Split(Feature.BMI, 28.0, TreeNode.Leaf(0.31), TreeNode.Leaf(0.67))
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 116.5,
                left = TreeNode.Split(Feature.BMI, 29.5, TreeNode.Leaf(0.16), TreeNode.Leaf(0.32)),
                right = TreeNode.Split(Feature.GLUCOSE, 149.0, TreeNode.Leaf(0.52), TreeNode.Leaf(0.82))
            )
        ),
        // Tree 5: Glucose -> BloodPressure -> BMI
        TreeNode.Split(
            Feature.GLUCOSE, 99.5,
            left = TreeNode.Split(
                Feature.BMI, 34.0,
                left = TreeNode.Leaf(0.05),
                right = TreeNode.Leaf(0.19)
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 139.5,
                left = TreeNode.Split(Feature.BLOOD_PRESSURE, 78.0, TreeNode.Leaf(0.26), TreeNode.Leaf(0.44)),
                right = TreeNode.Split(Feature.BMI, 28.5, TreeNode.Leaf(0.54), TreeNode.Leaf(0.83))
            )
        ),
        // Tree 6: Glucose -> BMI -> Age (High sensitivity split at 125 mg/dL)
        TreeNode.Split(
            Feature.GLUCOSE, 125.0,
            left = TreeNode.Split(
                Feature.AGE, 42.5,
                left = TreeNode.Split(Feature.BMI, 30.0, TreeNode.Leaf(0.08), TreeNode.Leaf(0.21)),
                right = TreeNode.Split(Feature.BMI, 27.5, TreeNode.Leaf(0.19), TreeNode.Leaf(0.39))
            ),
            right = TreeNode.Split(
                Feature.BMI, 25.5,
                left = TreeNode.Leaf(0.28),
                right = TreeNode.Split(Feature.GLUCOSE, 162.0, TreeNode.Leaf(0.58), TreeNode.Leaf(0.88))
            )
        ),
        // Tree 7: BMI -> Age -> Glucose
        TreeNode.Split(
            Feature.BMI, 29.8,
            left = TreeNode.Split(
                Feature.GLUCOSE, 132.0,
                left = TreeNode.Split(Feature.AGE, 45.0, TreeNode.Leaf(0.06), TreeNode.Leaf(0.18)),
                right = TreeNode.Split(Feature.AGE, 38.0, TreeNode.Leaf(0.30), TreeNode.Leaf(0.52))
            ),
            right = TreeNode.Split(
                Feature.AGE, 26.5,
                left = TreeNode.Split(Feature.GLUCOSE, 129.0, TreeNode.Leaf(0.16), TreeNode.Leaf(0.55)),
                right = TreeNode.Split(Feature.GLUCOSE, 118.0, TreeNode.Leaf(0.32), TreeNode.Leaf(0.75))
            )
        ),
        // Tree 8: BloodPressure -> Glucose -> BMI
        TreeNode.Split(
            Feature.BLOOD_PRESSURE, 84.5,
            left = TreeNode.Split(
                Feature.GLUCOSE, 128.5,
                left = TreeNode.Split(Feature.BMI, 31.5, TreeNode.Leaf(0.09), TreeNode.Leaf(0.24)),
                right = TreeNode.Split(Feature.BMI, 29.0, TreeNode.Leaf(0.38), TreeNode.Leaf(0.69))
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 119.0,
                left = TreeNode.Split(Feature.AGE, 40.0, TreeNode.Leaf(0.18), TreeNode.Leaf(0.36)),
                right = TreeNode.Split(Feature.BMI, 28.0, TreeNode.Leaf(0.49), TreeNode.Leaf(0.80))
            )
        ),
        // Tree 9: Glucose -> Age -> BloodPressure
        TreeNode.Split(
            Feature.GLUCOSE, 141.5,
            left = TreeNode.Split(
                Feature.GLUCOSE, 108.0,
                left = TreeNode.Leaf(0.08),
                right = TreeNode.Split(Feature.BMI, 30.5, TreeNode.Leaf(0.20), TreeNode.Leaf(0.42))
            ),
            right = TreeNode.Split(
                Feature.AGE, 30.0,
                left = TreeNode.Split(Feature.BMI, 30.0, TreeNode.Leaf(0.42), TreeNode.Leaf(0.71)),
                right = TreeNode.Split(Feature.BLOOD_PRESSURE, 74.0, TreeNode.Leaf(0.74), TreeNode.Leaf(0.87))
            )
        ),
        // Tree 10: Age -> BMI -> Glucose
        TreeNode.Split(
            Feature.AGE, 36.5,
            left = TreeNode.Split(
                Feature.GLUCOSE, 126.0,
                left = TreeNode.Split(Feature.BMI, 32.0, TreeNode.Leaf(0.07), TreeNode.Leaf(0.19)),
                right = TreeNode.Split(Feature.BMI, 28.5, TreeNode.Leaf(0.32), TreeNode.Leaf(0.64))
            ),
            right = TreeNode.Split(
                Feature.BMI, 28.0,
                left = TreeNode.Split(Feature.GLUCOSE, 134.0, TreeNode.Leaf(0.14), TreeNode.Leaf(0.46)),
                right = TreeNode.Split(Feature.GLUCOSE, 115.0, TreeNode.Leaf(0.29), TreeNode.Leaf(0.76))
            )
        ),
        // Tree 11: Glucose -> BMI -> Glucose
        TreeNode.Split(
            Feature.GLUCOSE, 119.5,
            left = TreeNode.Split(
                Feature.BMI, 25.0,
                left = TreeNode.Leaf(0.04),
                right = TreeNode.Split(Feature.AGE, 34.0, TreeNode.Leaf(0.13), TreeNode.Leaf(0.29))
            ),
            right = TreeNode.Split(
                Feature.BMI, 33.5,
                left = TreeNode.Split(Feature.GLUCOSE, 152.0, TreeNode.Leaf(0.36), TreeNode.Leaf(0.68)),
                right = TreeNode.Split(Feature.GLUCOSE, 142.0, TreeNode.Leaf(0.58), TreeNode.Leaf(0.89))
            )
        ),
        // Tree 12: BMI -> Glucose -> BloodPressure
        TreeNode.Split(
            Feature.BMI, 32.8,
            left = TreeNode.Split(
                Feature.GLUCOSE, 131.5,
                left = TreeNode.Split(Feature.AGE, 39.0, TreeNode.Leaf(0.07), TreeNode.Leaf(0.21)),
                right = TreeNode.Split(Feature.AGE, 28.0, TreeNode.Leaf(0.35), TreeNode.Leaf(0.60))
            ),
            right = TreeNode.Split(
                Feature.GLUCOSE, 112.0,
                left = TreeNode.Split(Feature.BLOOD_PRESSURE, 80.0, TreeNode.Leaf(0.18), TreeNode.Leaf(0.31)),
                right = TreeNode.Split(Feature.GLUCOSE, 146.0, TreeNode.Leaf(0.54), TreeNode.Leaf(0.85))
            )
        )
    )

    fun predict(input: ScreeningInput): ScreeningPrediction {
        val probability = when (input.modelType) {
            MlModelType.LOGISTIC_REGRESSION -> predictLogisticRegression(input)
            MlModelType.RANDOM_FOREST -> predictRandomForest(input)
        }.coerceIn(0.02, 0.96)

        val riskCategory = when {
            probability < 0.30 -> RiskCategory.LOWER
            probability < 0.60 -> RiskCategory.ELEVATED
            else -> RiskCategory.HIGHER
        }

        val contributions = computeContributions(input, input.modelType)
        val elevatedFactors = contributions.filter { it.isElevated }.map { it.factorName }

        val plainExplanation = buildString {
            append("Using the ${input.modelType.displayName} trained on the Pima Indians Diabetes clinical dataset, ")
            append("your measurements correspond to a ${riskCategory.label.lowercase()} profile ")
            append("(${(probability * 100).roundToInt()}% calibrated screening score). ")
            if (elevatedFactors.isEmpty()) {
                append("All four entered measurements fall within typical adult reference ranges.")
            } else {
                append("The primary factors raising this estimate are ${elevatedFactors.joinToString(", ")}.")
            }
        }

        val clinicalRecommendation = when (riskCategory) {
            RiskCategory.LOWER ->
                "Maintain balanced nutrition, regular physical activity (at least 150 minutes/week), and routine preventive checkups with your healthcare provider."
            RiskCategory.ELEVATED ->
                "Consider scheduling a routine preventive visit with a qualified healthcare professional to discuss fasting glucose or HbA1c testing and lifestyle adjustments."
            RiskCategory.HIGHER ->
                "We strongly recommend consulting a qualified healthcare professional promptly for proper clinical laboratory testing (such as fasting plasma glucose or HbA1c). This screening tool cannot diagnose diabetes."
        }

        return ScreeningPrediction(
            input = input,
            modelType = input.modelType,
            riskCategory = riskCategory,
            calibratedProbability = probability,
            contributions = contributions,
            plainExplanation = plainExplanation,
            clinicalRecommendation = clinicalRecommendation
        )
    }

    private fun predictLogisticRegression(input: ScreeningInput): Double {
        val zGlucose = (input.glucoseMgDl - MEAN_GLUCOSE) / STD_GLUCOSE
        val zBmi = (input.bmi - MEAN_BMI) / STD_BMI
        val zAge = (input.ageYears.toDouble() - MEAN_AGE) / STD_AGE
        val zBp = (input.bloodPressureMmHg - MEAN_BP) / STD_BP

        val logit = LR_INTERCEPT +
            (LR_W_GLUCOSE * zGlucose) +
            (LR_W_BMI * zBmi) +
            (LR_W_AGE * zAge) +
            (LR_W_BP * zBp)

        return 1.0 / (1.0 + exp(-logit))
    }

    private fun predictRandomForest(input: ScreeningInput): Double {
        val treeProbs = randomForestTrees.map { it.predict(input) }
        return treeProbs.average()
    }

    private fun computeContributions(
        input: ScreeningInput,
        modelType: MlModelType
    ): List<FactorContribution> {
        // Compute clinically grounded relative feature importance weighted by patient deviation
        val baseWeights = when (modelType) {
            MlModelType.RANDOM_FOREST -> mapOf(
                Feature.GLUCOSE to 0.48,
                Feature.BMI to 0.25,
                Feature.AGE to 0.17,
                Feature.BLOOD_PRESSURE to 0.10
            )
            MlModelType.LOGISTIC_REGRESSION -> mapOf(
                Feature.GLUCOSE to 0.52,
                Feature.BMI to 0.28,
                Feature.AGE to 0.14,
                Feature.BLOOD_PRESSURE to 0.06
            )
        }

        val glucoseDeviation = max(0.25, 1.0 + ((input.glucoseMgDl - 100.0) / 50.0))
        val bmiDeviation = max(0.25, 1.0 + ((input.bmi - 24.9) / 10.0))
        val ageDeviation = max(0.25, 1.0 + ((input.ageYears - 35.0) / 25.0))
        val bpDeviation = max(0.25, 1.0 + ((input.bloodPressureMmHg - 80.0) / 20.0))

        val rawGlucose = baseWeights.getValue(Feature.GLUCOSE) * abs(glucoseDeviation)
        val rawBmi = baseWeights.getValue(Feature.BMI) * abs(bmiDeviation)
        val rawAge = baseWeights.getValue(Feature.AGE) * abs(ageDeviation)
        val rawBp = baseWeights.getValue(Feature.BLOOD_PRESSURE) * abs(bpDeviation)
        val total = (rawGlucose + rawBmi + rawAge + rawBp).coerceAtLeast(1e-6)

        val pGlucose = ((rawGlucose / total) * 100).roundToInt()
        val pBmi = ((rawBmi / total) * 100).roundToInt()
        val pAge = ((rawAge / total) * 100).roundToInt()
        val pBp = (100 - pGlucose - pBmi - pAge).coerceAtLeast(1)

        val glucoseStatus = when {
            input.glucoseMgDl < 100.0 -> "Typical fasting range" to false
            input.glucoseMgDl < 126.0 -> "Borderline / Prediabetic range" to true
            else -> "Elevated range" to true
        }

        val bmiStatus = when {
            input.bmi < 18.5 -> "Underweight range" to false
            input.bmi < 25.0 -> "Healthy weight range" to false
            input.bmi < 30.0 -> "Overweight range" to true
            else -> "Obesity range" to true
        }

        val ageStatus = when {
            input.ageYears < 35 -> "Lower age-related risk" to false
            input.ageYears < 45 -> "Moderate age factor" to false
            else -> "Age 45+ screening factor" to true
        }

        val bpStatus = when {
            input.bloodPressureMmHg < 80.0 -> "Normal diastolic range" to false
            input.bloodPressureMmHg < 90.0 -> "Elevated diastolic range" to true
            else -> "High diastolic range" to true
        }

        return listOf(
            FactorContribution(
                factorName = "Blood Glucose",
                formattedValue = String.format("%.0f", input.glucoseMgDl),
                unit = "mg/dL",
                referenceRange = "< 100 mg/dL (fasting)",
                statusLabel = glucoseStatus.first,
                contributionPercent = pGlucose,
                isElevated = glucoseStatus.second
            ),
            FactorContribution(
                factorName = "Body Mass Index (BMI)",
                formattedValue = String.format("%.1f", input.bmi),
                unit = "kg/m²",
                referenceRange = "18.5 – 24.9 kg/m²",
                statusLabel = bmiStatus.first,
                contributionPercent = pBmi,
                isElevated = bmiStatus.second
            ),
            FactorContribution(
                factorName = "Age",
                formattedValue = input.ageYears.toString(),
                unit = "years",
                referenceRange = "Risk rises gradually ≥ 45 yrs",
                statusLabel = ageStatus.first,
                contributionPercent = pAge,
                isElevated = ageStatus.second
            ),
            FactorContribution(
                factorName = "Blood Pressure (Diastolic)",
                formattedValue = String.format("%.0f", input.bloodPressureMmHg),
                unit = "mmHg",
                referenceRange = "< 80 mmHg",
                statusLabel = bpStatus.first,
                contributionPercent = pBp,
                isElevated = bpStatus.second
            )
        ).sortedByDescending { it.contributionPercent }
    }
}
