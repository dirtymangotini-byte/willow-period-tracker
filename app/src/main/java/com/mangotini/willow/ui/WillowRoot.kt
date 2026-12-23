package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mangotini.willow.MainViewModel
import com.mangotini.willow.R
import com.mangotini.willow.ui.theme.WillowColors
import com.mangotini.willow.ui.theme.WillowTypeScale
import java.time.LocalDate

private data class Tab(val route: String, val labelRes: Int, val icon: ImageVector)

private val allTabs = listOf(
    Tab("today", R.string.root_tab_today, Icons.Rounded.WbSunny),
    Tab("calendar", R.string.root_tab_calendar, Icons.Rounded.CalendarMonth),
    Tab("cycles", R.string.root_tab_cycles, Icons.Rounded.BarChart),
    Tab("settings", R.string.root_tab_settings, Icons.Rounded.Settings)
)

/** Simple mode keeps only Today and Settings in the bottom bar. Extra screens sit behind More. */
private val simpleTabs = allTabs.filter { it.route == "today" || it.route == "settings" }

@Composable
fun WillowRoot(viewModel: MainViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    if (!state.loaded) {
        Box(
            modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = WillowColors.Plum)
        }
        return
    }

    // The optional app lock hides every screen until the PIN or biometric check passes.
    if (state.lock.locked) {
        AppLockScreen(
            lock = state.lock,
            onTryPin = { pin -> viewModel.verifyPin(pin) },
            onBiometricUnlocked = { viewModel.unlockWithBiometric() }
        )
        return
    }

    val startDestination = remember {
        if (state.profile.onboarded) "today" else "onboarding"
    }

    // After "erase all data", or on first launch, show onboarding.
    LaunchedEffect(state.profile.onboarded) {
        val currentRoute = navController.currentDestination?.route
        if (!state.profile.onboarded && currentRoute != null && currentRoute != "onboarding") {
            navController.navigate("onboarding") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val simpleMode = state.privacy.simpleMode
    val tabs = if (simpleMode) simpleTabs else allTabs
    val showBar = tabs.any { it.route == route }

    fun navigateTab(target: String) {
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Simple mode scales every text style by 1.2 on top of the phone's own font size setting.
    WillowTypeScale(factor = if (simpleMode) 1.2f else 1f) {
        Scaffold(
            containerColor = WillowColors.Cream,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBar) {
                    NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                        tabs.forEach { tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = route == tab.route,
                                onClick = { if (route != tab.route) navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WillowColors.Plum,
                                    selectedTextColor = WillowColors.Plum,
                                    indicatorColor = WillowColors.PlumSoft,
                                    unselectedIconColor = WillowColors.Muted,
                                    unselectedTextColor = WillowColors.Muted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                composable("onboarding") {
                    OnboardingScreen(
                        onFinish = { goal, start, cycleLength, periodLength ->
                            viewModel.completeOnboarding(goal, start, cycleLength, periodLength)
                            navController.navigate("today") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    )
                }
                composable("today") {
                    TodayScreen(
                        state = state,
                        onOpenLog = { date -> navController.navigate("log/${date.toEpochDay()}") },
                        onOpenCalendar = { navigateTab("calendar") },
                        onOpenCycles = { navigateTab("cycles") },
                        onOpenSettings = { navigateTab("settings") },
                        onLogPastPeriod = { date -> viewModel.logPeriod(date) },
                        onDismissUpdate = { viewModel.dismissUpdate() },
                        onSetLearnFromHistory = { viewModel.setLearnFromHistory(it) },
                        onOpenPatterns = { navController.navigate("patterns") },
                        simpleMode = simpleMode,
                        onOpenMore = { navController.navigate("more") }
                    )
                }
                composable("more") {
                    MoreScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCalendar = { navigateTab("calendar") },
                        onOpenCycles = { navigateTab("cycles") },
                        onOpenPatterns = { navController.navigate("patterns") },
                        onOpenLearn = { navController.navigate("learn") },
                        onOpenClinician = { navController.navigate("clinician") },
                        onOpenHelp = { navController.navigate("help") },
                        onOpenDiagnostics = { navController.navigate("diagnostics") }
                    )
                }
                composable("calendar") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        CalendarScreen(
                            logs = state.logs,
                            prediction = prediction,
                            onOpenLog = { date -> navController.navigate("log/${date.toEpochDay()}") },
                            showFertility = state.profile.goal.showsFertility,
                            pregnantRanges = state.pregnantRanges,
                            onSavePregnantRange = { original, start, end -> viewModel.savePregnantRange(original, start, end) },
                            onRemovePregnantRange = { range -> viewModel.removePregnantRange(range) }
                        )
                    }
                }
                composable("cycles") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        CyclesScreen(
                            prediction = prediction,
                            logs = state.logs,
                            onLogPastPeriod = { date -> viewModel.logPeriod(date) },
                            onDeleteCycle = { date -> viewModel.deletePeriod(date) },
                            onOpenLog = { date -> navController.navigate("log/${date.toEpochDay()}") },
                            onSetLearnFromHistory = { viewModel.setLearnFromHistory(it) },
                            onOpenPatterns = { navController.navigate("patterns") }
                        )
                    }
                }
                composable("patterns") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        PatternsScreen(
                            logs = state.logs.values.toList(),
                            prediction = prediction,
                            onBack = { navController.popBackStack() },
                            onOpenClinicianSummary = { navController.navigate("clinician") }
                        )
                    }
                }
                composable("clinician") {
                    ClinicianSummaryScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("learn") {
                    LearnScreen(onBack = { navController.popBackStack() })
                }
                composable("help") {
                    HelpScreen(onBack = { navController.popBackStack() })
                }
                composable("diagnostics") {
                    DiagnosticsScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        state = state,
                        viewModel = viewModel,
                        onOpenPrivacy = { navController.navigate("privacy") },
                        onOpenImport = { navController.navigate("import") },
                        onOpenLearn = { navController.navigate("learn") },
                        onOpenPatterns = { navController.navigate("patterns") },
                        onOpenHelp = { navController.navigate("help") },
                        onOpenDiagnostics = { navController.navigate("diagnostics") },
                        onOpenClinician = { navController.navigate("clinician") }
                    )
                }
                composable("privacy") {
                    PrivacyScreen(
                        onBack = { navController.popBackStack() },
                        onOpenUpdates = { navController.popBackStack() }
                    )
                }
                composable("import") {
                    ImportScreen(
                        today = state.prediction?.today ?: LocalDate.now(),
                        onBack = { navController.popBackStack() },
                        onImport = { logs -> viewModel.importLogs(logs) }
                    )
                }
                composable(
                    route = "log/{day}",
                    arguments = listOf(navArgument("day") { type = NavType.LongType })
                ) { entry ->
                    val epochDay = entry.arguments?.getLong("day") ?: LocalDate.now().toEpochDay()
                    LogScreen(
                        state = state,
                        date = LocalDate.ofEpochDay(epochDay),
                        onBack = { navController.popBackStack() },
                        onSave = { log ->
                            viewModel.saveLog(log)
                            navController.popBackStack()
                        },
                        onDeletePeriod = { date -> viewModel.deletePeriod(date) },
                        onQuickFlow = { log -> viewModel.saveLog(log) },
                        onRestoreLogs = { before -> viewModel.restoreLogs(before) },
                        pregnantRanges = state.pregnantRanges,
                        onSavePregnantRange = { original, start, end -> viewModel.savePregnantRange(original, start, end) },
                        onRemovePregnantRange = { range -> viewModel.removePregnantRange(range) }
                    )
                }
            }
        }
    }
}
