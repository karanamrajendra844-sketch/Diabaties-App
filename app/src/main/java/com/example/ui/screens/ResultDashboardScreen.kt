package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MlModelType
import com.example.data.model.RiskCategory
import com.example.ui.components.AiInsightCard
import com.example.ui.components.FactorContributionCard
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.RiskGaugeCard
import com.example.ui.components.riskCategoryColors
import com.example.ui.viewmodel.ResultUiState
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ResultDashboardScreen(
    resultState: ResultUiState,
    onSwitchModel: (MlModelType) -> Unit,
    onSaveWithConsent: () -> Unit,
    onStartNewScreening: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val prediction = resultState.prediction
    if (prediction == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "No Active Screening Result",
                    style = MaterialTheme.typography.titleLarge
                )
                Button(onClick = onStartNewScreening) {
                    Text("Run a New Screening")
                }
            }
        }
        return
    }

    val (catFg, catBg) = riskCategoryColors(prediction.riskCategory)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("result_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column {
                        Text(
                            text = "Screening Results Dashboard",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Educational preliminary screening summary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                RiskGaugeCard(
                    probability = prediction.calibratedProbability,
                    riskCategory = prediction.riskCategory,
                    modelName = prediction.modelType.displayName,
                    calibrationNote = prediction.modelType.calibrationDescription
                )
            }

            // Compare ML Model Switcher
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Compare Machine Learning Models",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            MlModelType.entries.forEachIndexed { index, model ->
                                SegmentedButton(
                                    selected = prediction.modelType == model,
                                    onClick = { onSwitchModel(model) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = MlModelType.entries.size
                                    ),
                                    modifier = Modifier.testTag("result_switch_${model.name.lowercase()}")
                                ) {
                                    Text(model.shortName)
                                }
                            }
                        }
                        Text(
                            text = prediction.modelType.evaluationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Input Summary Card (all 4 inputs)
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Entered Health Measurements",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryBox(
                                label = "Age",
                                value = "${prediction.input.ageYears} yrs",
                                modifier = Modifier.weight(1f)
                            )
                            SummaryBox(
                                label = "Glucose",
                                value = "${prediction.input.glucoseMgDl.roundToInt()} mg/dL",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val bmiLabel = if (prediction.input.weightKg != null && prediction.input.heightCm != null) {
                                "${String.format(Locale.US, "%.1f", prediction.input.bmi)} kg/m² (${String.format(Locale.US, "%.1f", prediction.input.weightKg)} kg, ${String.format(Locale.US, "%.0f", prediction.input.heightCm)} cm)"
                            } else {
                                "${String.format(Locale.US, "%.1f", prediction.input.bmi)} kg/m²"
                            }
                            SummaryBox(
                                label = "Calculated BMI",
                                value = bmiLabel,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryBox(
                                label = "Blood Pressure",
                                value = "${prediction.input.bloodPressureMmHg.roundToInt()} mmHg",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Factor Contribution Graph
            item {
                FactorContributionCard(contributions = prediction.contributions)
            }

            // Simple Explanation & Healthcare Recommendation
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "What This Result Means",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = prediction.plainExplanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = catBg.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MedicalServices,
                                    contentDescription = "Clinical guidance",
                                    tint = catFg
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (prediction.riskCategory == RiskCategory.HIGHER) {
                                            "Clinical Follow-Up Recommended"
                                        } else {
                                            "Healthcare Consultation Guidance"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = catFg
                                    )
                                    Text(
                                        text = prediction.clinicalRecommendation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = catFg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Educational Insight Card (Placeholder when Firebase declined)
            item {
                AiInsightCard(
                    insight = resultState.aiInsight,
                    isLoading = resultState.isAiLoading
                )
            }

            // Save to History with Consent OR Saved Badge + New Screening CTA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (resultState.isSavedToHistory) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdded,
                                    contentDescription = "Saved",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Saved to your private on-device screening history.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onSaveWithConsent,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("result_save_consent_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BookmarkBorder,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Consent & Save to History")
                        }
                    }

                    Button(
                        onClick = onStartNewScreening,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("result_new_screening_button")
                    ) {
                        Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Run Another Screening")
                    }
                }
            }

            item {
                MedicalDisclaimerBanner(fullText = true)
            }
        }
    }
}

@Composable
private fun SummaryBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
