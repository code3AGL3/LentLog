package com.lentlog.app.ui.navigation

import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.data.repository.AppContainer
import com.lentlog.app.ui.changelog.ChangelogEntry
import com.lentlog.app.ui.changelog.ChangelogScreen
import com.lentlog.app.ui.detail.PersonLedgerScreen
import com.lentlog.app.ui.detail.PersonLedgerViewModel
import com.lentlog.app.ui.home.HomeScreen
import com.lentlog.app.ui.home.HomeViewModel
import com.lentlog.app.ui.settings.SettingsScreen
import com.lentlog.app.ui.settings.SettingsViewModel
import com.lentlog.app.ui.setup.SetupScreen
import com.lentlog.app.ui.theme.LentLogColors
import kotlinx.coroutines.launch

private object Routes {
    const val SETUP = "setup"
    const val HOME = "home"
    const val LEDGER = "ledger/{personKeyEncoded}"
    const val SETTINGS = "settings"
    const val CHANGELOG = "changelog"
    const val ERROR_LOGS = "error_logs"

    fun ledgerRoute(personKey: String): String {
        val encoded = Base64.encodeToString(
            personKey.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return "ledger/$encoded"
    }

    fun decodePersonKey(encoded: String): String {
        return String(
            Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
            Charsets.UTF_8
        )
    }
}

@Composable
fun LentLogNavGraph(
    container: AppContainer,
    currentSettings: UserSettings = UserSettings(),
    startInSetup: Boolean = false,
    currentVersionCode: Int = 0,
    currentVersionName: String = "",
    whatsNewEntry: ChangelogEntry? = null,
    onDismissWhatsNew: () -> Unit = {},
    onSetupFinished: () -> Unit = {},
    onBackFromHome: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val startRoute = if (startInSetup) Routes.SETUP else Routes.HOME
    val navAnimationSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = 280,
        easing = FastOutSlowInEasing
    )

    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = navAnimationSpec
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = navAnimationSpec
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = navAnimationSpec
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = navAnimationSpec
            )
        }
    ) {
        composable(Routes.SETUP) {
            SetupScreen(
                currentCurrency = currentSettings.currencySymbol,
                currentThemeMode = currentSettings.themeMode,
                isDark = LentLogColors.isDark,
                onSelectCurrency = { symbol ->
                    coroutineScope.launch {
                        container.settingsStore.setCurrencySymbol(symbol)
                    }
                },
                onSelectTheme = { mode ->
                    coroutineScope.launch {
                        container.settingsStore.setThemeMode(mode)
                    }
                },
                onFinishSetup = {
                    coroutineScope.launch {
                        // Mark current version seen non-cancellably so minimizing mid-tap never drops setup state.
                        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                            container.settingsStore.completeSetupAndMarkVersionSeen(
                                versionCode = currentVersionCode,
                                versionName = currentVersionName
                            )
                        }
                        onSetupFinished()
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.HOME) {
            val viewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(
                    repository = container.loanRepository,
                    settingsStore = container.settingsStore
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshToday()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            BackHandler(enabled = navController.previousBackStackEntry == null && whatsNewEntry == null) {
                onBackFromHome()
            }

            HomeScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectFilter,
                onSelectDirectionFilter = viewModel::selectDirectionFilter,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onOpenPersonLedger = { personKey ->
                    navController.navigate(Routes.ledgerRoute(personKey))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onSaveLoan = viewModel::saveLoan,
                onRecordRepayment = viewModel::recordRepayment,
                onRecordSplitRepayments = viewModel::recordSplitRepayments,
                whatsNewEntry = whatsNewEntry,
                onDismissWhatsNew = onDismissWhatsNew,
                onViewFullChangelog = {
                    onDismissWhatsNew()
                    navController.navigate(Routes.CHANGELOG) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Routes.LEDGER,
            arguments = listOf(navArgument("personKeyEncoded") { type = NavType.StringType })
        ) { backStackEntry ->
            val encodedKey = backStackEntry.arguments?.getString("personKeyEncoded") ?: return@composable
            val personKey = Routes.decodePersonKey(encodedKey)
            val viewModel: PersonLedgerViewModel = viewModel(
                factory = PersonLedgerViewModel.Factory(
                    personKey = personKey,
                    repository = container.loanRepository,
                    settingsStore = container.settingsStore,
                    initialCurrencySymbol = currentSettings.currencySymbol
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshToday()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            PersonLedgerScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSaveLoan = viewModel::saveLoan,
                onDeleteLoan = viewModel::deleteLoan,
                onSaveRepayment = viewModel::saveRepayment,
                onSaveSplitRepayments = viewModel::saveSplitRepayments,
                onDeleteRepayment = viewModel::deleteRepayment
            )
        }

        composable(Routes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsStore = container.settingsStore,
                    repository = container.loanRepository,
                    reminderScheduler = container.reminderScheduler,
                    onLogError = { source, err ->
                        com.lentlog.app.data.logs.ErrorLogManager.recordNonFatal(
                            context.applicationContext,
                            source,
                            err
                        )
                    }
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val errorLogCountState = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableIntStateOf(
                    com.lentlog.app.data.logs.ErrorLogManager.getLogCount(context)
                )
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        errorLogCountState.intValue = com.lentlog.app.data.logs.ErrorLogManager.getLogCount(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            SettingsScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSelectCurrency = viewModel::setCurrencySymbol,
                onSelectNumberFormat = viewModel::setNumberFormatMode,
                onSelectTheme = viewModel::setThemeMode,
                onSelectAccentColor = viewModel::setAccentColor,
                onSelectAccentColorDisablingDynamic = viewModel::selectAccentColorAndDisableDynamic,
                onToggleDynamicColor = viewModel::setDynamicColor,
                onToggleReminders = viewModel::setRemindersEnabled,
                onNotificationPermissionDenied = viewModel::notifyPermissionDenied,
                onToggleAppLock = viewModel::setAppLockEnabled,
                onSelectAppLockTimeout = viewModel::setAppLockTimeoutSeconds,
                onToggleBlurInRecents = viewModel::setBlurInRecents,
                onExportBackup = { format, uri ->
                    viewModel.exportBackup(context.contentResolver, uri, format)
                },
                onImportUriSelected = { uri ->
                    viewModel.readBackupForConfirmation(context.contentResolver, uri)
                },
                onConfirmImport = viewModel::confirmImport,
                onDismissImport = viewModel::dismissPendingImport,
                onStatusMessageShown = viewModel::clearStatusMessage,
                onOpenChangelog = {
                    navController.navigate(Routes.CHANGELOG) {
                        launchSingleTop = true
                    }
                },
                onOpenErrorLogs = {
                    navController.navigate(Routes.ERROR_LOGS) {
                        launchSingleTop = true
                    }
                },
                errorLogCount = errorLogCountState.intValue,
                onReplaySetup = {
                    navController.navigate(Routes.SETUP) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.CHANGELOG) {
            ChangelogScreen(
                onNavigateBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Routes.ERROR_LOGS) {
            com.lentlog.app.ui.logs.ErrorLogsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
