package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ScreeningRecordEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.ml.DiabetesDatasetModels
import com.example.data.model.MlModelType
import com.example.data.model.ScreeningPrediction
import com.example.data.model.ValidationErrors
import com.example.data.repository.AiInsightRepository
import com.example.data.repository.AiInsightResult
import com.example.data.repository.AuthRepository
import com.example.data.repository.PlaceholderAiInsightRepository
import com.example.data.repository.ScreeningRepository
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val user: UserEntity) : SessionState
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class ScreeningFormState(
    val ageText: String = "",
    val glucoseText: String = "",
    val weightText: String = "",
    val heightText: String = "",
    val bpText: String = "",
    val selectedModel: MlModelType = MlModelType.RANDOM_FOREST,
    val saveWithConsent: Boolean = false,
    val errors: ValidationErrors = ValidationErrors(),
    val isSubmitting: Boolean = false,
    val submissionError: String? = null
) {
    val calculatedBmiPreview: Double?
        get() {
            val weight = weightText.trim().toDoubleOrNull() ?: return null
            val height = heightText.trim().toDoubleOrNull() ?: return null
            if (weight !in 25.0..300.0 || height !in 100.0..250.0) return null
            val heightMeters = height / 100.0
            return (weight / (heightMeters * heightMeters)).takeIf { it in 12.0..70.0 }
        }
}

