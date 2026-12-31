package com.creatineapp.android.ui

import android.app.Activity
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.creatineapp.android.MainActivity
import com.creatineapp.android.R
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.notifications.NotificationHelper
import com.creatineapp.android.notifications.ReminderScheduler
import com.creatineapp.android.ui.screens.HomeScreen
import com.creatineapp.android.ui.screens.MetricsScreen
import com.creatineapp.android.ui.screens.OnboardingScreen
import com.creatineapp.android.ui.screens.SettingsScreen
import com.creatineapp.android.ui.theme.CreatineTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class AppTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Icons.Rounded.Bolt),
    METRICS(R.string.tab_metrics, Icons.Rounded.BarChart),
    SETTINGS(R.string.tab_settings, Icons.Rounded.NotificationsActive)
}

@Composable
fun CreatineAppRoot(
    viewModel: CreatineViewModel,
    shortcutAction: String? = null,
    onShortcutConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val localizedContext = remember(context, configuration, uiState.settings.appLanguage) {
        context.withAppLanguage(uiState.settings.appLanguage)
    }
    val isEnglish = remember(context, configuration, uiState.settings.appLanguage) {
        context.isEnglishFor(uiState.settings.appLanguage)
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var canExactAlarm by remember {
        mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(ReminderScheduler.isIgnoringBatteryOptimizations(context))
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val json = viewModel.buildBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("No output stream")
                    }.isSuccess
                }
                viewModel.showStringMessage(
                    if (ok) R.string.snack_export_json_ok else R.string.snack_export_json_err
                )
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val csv = viewModel.buildHistoryCsv()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("No output stream")
                    }.isSuccess
                }
                viewModel.showStringMessage(
                    if (ok) R.string.snack_export_csv_ok else R.string.snack_export_csv_err
                )
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        }
                    }.getOrNull()
                }
                if (raw != null) {
                    viewModel.importBackupJson(raw)
                } else {
                    viewModel.showStringMessage(R.string.snack_import_read_err)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
                val nowCanExact = ReminderScheduler.canScheduleExactAlarms(context)
                if (nowCanExact && !canExactAlarm) {
                    viewModel.rescheduleAlarms()
                }
                canExactAlarm = nowCanExact
                isBatteryUnrestricted = ReminderScheduler.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(shortcutAction, uiState.isLoaded) {
        if (shortcutAction != null && uiState.isLoaded) {
            when (shortcutAction) {
                MainActivity.ACTION_SHORTCUT_LOG_DOSE -> {
                    currentTab = AppTab.HOME
                    viewModel.logDose()
                }
                MainActivity.ACTION_SHORTCUT_METRICS -> {
                    currentTab = AppTab.METRICS
                }
            }
            onShortcutConsumed()
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
        }
    }

    val openExactAlarmSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        }
    }

    val openBatteryOptimizationSettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }.onFailure {
            runCatching {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                context.startActivity(fallback)
            }
        }
    }

    val useDarkTheme = when (uiState.settings.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    SideEffect {
        if (!view.isInEditMode) {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDarkTheme
            controller.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    CreatineTheme(darkTheme = useDarkTheme) {
        CompositionLocalProvider(
            LocalLocalizedContext provides localizedContext,
            LocalIsEnglish provides isEnglish
        ) {
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize())
                return@CompositionLocalProvider
            }

            if (!uiState.settings.onboardingCompleted && uiState.records.isEmpty()) {
                OnboardingScreen(
                    selectedLanguage = uiState.settings.appLanguage,
                    onSelectLanguage = { lang ->
                        viewModel.updateSettings { it.copy(appLanguage = lang) }
                    },
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = requestNotifications,
                    onComplete = viewModel::completeOnboarding
                )
                return@CompositionLocalProvider
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val label = tr(tab.labelRes)
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(imageVector = tab.icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            uiState = uiState,
                            hasNotificationPermission = hasNotificationPermission,
                            canExactAlarm = canExactAlarm,
                            onRequestNotificationPermission = requestNotifications,
                            onOpenExactAlarmSettings = openExactAlarmSettings,
                            onLogDose = { viewModel.logDose() },
                            onUndoDose = { viewModel.undoDose() },
                            onResumeReminders = viewModel::resumeReminders,
                            onDismissCelebration = viewModel::dismissCelebration,
                            onOpenMetrics = { currentTab = AppTab.METRICS },
                            onOpenSettings = { currentTab = AppTab.SETTINGS }
                        )

                        AppTab.METRICS -> MetricsScreen(
                            uiState = uiState,
                            onSelectMonth = viewModel::selectMonth,
                            onSelectDate = viewModel::selectDate,
                            onLogDoseForDate = viewModel::logDose,
                            onUndoDoseForDate = viewModel::undoDose,
                            onApplySuggestedTime = viewModel::applySuggestedReminderTime,
                            onRefillStock = viewModel::refillStock,
                            onSetStockRemaining = viewModel::setStockRemaining
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = uiState.settings,
                            hasNotificationPermission = hasNotificationPermission,
                            canExactAlarm = canExactAlarm,
                            isBatteryUnrestricted = isBatteryUnrestricted,
                            onRequestNotificationPermission = requestNotifications,
                            onOpenExactAlarmSettings = openExactAlarmSettings,
                            onOpenBatteryOptimizationSettings = openBatteryOptimizationSettings,
                            onUpdateSettings = viewModel::updateSettings,
                            onAddReminderTime = viewModel::addReminderTime,
                            onUpdateReminderTime = viewModel::updateReminderTime,
                            onRemoveReminderTime = viewModel::removeReminderTime,
                            onPauseReminders = viewModel::pauseReminders,
                            onResumeReminders = viewModel::resumeReminders,
                            onAddCustomPhrase = viewModel::addCustomPhrase,
                            onRemoveCustomPhrase = viewModel::removeCustomPhrase,
                            onMuteBuiltinPhrase = viewModel::muteBuiltinPhrase,
                            onRestoreMutedPhrases = viewModel::restoreMutedPhrases,
                            onExportJson = {
                                exportJsonLauncher.launch("creatineapp_backup_${LocalDate.now()}.json")
                            },
                            onExportCsv = {
                                exportCsvLauncher.launch("creatineapp_history_${LocalDate.now()}.csv")
                            },
                            onImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onRestartOnboarding = viewModel::restartOnboarding,
                            onSendTestNotification = {
                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestNotification()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
