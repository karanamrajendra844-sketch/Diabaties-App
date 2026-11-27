package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.UserEntity
import com.example.ui.screens.AccountBottomSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnHubScreen
import com.example.ui.screens.LearnTab
import com.example.ui.screens.ResultDashboardScreen
import com.example.ui.screens.ScreeningFormScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DiabetesScreenTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SessionState

object AppRoutes {
    const val HOME = "home"
    const val SCREEN = "screen"
    const val HISTORY = "history"
    const val LEARN = "learn"
    const val RESULT = "result"
}

private enum class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    SCREEN(AppRoutes.SCREEN, "Screen", Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    HISTORY(AppRoutes.HISTORY, "History", Icons.Filled.History, Icons.Outlined.History),
    LEARN(AppRoutes.LEARN, "Learn", Icons.Filled.MenuBook, Icons.Outlined.MenuBook)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
            val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
            val statusMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

            DiabetesScreenTheme(themePreference = themePreference) {
                DiabetesScreeningRoot(
                    viewModel = viewModel,
                    sessionState = sessionState,
                    themePreference = themePreference,
                    statusMessage = statusMessage
                )
            }
        }
    }
}

@Composable
private fun DiabetesScreeningRoot(
    viewModel: MainViewModel,
    sessionState: SessionState,
    themePreference: ThemePreference,
    statusMessage: String?
) {
    val authUiState by viewModel.authUiState.collectAsStateWithLifecycle()
    var unauthStep by rememberSaveable { mutableStateOf("welcome") } // "welcome", "login", "register"

    when (sessionState) {
        SessionState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        SessionState.Unauthenticated -> {
            when (unauthStep) {
                "login", "register" -> {
                    AuthScreen(
                        initialRegisterMode = unauthStep == "register",
                        authUiState = authUiState,
                        onRegister = { name, phone, passcode ->
                            viewModel.registerUser(name, phone, passcode) {
                                unauthStep = "welcome"
                            }
                        },
                        onLogin = { phone, passcode ->
                            viewModel.loginUser(phone, passcode) {
                                unauthStep = "welcome"
                            }
                        },
                        onClearError = viewModel::clearAuthError,
                        onBack = {
                            viewModel.clearAuthError()
                            unauthStep = "welcome"
                        }
                    )
                }

                else -> {
                    WelcomeScreen(
                        onCreateAccount = {
                            viewModel.clearAuthError()
                            unauthStep = "register"
                        },
                        onSignIn = {
                            viewModel.clearAuthError()
                            unauthStep = "login"
                        }
                    )
                }
            }
        }

        is SessionState.Authenticated -> {
            AuthenticatedShell(
                user = sessionState.user,
                viewModel = viewModel,
                themePreference = themePreference,
                statusMessage = statusMessage
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    user: UserEntity,
    viewModel: MainViewModel,
    themePreference: ThemePreference,
    statusMessage: String?
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME

    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val resultState by viewModel.resultState.collectAsStateWithLifecycle()
    val history by viewModel.screeningHistory.collectAsStateWithLifecycle()

    var selectedLearnTab by rememberSaveable { mutableStateOf(LearnTab.EDUCATION) }
    var showAccountSheet by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            snackbarHostState.showSnackbar(statusMessage)
            viewModel.clearStatusBanner()
        }
    }

    if (showAccountSheet) {
        AccountBottomSheet(
            user = user,
            themePreference = themePreference,
            onSelectTheme = viewModel::setThemePreference,
            onLogout = viewModel::logout,
            onDeleteAccount = { viewModel.deleteAccountAndAllData(user.id) },
            onDismiss = { showAccountSheet = false }
        )
    }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_full_title),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    actions = {
                        IconButton(
                            onClick = {
                                val nextTheme = when (themePreference) {
                                    ThemePreference.DARK -> ThemePreference.LIGHT
                                    else -> ThemePreference.DARK
                                }
                                viewModel.setThemePreference(nextTheme)
                            },
                            modifier = Modifier.testTag("topbar_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (themePreference == ThemePreference.DARK) {
                                    Icons.Outlined.LightMode
                                } else {
                                    Icons.Outlined.DarkMode
                                },
                                contentDescription = "Toggle light or dark theme"
                            )
                        }
                        IconButton(
                            onClick = { showAccountSheet = true },
                            modifier = Modifier.testTag("topbar_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = "Account and settings"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && currentRoute != AppRoutes.RESULT) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopNavItem.entries.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && currentRoute != AppRoutes.RESULT) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopNavItem.entries.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            user = user,
                            history = history,
                            onStartScreening = { navigateTab(AppRoutes.SCREEN) },
                            onOpenHistory = { navigateTab(AppRoutes.HISTORY) },
                            onOpenEducation = {
                                selectedLearnTab = LearnTab.EDUCATION
                                navigateTab(AppRoutes.LEARN)
                            },
                            onOpenPrevention = {
                                selectedLearnTab = LearnTab.PREVENTION
                                navigateTab(AppRoutes.LEARN)
                            },
                            onOpenPrivacy = {
                                selectedLearnTab = LearnTab.PRIVACY
                                navigateTab(AppRoutes.LEARN)
                            },
                            onOpenRecord = { record ->
                                viewModel.openHistoryRecordAsResult(record) {
                                    navController.navigate(AppRoutes.RESULT)
                                }
                            }
                        )
                    }

                    composable(AppRoutes.SCREEN) {
                        ScreeningFormScreen(
                            formState = formState,
                            onAgeChange = viewModel::updateAge,
                            onGlucoseChange = viewModel::updateGlucose,
                            onWeightChange = viewModel::updateWeight,
                            onHeightChange = viewModel::updateHeight,
                            onBpChange = viewModel::updateBloodPressure,
                            onModelChange = viewModel::updateSelectedModel,
                            onConsentChange = viewModel::updateSaveWithConsent,
                            onSubmit = {
                                viewModel.submitScreening(user.id) {
                                    navController.navigate(AppRoutes.RESULT)
                                }
                            }
                        )
                    }

                    composable(AppRoutes.HISTORY) {
                        HistoryScreen(
                            records = history,
                            onOpenRecord = { record ->
                                viewModel.openHistoryRecordAsResult(record) {
                                    navController.navigate(AppRoutes.RESULT)
                                }
                            },
                            onDeleteRecord = { recordId ->
                                viewModel.deleteHistoryRecord(recordId, user.id)
                            },
                            onClearAll = { viewModel.clearAllHistory(user.id) },
                            onStartScreening = { navigateTab(AppRoutes.SCREEN) }
                        )
                    }

                    composable(AppRoutes.LEARN) {
                        LearnHubScreen(
                            selectedTab = selectedLearnTab,
                            onSelectTab = { selectedLearnTab = it },
                            onDeleteAccountAndData = { viewModel.deleteAccountAndAllData(user.id) }
                        )
                    }

                    composable(AppRoutes.RESULT) {
                        ResultDashboardScreen(
                            resultState = resultState,
                            onSwitchModel = viewModel::switchResultModel,
                            onSaveWithConsent = { viewModel.saveCurrentResultWithConsent(user.id) },
                            onStartNewScreening = {
                                navController.popBackStack()
                                navigateTab(AppRoutes.SCREEN)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