data class ResultUiState(
    val prediction: ScreeningPrediction? = null,
    val isSavedToHistory: Boolean = false,
    val aiInsight: AiInsightResult? = null,
    val isAiLoading: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferencesRepository = UserPreferencesRepository(application)
    private val authRepository = AuthRepository(database.appDao(), preferencesRepository)
    private val screeningRepository = ScreeningRepository(database.appDao())
    private val aiInsightRepository: AiInsightRepository = PlaceholderAiInsightRepository()

    val themePreference: StateFlow<ThemePreference> = preferencesRepository.themePreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemePreference.SYSTEM)

    val sessionState: StateFlow<SessionState> = authRepository.activeUserId
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(SessionState.Unauthenticated)
            } else {
                authRepository.observeUser(userId).map { user ->
                    if (user == null) SessionState.Unauthenticated else SessionState.Authenticated(user)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState.Loading)

    val screeningHistory: StateFlow<List<ScreeningRecordEntity>> = authRepository.activeUserId
        .flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else screeningRepository.observeHistory(userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _formState = MutableStateFlow(ScreeningFormState())
    val formState: StateFlow<ScreeningFormState> = _formState.asStateFlow()

    private val _resultState = MutableStateFlow(ResultUiState())
    val resultState: StateFlow<ResultUiState> = _resultState.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.defaultSaveConsent.collect { defaultConsent ->
                _formState.update { it.copy(saveWithConsent = defaultConsent) }
            }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferencesRepository.setThemePreference(preference)
        }
    }

    fun clearAuthError() {
        _authUiState.update { it.copy(errorMessage = null) }
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun registerUser(
        fullName: String,
        phone: String,
        passcode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            delay(250)
            val result = authRepository.register(fullName, phone, passcode)
            result.fold(
                onSuccess = {
                    _authUiState.value = AuthUiState(isLoading = false)
                    onSuccess()
                },
                onFailure = { error ->
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = error.message ?: "Registration failed."
                    )
                }
            )
        }
    }

    fun loginUser(
        phone: String,
        passcode: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authUiState.value = AuthUiState(isLoading = true)
            delay(250)
            val result = authRepository.login(phone, passcode)
            result.fold(
                onSuccess = {
                    _authUiState.value = AuthUiState(isLoading = false)
                    onSuccess()
                },
                onFailure = { error ->
                    _authUiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = error.message ?: "Sign in failed."
                    )
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _resultState.value = ResultUiState()
            _formState.value = ScreeningFormState()
        }
    }

    fun deleteAccountAndAllData(userId: Long) {
        viewModelScope.launch {
            authRepository.deleteAccountAndAllData(userId)
            _resultState.value = ResultUiState()
            _formState.value = ScreeningFormState()
            _statusBannerMessage.value = "Your account and all saved screening history have been permanently deleted."
        }
    }

    fun updateAge(value: String) {
        _formState.update { it.copy(ageText = value, errors = it.errors.copy(ageError = null), submissionError = null) }
    }

    fun updateGlucose(value: String) {
        _formState.update { it.copy(glucoseText = value, errors = it.errors.copy(glucoseError = null), submissionError = null) }
    }

    fun updateWeight(value: String) {
        _formState.update { it.copy(weightText = value, errors = it.errors.copy(weightError = null), submissionError = null) }
    }

    fun updateHeight(value: String) {
        _formState.update { it.copy(heightText = value, errors = it.errors.copy(heightError = null, weightError = null), submissionError = null) }
    }

    fun updateBloodPressure(value: String) {
        _formState.update { it.copy(bpText = value, errors = it.errors.copy(bloodPressureError = null), submissionError = null) }
    }

    fun updateSelectedModel(modelType: MlModelType) {
        _formState.update { it.copy(selectedModel = modelType) }
    }

    fun updateSaveWithConsent(consent: Boolean) {
        _formState.update { it.copy(saveWithConsent = consent) }
        viewModelScope.launch {
            preferencesRepository.setDefaultSaveConsent(consent)
        }
    }

    fun submitScreening(userId: Long, onResultReady: () -> Unit) {
        val current = _formState.value
        val (validInput, errors) = screeningRepository.validateInputs(
            ageText = current.ageText,
            glucoseText = current.glucoseText,
            weightText = current.weightText,
            heightText = current.heightText,
            bpText = current.bpText
        )

        if (validInput == null || errors.hasErrors) {
            _formState.update { it.copy(errors = errors, submissionError = "Please review the highlighted health measurements.") }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSubmitting = true, submissionError = null) }
            delay(350)
            val (prediction, savedId) = screeningRepository.runScreening(
                userId = userId,
                input = validInput,
                modelType = current.selectedModel,
                saveWithConsent = current.saveWithConsent
            )
            _formState.update { it.copy(isSubmitting = false) }
            _resultState.value = ResultUiState(
                prediction = prediction,
                isSavedToHistory = savedId != null,
                isAiLoading = true
            )
            onResultReady()
            loadAiEducationalInsight(prediction)
        }
    }

    fun switchResultModel(modelType: MlModelType) {
        val currentPrediction = _resultState.value.prediction ?: return
        if (currentPrediction.modelType == modelType) return

        val updatedInput = currentPrediction.input.copy(modelType = modelType)
        val newPrediction = DiabetesDatasetModels.predict(updatedInput)
        _resultState.update {
            it.copy(
                prediction = newPrediction,
                isAiLoading = true
            )
        }
        viewModelScope.launch {
            loadAiEducationalInsight(newPrediction)
        }
    }

    fun saveCurrentResultWithConsent(userId: Long) {
        val prediction = _resultState.value.prediction ?: return
        if (_resultState.value.isSavedToHistory) return
        viewModelScope.launch {
            screeningRepository.savePrediction(userId, prediction)
            _resultState.update { it.copy(isSavedToHistory = true) }
            _statusBannerMessage.value = "Screening saved to your private on-device history."
        }
    }

    fun openHistoryRecordAsResult(record: ScreeningRecordEntity, onOpen: () -> Unit) {
        val modelType = runCatching { MlModelType.valueOf(record.modelTypeName) }
            .getOrDefault(MlModelType.RANDOM_FOREST)
        val input = com.example.data.model.ScreeningInput(
            ageYears = record.ageYears,
            glucoseMgDl = record.glucoseMgDl,
            bmi = record.bmi,
            bloodPressureMmHg = record.bloodPressureMmHg,
            modelType = modelType
        )
        val prediction = DiabetesDatasetModels.predict(input).copy(timestampMillis = record.createdAt)
        _resultState.value = ResultUiState(
            prediction = prediction,
            isSavedToHistory = true,
            isAiLoading = true
        )
        onOpen()
        viewModelScope.launch {
            loadAiEducationalInsight(prediction)
        }
    }

    fun deleteHistoryRecord(recordId: Long, userId: Long) {
        viewModelScope.launch {
            screeningRepository.deleteRecord(recordId, userId)
        }
    }

    fun clearAllHistory(userId: Long) {
        viewModelScope.launch {
            screeningRepository.clearHistory(userId)
            _statusBannerMessage.value = "All saved screening records cleared."
        }
    }

    private suspend fun loadAiEducationalInsight(prediction: ScreeningPrediction) {
        val insight = aiInsightRepository.generateEducationalInsight(prediction)
        _resultState.update {
            it.copy(
                aiInsight = insight,
                isAiLoading = false
            )
        }
    }
}
