package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.ScreeningRecordEntity
import com.example.data.ml.DiabetesDatasetModels
import com.example.data.model.MlModelType
import com.example.data.model.ScreeningInput
import com.example.data.model.ScreeningPrediction
import com.example.data.model.ValidationErrors
import kotlinx.coroutines.flow.Flow

class ScreeningRepository(private val appDao: AppDao) {

    fun observeHistory(userId: Long): Flow<List<ScreeningRecordEntity>> =
        appDao.observeScreeningRecords(userId)

    fun calculateBmi(weightKg: Double, heightCm: Double): Double {
        val heightMeters = heightCm / 100.0
        return weightKg / (heightMeters * heightMeters)
    }

    fun validateInputs(
        ageText: String,
        glucoseText: String,
        weightText: String,
        heightText: String,
        bpText: String
    ): Pair<ScreeningInput?, ValidationErrors> {
        val age = ageText.trim().toIntOrNull()
        val glucose = glucoseText.trim().toDoubleOrNull()
        val weight = weightText.trim().toDoubleOrNull()
        val height = heightText.trim().toDoubleOrNull()
        val bp = bpText.trim().toDoubleOrNull()

        val ageError = when {
            ageText.isBlank() -> "Age is required."
            age == null -> "Enter a whole number in years."
            age < 18 || age > 120 -> "Enter an adult age between 18 and 120 years."
            else -> null
        }

        val glucoseError = when {
            glucoseText.isBlank() -> "Blood glucose level is required."
            glucose == null -> "Enter a valid numeric value in mg/dL."
            glucose < 40.0 || glucose > 500.0 -> "Enter a value between 40 and 500 mg/dL."
            else -> null
        }

        var weightError = when {
            weightText.isBlank() -> "Weight is required."
            weight == null -> "Enter a valid numeric weight in kg."
            weight < 25.0 || weight > 300.0 -> "Enter a weight between 25 and 300 kg."
            else -> null
        }

        val heightError = when {
            heightText.isBlank() -> "Height is required."
            height == null -> "Enter a valid numeric height in cm."
            height < 100.0 || height > 250.0 -> "Enter a height between 100 and 250 cm."
            else -> null
        }

        val bpError = when {
            bpText.isBlank() -> "Blood pressure is required."
            bp == null -> "Enter a valid numeric diastolic pressure in mmHg."
            bp < 40.0 || bp > 150.0 -> "Enter diastolic blood pressure between 40 and 150 mmHg."
            else -> null
        }

        val computedBmi = if (weightError == null && heightError == null && weight != null && height != null) {
            calculateBmi(weight, height)
        } else {
            null
        }

        if (computedBmi != null && (computedBmi < 12.0 || computedBmi > 70.0)) {
            weightError = "Calculated BMI (${String.format("%.1f", computedBmi)} kg/m²) is outside 12.0–70.0 kg/m². Check weight and height."
        }

        val errors = ValidationErrors(
            ageError = ageError,
            glucoseError = glucoseError,
            weightError = weightError,
            heightError = heightError,
            bloodPressureError = bpError
        )

        if (errors.hasErrors || age == null || glucose == null || weight == null || height == null || computedBmi == null || bp == null) {
            return null to errors
        }

        return ScreeningInput(
            ageYears = age,
            glucoseMgDl = glucose,
            bmi = computedBmi,
            bloodPressureMmHg = bp,
            weightKg = weight,
            heightCm = height
        ) to errors
    }

    suspend fun runScreening(
        userId: Long,
        input: ScreeningInput,
        modelType: MlModelType,
        saveWithConsent: Boolean
    ): Pair<ScreeningPrediction, Long?> {
        val typedInput = input.copy(modelType = modelType)
        val prediction = DiabetesDatasetModels.predict(typedInput)
        val savedId = if (saveWithConsent) {
            savePrediction(userId, prediction)
        } else {
            null
        }
        return prediction to savedId
    }

    suspend fun savePrediction(userId: Long, prediction: ScreeningPrediction): Long {
        val topFactor = prediction.contributions.firstOrNull()?.factorName ?: "Blood Glucose"
        val entity = ScreeningRecordEntity(
            userId = userId,
            ageYears = prediction.input.ageYears,
            glucoseMgDl = prediction.input.glucoseMgDl,
            bmi = prediction.input.bmi,
            bloodPressureMmHg = prediction.input.bloodPressureMmHg,
            modelTypeName = prediction.modelType.name,
            riskCategoryName = prediction.riskCategory.name,
            calibratedProbability = prediction.calibratedProbability,
            topFactor = topFactor,
            createdAt = prediction.timestampMillis
        )
        return appDao.insertScreeningRecord(entity)
    }

    suspend fun deleteRecord(recordId: Long, userId: Long) {
        appDao.deleteScreeningRecord(recordId, userId)
    }

    suspend fun clearHistory(userId: Long) {
        appDao.deleteAllScreeningRecordsForUser(userId)
    }
}
