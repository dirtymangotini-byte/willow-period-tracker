package com.mangotini.willow.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.mangotini.willow.domain.CustomKind
import com.mangotini.willow.domain.Goal
import com.mangotini.willow.domain.TtcEvidence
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

/**
 * Routes where window flags hide Willow in the app switcher and block screenshots when the
 * Privacy setting is on. "backup" and "restore" cover the backup/restore screens inside Settings.
 */
private val secureRoutes = setOf(
    "today", "log/{day}", "cycles", "patterns", "import", "privacy",
    "backup", "restore", "settings", "diagnostics", "ttc"
)

@Composable
fun WillowRoot(
    viewModel: MainViewModel,
    onSecureChange: (Boolean) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    // Settings can be opened with a group argument, e.g. "settings?group=LOGGING".
    val baseRoute = route?.substringBefore("?")

    // The optional app lock hides every screen until the PIN or biometric check passes.
    // It is checked before the database opens, so a locked app never reads logs.
    if (state.lock.locked) {
        LaunchedEffect(state.privacy.blockScreenshots) {
            onSecureChange(state.privacy.blockScreenshots)
        }
        AppLockScreen(
            lock = state.lock,
            onTryPin = { pin -> viewModel.verifyPin(pin) },
            onBiometricUnlocked = { viewModel.unlockWithBiometric() }
        )
        return
    }

    if (!state.loaded) {
        LaunchedEffect(Unit) { onSecureChange(false) }
        Box(
            modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = WillowColors.Plum)
        }
        return
    }

    // Hide Willow in the app switcher and block screenshots on sensitive screens when on.
    LaunchedEffect(state.privacy.blockScreenshots, baseRoute) {
        onSecureChange(state.privacy.blockScreenshots && baseRoute in secureRoutes)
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

    val simpleMode = state.privacy.simpleMode
    val reducedMotion = state.privacy.reducedMotion
    val tabs = if (simpleMode) simpleTabs else allTabs
    val showBar = tabs.any { it.route == baseRoute }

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
                                selected = baseRoute == tab.route,
                                onClick = { if (baseRoute != tab.route) navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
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
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                enterTransition = { if (reducedMotion) EnterTransition.None else slideInHorizontally(initialOffsetX = { it }) },
                exitTransition = { if (reducedMotion) ExitTransition.None else slideOutHorizontally(targetOffsetX = { -it / 4 }) },
                popEnterTransition = { if (reducedMotion) EnterTransition.None else slideInHorizontally(initialOffsetX = { -it / 4 }) },
                popExitTransition = { if (reducedMotion) ExitTransition.None else slideOutHorizontally(targetOffsetX = { it }) }
            ) {
                composable("onboarding") {
                    OnboardingScreen(
                        onFinish = { goal, start, cycleLength, periodLength ->
                            viewModel.completeOnboarding(goal, start, cycleLength, periodLength)
                            navController.navigate("today") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        },
                        onFinishWithAnswers = { answers ->
                            viewModel.completeOnboardingAnswers(answers)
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
                        onOpenCycles = { navigateTab("cycles") },
                        onOpenSettingsLogging = { navController.navigate("settings?group=LOGGING") },
                        onOpenSettingsUpdates = { navController.navigate("settings?group=ABOUT_DIAG") },
                        onDismissUpdate = { viewModel.dismissUpdate() },
                        onOpenPatterns = { navController.navigate("patterns") },
                        simpleMode = simpleMode,
                        onOpenMore = { navController.navigate("more") },
                        onOpenBeyond = { navController.navigate("settings?group=BEYOND_PERIODS") },
                        onOpenTtc = { navController.navigate("ttc") },
                        onOpenPregnancy = { navController.navigate("pregnancy") },
                        onOpenWeekGuide = { navController.navigate("pregnancyguide") },
                        onQuickAction = { key -> navController.navigate("log/${state.prediction?.today?.toEpochDay() ?: LocalDate.now().toEpochDay()}?focus=$key") },
                        viewModel = viewModel
                    )
                }
                composable("ttc") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        TtcOverviewScreen(
                            prediction = prediction,
                            logs = state.logs,
                            onBack = { navController.popBackStack() },
                            onOpenPartnerShare = { navController.navigate("partnershare") }
                        )
                    }
                }
                composable("partnershare") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        PartnerShareScreen(
                            prediction = prediction,
                            logs = state.logs,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                composable("more") {
                    MoreScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCalendar = { navigateTab("calendar") },
                        onOpenCycles = { navigateTab("cycles") },
                        onOpenPatterns = { navController.navigate("patterns") },
                        onOpenLearn = { navController.navigate("learn") },
                        onOpenHelp = { navController.navigate("help") },
                        onOpenDiagnostics = { navController.navigate("diagnostics") }
                    )
                }
                composable("calendar") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        val ttcTestDate = if (state.profile.goal == Goal.TRYING_TO_CONCEIVE && prediction.forecastable) {
                            TtcEvidence.compute(prediction, state.logs.values, prediction.today).testDate
                        } else {
                            null
                        }
                        CalendarScreen(
                            logs = state.logs,
                            prediction = prediction,
                            onOpenLog = { date -> navController.navigate("log/${date.toEpochDay()}") },
                            showFertility = state.profile.goal.showsFertility,
                            pregnantRanges = state.pregnantRanges,
                            onSavePregnantRange = { original, start, end -> viewModel.savePregnantRange(original, start, end) },
                            onRemovePregnantRange = { range -> viewModel.removePregnantRange(range) },
                            testPlanDate = ttcTestDate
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
                            onOpenSettingsLogging = { navController.navigate("settings?group=LOGGING") },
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
                            customEntries = state.customEntries
                        )
                    }
                }
                composable("learn") {
                    LearnScreen(
                        onBack = { navController.popBackStack() },
                        phase = state.prediction?.phase,
                        savedIds = state.savedArticles,
                        onToggleSaved = { viewModel.toggleSavedArticle(it) }
                    )
                }
                composable("help") {
                    HelpScreen(onBack = { navController.popBackStack() })
                }
                composable("whatsnew") {
                    WhatsNewScreen(onBack = { navController.popBackStack() })
                }
                composable("diagnostics") {
                    DiagnosticsScreen(
                        state = state,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenPrivacy = { navController.navigate("privacy") }
                    )
                }
                composable(
                    route = "settings?group={group}",
                    arguments = listOf(navArgument("group") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { entry ->
                    val group = entry.arguments?.getString("group")
                    SettingsScreen(
                        state = state,
                        viewModel = viewModel,
                        initialGroup = group,
                        onOpenPrivacy = { navController.navigate("privacy") },
                        onOpenImport = { navController.navigate("import") },
                        onOpenLearn = { navController.navigate("learn") },
                        onOpenPatterns = { navController.navigate("patterns") },
                        onOpenHelp = { navController.navigate("help") },
                        onOpenWhatsNew = { navController.navigate("whatsnew") },
                        onOpenDiagnostics = { navController.navigate("diagnostics") },
                        onOpenCustomSymptoms = { navController.navigate("custom/${CustomKind.SYMPTOM.name}") },
                        onOpenCustomMoods = { navController.navigate("custom/${CustomKind.MOOD.name}") },
                        onOpenPerimenopause = { navController.navigate("perimenopause") },
                        onOpenPregnancy = { navController.navigate("pregnancy") },
                        onOpenWeekGuide = { navController.navigate("pregnancyguide") },
                        onOpenPlans = { navController.navigate("plans") },
                        onOpenPeople = { navController.navigate("people") }
                    )
                }
                composable("perimenopause") {
                    val prediction = state.prediction
                    if (prediction != null) {
                        PerimenopauseScreen(
                            logs = state.logs.values.toList(),
                            prediction = prediction,
                            profile = state.profile,
                            onAddRelief = { entry -> viewModel.addReliefEntry(entry) },
                            onRemoveRelief = { entry -> viewModel.removeReliefEntry(entry) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                composable("pregnancy") {
                    PregnancyScreen(
                        profile = state.profile,
                        today = state.prediction?.today ?: LocalDate.now(),
                        onPickDating = { method, date -> viewModel.setPregnancyDating(method, date) },
                        onOpenWeekGuide = { navController.navigate("pregnancyguide") },
                        onLeavePregnancy = { viewModel.leavePregnancyMode() },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("pregnancyguide") {
                    PregnancyWeekGuideScreen(
                        profile = state.profile,
                        today = state.prediction?.today ?: LocalDate.now(),
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("plans") {
                    PlansScreen(
                        profile = state.profile,
                        today = state.prediction?.today ?: LocalDate.now(),
                        onSavePlan = { plan -> viewModel.savePlan(plan) },
                        onRemovePlan = { id -> viewModel.removePlan(id) },
                        onMarkDose = { id, day, outcome -> viewModel.markPlanDose(id, day, outcome) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("people") {
                    PeopleTransferScreen(
                        profile = state.profile,
                        transferMessage = state.transferMessage,
                        makeCode = { viewModel.transferCode() },
                        onAddPerson = { name -> viewModel.addPerson(name) },
                        onSwitchPerson = { id -> viewModel.switchPerson(id) },
                        onImportCode = { code -> viewModel.importTransferCode(code) },
                        onClearMessage = { viewModel.clearTransferMessage() },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("privacy") {
                    PrivacyScreen(
                        onBack = { navController.popBackStack() },
                        onOpenUpdates = { navController.navigate("settings?group=ABOUT_DIAG") },
                        blockScreenshots = state.privacy.blockScreenshots,
                        onBlockScreenshotsChange = { enabled -> viewModel.setBlockScreenshots(enabled) }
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
                    route = "log/{day}?focus={focus}",
                    arguments = listOf(
                        navArgument("day") { type = NavType.LongType },
                        navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null }
                    )
                ) { entry ->
                    val epochDay = entry.arguments?.getLong("day") ?: LocalDate.now().toEpochDay()
                    LogScreen(
                        state = state,
                        date = LocalDate.ofEpochDay(epochDay),
                        focus = entry.arguments?.getString("focus"),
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
                        onRemovePregnantRange = { range -> viewModel.removePregnantRange(range) },
                        onManageCustomSymptoms = { navController.navigate("custom/${CustomKind.SYMPTOM.name}") },
                        onManageCustomMoods = { navController.navigate("custom/${CustomKind.MOOD.name}") }
                    )
                }
                composable(
                    route = "custom/{kind}",
                    arguments = listOf(navArgument("kind") { type = NavType.StringType })
                ) { entry ->
                    val kind = CustomKind.fromName(entry.arguments?.getString("kind"))
                    CustomEntriesScreen(
                        kind = kind,
                        entries = state.customEntries,
                        logs = state.logs.values,
                        onBack = { navController.popBackStack() },
                        onAdd = { name, colorHex, icon -> viewModel.addCustomEntry(kind, name, colorHex, icon) },
                        onUpdate = { item, name, colorHex, icon -> viewModel.updateCustomEntry(item, name, colorHex, icon) },
                        onSetHidden = { item, hidden -> viewModel.setCustomEntryHidden(item, hidden) },
                        onMove = { item, up -> viewModel.moveCustomEntry(item, up) },
                        onDelete = { item -> viewModel.deleteCustomEntry(item) }
                    )
                }
            }
        }
    }
}
