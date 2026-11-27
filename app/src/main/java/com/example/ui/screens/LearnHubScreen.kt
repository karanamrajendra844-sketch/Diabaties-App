package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.MedicalDisclaimerBanner

enum class LearnTab(val title: String) {
    EDUCATION("Diabetes Info"),
    PREVENTION("Prevention"),
    ABOUT_ML("About & ML"),
    PRIVACY("Privacy & Data")
}

@Composable
fun LearnHubScreen(
    selectedTab: LearnTab,
    onSelectTab: (LearnTab) -> Unit,
    onDeleteAccountAndData: () -> Unit
) {
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account & All Data?") },
            text = {
                Text("This permanently erases your account profile, passcode hash, preferences, and all saved screening history from this device. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccountAndData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("Permanently Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                LearnTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { onSelectTab(tab) },
                        text = { Text(tab.title) },
                        modifier = Modifier.testTag("learn_tab_${tab.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    LearnTab.EDUCATION -> {
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.WaterDrop,
                                title = "Understanding Diabetes & Prediabetes",
                                body = "Diabetes occurs when blood glucose (sugar) remains persistently elevated because the body either does not produce enough insulin or cannot effectively use the insulin it produces. Prediabetes means blood glucose levels are higher than normal (e.g., fasting 100–125 mg/dL) but not yet in the diabetes range—making early lifestyle intervention especially effective."
                            )
                        }
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.Info,
                                title = "Why These 4 Screening Measurements Matter",
                                body = "• Blood Glucose (mg/dL): Direct indicator of glycemic regulation.\n• BMI (kg/m²): Excess adiposity is closely linked to insulin resistance.\n• Age (years): Insulin sensitivity and beta-cell function gradually shift with age, especially ≥ 45.\n• Blood Pressure (mmHg): Elevated blood pressure frequently co-occurs with metabolic syndrome and insulin resistance."
                            )
                        }
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.Info,
                                title = "Common Signs Worth Discussing With a Doctor",
                                body = "Increased thirst, frequent urination, unexplained fatigue, blurred vision, slow-healing cuts, or tingling in hands/feet. Note that early type 2 diabetes often has no noticeable symptoms—routine clinical lab testing (HbA1c or fasting plasma glucose) is the only way to diagnose diabetes."
                            )
                        }
                    }

                    LearnTab.PREVENTION -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_prevention_wellness),
                                        contentDescription = "Healthy lifestyle and diabetes prevention",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp),
                                        contentScale = ContentScale.Crop
                                    )
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Evidence-Based Prevention",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Clinical prevention trials show that modest, steady lifestyle habits can significantly lower progression from prediabetes to type 2 diabetes.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.Restaurant,
                                title = "Balanced Nutrition",
                                body = "Fill half your plate with non-starchy vegetables, choose whole grains and legumes for steady fiber, include lean protein, and replace sugar-sweetened drinks with water or unsweetened tea."
                            )
                        }
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.DirectionsRun,
                                title = "Consistent Physical Activity",
                                body = "Aim for 150 minutes of brisk walking, cycling, or swimming each week, plus 2 sessions of light strength training. Even a 15-minute walk after meals helps muscles absorb glucose naturally."
                            )
                        }
                    }

                    LearnTab.ABOUT_ML -> {
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.Science,
                                title = stringResource(R.string.app_full_title),
                                body = "This app provides transparent, educational diabetes risk screening using two calibrated supervised Machine Learning models:\n\n1. Random Forest Classifier (12 Gini-split trees, 5-Fold CV ROC-AUC 0.83, Accuracy 78.1%, Brier 0.151)\n2. Logistic Regression (L2-regularized on Z-score standardized features, 5-Fold CV ROC-AUC 0.82, Accuracy 77.3%, Brier 0.156)\n\nDataset & Preprocessing: Models are fitted on the 4 selected clinical screening features from the Pima Indians Diabetes Dataset (n=768) using median imputation for missing zero entries and stratified cross-validation."
                            )
                        }
                        item {
                            MedicalDisclaimerBanner(fullText = true)
                        }
                    }

                    LearnTab.PRIVACY -> {
                        item {
                            InfoSectionCard(
                                icon = Icons.Outlined.Lock,
                                title = "Privacy Policy & Data Protection",
                                body = "• Minimal Collection: Only Age, Blood Glucose, BMI, and Blood Pressure are collected for screening.\n• Consent-First History: Screening records are saved ONLY when you explicitly opt in.\n• Local Encryption & Hashing: Account passcodes are hashed using PBKDF2-HMAC-SHA256 with per-user random salts—never stored as plain text.\n• Zero Third-Party Sharing: Your health measurements are never sold or shared with advertisers or external third parties."
                            )
                        }
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Delete Account & All Data",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = "You have full control over your information. Tap below to permanently remove your account profile and all saved screening history from this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Button(
                                        onClick = { showDeleteAccountDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("privacy_delete_account_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteForever,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("Delete My Account & Saved Data")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoSectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
