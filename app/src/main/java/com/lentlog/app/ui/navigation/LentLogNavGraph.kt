package com.lentlog.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.lentlog.app.data.repository.AppContainer
import com.lentlog.app.ui.detail.LoanDetailScreen
import com.lentlog.app.ui.detail.LoanDetailViewModel
import com.lentlog.app.ui.home.HomeScreen
import com.lentlog.app.ui.home.HomeViewModel
import com.lentlog.app.ui.settings.SettingsScreen
import com.lentlog.app.ui.settings.SettingsViewModel

private object Routes {
    const val HOME = "home"
    const val DETAIL = "detail/{loanId}"
    const val SETTINGS = "settings"

    fun detailRoute(loanId: Long): String = "detail/$loanId"
}

@Composable
fun LentLogNavGraph(container: AppContainer) {
    val navController = rememberNavController()
    val context = LocalContext.current

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(260)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(260)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(260)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(260)
            )
        }
    ) {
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

            HomeScreen(
                uiState = uiState,
                onSelectFilter = viewModel::selectFilter,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onOpenLoanDetail = { loanId ->
                    navController.navigate(Routes.detailRoute(loanId))
                },
                onOpenSettings = {
                    navController.navigate(Routes.SETTINGS)
                },
                onSaveLoan = viewModel::saveLoan,
                onDeleteLoan = viewModel::deleteLoan,
                onRecordRepayment = viewModel::recordRepayment
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("loanId") { type = NavType.LongType })
        ) { backStackEntry ->
            val loanId = backStackEntry.arguments?.getLong("loanId") ?: return@composable
            val viewModel: LoanDetailViewModel = viewModel(
                factory = LoanDetailViewModel.Factory(
                    loanId = loanId,
                    repository = container.loanRepository,
                    settingsStore = container.settingsStore
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LoanDetailScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onUpdateLoan = viewModel::updateLoan,
                onDeleteLoan = viewModel::deleteLoan,
                onSaveRepayment = viewModel::saveRepayment,
                onDeleteRepayment = viewModel::deleteRepayment
            )
        }

        composable(Routes.SETTINGS) {
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    settingsStore = container.settingsStore,
                    repository = container.loanRepository,
                    reminderScheduler = container.reminderScheduler
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SettingsScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onSelectCurrency = viewModel::setCurrencySymbol,
                onSelectTheme = viewModel::setThemeMode,
                onToggleDynamicColor = viewModel::setDynamicColor,
                onToggleReminders = viewModel::setRemindersEnabled,
                onNotificationPermissionDenied = viewModel::notifyPermissionDenied,
                onExportBackup = { format, uri ->
                    viewModel.exportBackup(context.contentResolver, uri, format)
                },
                onImportUriSelected = { uri ->
                    viewModel.readBackupForConfirmation(context.contentResolver, uri)
                },
                onConfirmImport = viewModel::confirmImport,
                onDismissImport = viewModel::dismissPendingImport,
                onStatusMessageShown = viewModel::clearStatusMessage
            )
        }
    }
}
