package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bloodtype
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MlModelType
import com.example.ui.components.ErrorAlertCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.viewmodel.ScreeningFormState
import java.util.Locale

@Composable
fun ScreeningFormScreen(
    formState: ScreeningFormState,
    onAgeChange: (String) -> Unit,
    onGlucoseChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onBpChange: (String) -> Unit,
    onModelChange: (MlModelType) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onSubmit: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Health Screening Form",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Enter your age, blood glucose, weight, height, and blood pressure. BMI is calculated automatically from weight and height.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ScreeningFieldBlock(
                            value = formState.ageText,
                            onValueChange = onAgeChange,
                            label = "Age",
                            unitSuffix = "years",
                            placeholder = "e.g., 42",
                            explanation = "Adult age in years (18–120). Type 2 diabetes risk rises gradually with age, especially after 45.",
                            errorText = formState.errors.ageError,
                            icon = Icons.Outlined.Cake,
                            keyboardType = KeyboardType.Number,
                            testTag = "screening_age_input"
                        )

                        ScreeningFieldBlock(
                            value = formState.glucoseText,
                            onValueChange = onGlucoseChange,
                            label = "Blood Glucose Level",
                            unitSuffix = "mg/dL",
                            placeholder = "e.g., 112",
                            explanation = "Plasma glucose in mg/dL (40–500). Typical fasting glucose is below 100 mg/dL.",
                            errorText = formState.errors.glucoseError,
                            icon = Icons.Outlined.Bloodtype,
                            keyboardType = KeyboardType.Decimal,
                            testTag = "screening_glucose_input"
                        )

                        ScreeningFieldBlock(
                            value = formState.weightText,
                            onValueChange = onWeightChange,
                            label = "Weight",
                            unitSuffix = "kg",
                            placeholder = "e.g., 72.5",
                            explanation = "Your body weight in kilograms (25–300 kg). Combined with height to calculate BMI.",
                            errorText = formState.errors.weightError,
                            icon = Icons.Outlined.MonitorWeight,
                            keyboardType = KeyboardType.Decimal,
                            testTag = "screening_weight_input"
                        )

                        ScreeningFieldBlock(
                            value = formState.heightText,
                            onValueChange = onHeightChange,
                            label = "Height",
                            unitSuffix = "cm",
                            placeholder = "e.g., 170",
                            explanation = "Your standing height in centimeters (100–250 cm). Combined with weight to calculate BMI.",
                            errorText = formState.errors.heightError,
                            icon = Icons.Outlined.Height,
                            keyboardType = KeyboardType.Decimal,
                            testTag = "screening_height_input"
                        )

                        // Live Calculated BMI Indicator
                        val previewBmi = formState.calculatedBmiPreview
                        val previewLabel = when {
                            previewBmi == null -> "Enter valid weight & height to calculate BMI automatically"
                            previewBmi < 18.5 -> "Underweight range (< 18.5 kg/m²)"
                            previewBmi < 25.0 -> "Healthy weight range (18.5–24.9 kg/m²)"
                            previewBmi < 30.0 -> "Overweight range (25.0–29.9 kg/m²)"
                            else -> "Obesity range (≥ 30.0 kg/m²)"
                        }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("screening_calculated_bmi_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Calculated BMI",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = previewLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    text = if (previewBmi != null) {
                                        "${String.format(Locale.US, "%.1f", previewBmi)} kg/m²"
                                    } else {
                                        "--"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        ScreeningFieldBlock(
                            value = formState.bpText,
                            onValueChange = onBpChange,
                            label = "Blood Pressure (Diastolic)",
                            unitSuffix = "mmHg",
                            placeholder = "e.g., 76",
                            explanation = "Resting diastolic blood pressure in mmHg (40–150). Typical normal diastolic pressure is below 80 mmHg.",
                            errorText = formState.errors.bloodPressureError,
                            icon = Icons.Outlined.MonitorHeart,
                            keyboardType = KeyboardType.Decimal,
                            testTag = "screening_bp_input"
                        )
                    }
                }
            }

            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Analytics,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Select Machine Learning Model",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            MlModelType.entries.forEachIndexed { index, model ->
                                SegmentedButton(
                                    selected = formState.selectedModel == model,
                                    onClick = { onModelChange(model) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = MlModelType.entries.size
                                    ),
                                    modifier = Modifier.testTag("model_selector_${model.name.lowercase()}")
                                ) {
                                    Text(model.shortName)
                                }
                            }
                        }

                        Text(
                            text = formState.selectedModel.evaluationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = formState.saveWithConsent,
                            onCheckedChange = onConsentChange,
                            modifier = Modifier.testTag("screening_consent_checkbox")
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save result to my private device history",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Optional consent. If unchecked, your screening is calculated in memory and not stored.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (formState.submissionError != null) {
                item {
                    ErrorAlertCard(message = formState.submissionError)
                }
            }

            item {
                Button(
                    onClick = onSubmit,
                    enabled = !formState.isSubmitting,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("screening_submit_button")
                ) {
                    if (formState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Text("Analyzing Measurements...", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Text("Calculate Screening Risk", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            item {
                MedicalDisclaimerBanner(fullText = false)
            }
        }
    }
}

@Composable
private fun ScreeningFieldBlock(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unitSuffix: String,
    placeholder: String,
    explanation: String,
    errorText: String?,
    icon: ImageVector,
    keyboardType: KeyboardType,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text("$label ($unitSuffix)") },
            placeholder = { Text(placeholder) },
            suffix = {
                Text(
                    text = unitSuffix,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            leadingIcon = {
                Icon(imageVector = icon, contentDescription = null)
            },
            isError = errorText != null,
            supportingText = {
                Text(
                    text = errorText ?: explanation,
                    color = if (errorText != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
