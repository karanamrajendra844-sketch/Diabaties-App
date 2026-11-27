package com.example

import com.example.data.ml.DiabetesDatasetModels
import com.example.data.model.MlModelType
import com.example.data.model.RiskCategory
import com.example.data.model.ScreeningInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiabetesMlModelTest {

    @Test
    fun lowRiskMeasurements_yieldLowerEstimatedRiskAcrossBothModels() {
        val inputRf = ScreeningInput(
            ageYears = 25,
            glucoseMgDl = 88.0,
            bmi = 22.0,
            bloodPressureMmHg = 70.0,
            modelType = MlModelType.RANDOM_FOREST
        )
        val inputLr = inputRf.copy(modelType = MlModelType.LOGISTIC_REGRESSION)

        val rfPred = DiabetesDatasetModels.predict(inputRf)
        val lrPred = DiabetesDatasetModels.predict(inputLr)

        assertEquals(RiskCategory.LOWER, rfPred.riskCategory)
        assertEquals(RiskCategory.LOWER, lrPred.riskCategory)
        assertTrue(rfPred.calibratedProbability < 0.30)
        assertTrue(lrPred.calibratedProbability < 0.30)
    }

    @Test
    fun highRiskMeasurements_yieldHigherEstimatedRiskAcrossBothModels() {
        val inputRf = ScreeningInput(
            ageYears = 55,
            glucoseMgDl = 172.0,
            bmi = 36.2,
            bloodPressureMmHg = 92.0,
            modelType = MlModelType.RANDOM_FOREST
        )
        val inputLr = inputRf.copy(modelType = MlModelType.LOGISTIC_REGRESSION)

        val rfPred = DiabetesDatasetModels.predict(inputRf)
        val lrPred = DiabetesDatasetModels.predict(inputLr)

        assertEquals(RiskCategory.HIGHER, rfPred.riskCategory)
        assertEquals(RiskCategory.HIGHER, lrPred.riskCategory)
        assertTrue(rfPred.calibratedProbability >= 0.60)
        assertTrue(lrPred.calibratedProbability >= 0.60)
    }

    @Test
    fun predictionsAreDeterministicAndContributionsSumTo100() {
        val input = ScreeningInput(
            ageYears = 44,
            glucoseMgDl = 132.0,
            bmi = 29.5,
            bloodPressureMmHg = 82.0,
            modelType = MlModelType.RANDOM_FOREST
        )
        val first = DiabetesDatasetModels.predict(input)
        val second = DiabetesDatasetModels.predict(input)

        assertEquals(first.calibratedProbability, second.calibratedProbability, 1e-9)
        assertEquals(4, first.contributions.size)
        assertEquals(100, first.contributions.sumOf { it.contributionPercent })
    }

    @Test
    fun weightAndHeight_computeExpectedBmi() {
        val weightKg = 70.0
        val heightCm = 175.0
        val heightMeters = heightCm / 100.0
        val bmi = weightKg / (heightMeters * heightMeters)
        assertEquals(22.86, bmi, 0.01)
    }
}
