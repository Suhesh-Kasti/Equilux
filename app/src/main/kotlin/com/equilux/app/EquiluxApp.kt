@file:Suppress("UnusedParameter")

package com.equilux.app

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.equilux.app.feature.account.AccountSummary
import com.equilux.app.feature.balance.BalanceScreen
import com.equilux.app.feature.companion.companionIdentity
import com.equilux.app.feature.designlab.DesignLabScreen
import com.equilux.app.feature.fuel.AiMealSheet
import com.equilux.app.feature.fuel.BarcodeScanActivity
import com.equilux.app.feature.fuel.BarcodeScannerSheet
import com.equilux.app.feature.fuel.FuelScreen
import com.equilux.app.feature.history.CalendarHistoryScreen
import com.equilux.app.feature.move.MoveScreen
import com.equilux.app.feature.quicklog.QuickLogSheetContent
import com.equilux.app.feature.settings.ProfileEditScreen
import com.equilux.app.feature.settings.SettingsScreen
import com.equilux.app.feature.settings.WallpaperViewModel
import com.equilux.app.feature.today.TodayDayMetrics
import com.equilux.app.feature.today.TodayScreen
import com.equilux.app.feature.today.TodayUiState
import com.equilux.app.feature.train.TrainScreen
import com.equilux.app.navigation.BalanceRoute
import com.equilux.app.navigation.DesignLabRoute
import com.equilux.app.navigation.FuelRoute
import com.equilux.app.navigation.HistoryCalendarRoute
import com.equilux.app.navigation.MoveRoute
import com.equilux.app.navigation.ProfileEditRoute
import com.equilux.app.navigation.SettingsRoute
import com.equilux.app.navigation.TodayRoute
import com.equilux.app.navigation.TrainRoute
import com.equilux.app.system.LauncherIconManager
import com.equilux.app.ui.rememberWallpaperBitmap
import com.equilux.app.update.UpdateViewModel
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqBottomTab
import com.equilux.core.design.components.EqScaffold
import com.equilux.core.design.components.GlassBottomBar
import com.equilux.core.design.components.WeekBarEntry
import com.equilux.core.design.icons.EqIconPaths
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalBackgroundImage
import com.equilux.core.design.tokens.LocalEqMotion
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.WallpaperKind
import com.equilux.core.domain.sleep.sleepScore
import com.equilux.core.domain.wellness.InsightEngine
import com.equilux.core.domain.wellness.InsightInput
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.ageFromBirthDate
import com.equilux.core.domain.wellness.calculateBalance
import com.equilux.core.domain.wellness.sleepMinutes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EquiluxApp(
    settings: ThemeSettings,
    settingsLoaded: Boolean,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    wallpaperViewModel: WallpaperViewModel? = null,
    account: AccountSummary? = null,
    onOpenAuth: (() -> Unit)? = null,
    onSyncNow: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    profile: UserProfile? = null,
    todayLayout: TodayLayout = TodayLayout(),
    onUpdateTodayLayout: ((TodayLayout) -> Unit)? = null,
    todaySteps: Int? = null,
    stepStreak: Int = 0,
    weekSteps: List<StepDay> = emptyList(),
    monthSteps: List<StepDay> = emptyList(),
    onUpdateStepGoal: ((Int) -> Unit)? = null,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    openAiMealOnLaunch: Boolean = false,
    onAiMealLaunchHandled: (() -> Unit)? = null,
    updateViewModel: UpdateViewModel? = null,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selectedTab = tabIndex(backStackEntry?.destination) ?: -1
    var quickLogOpen by rememberSaveable { mutableStateOf(false) }
    val reducedMotion = LocalEqMotion.current.reduced
    ApplyLauncherIcon(settings, settingsLoaded)
    CompositionLocalProvider(
        LocalBackgroundImage provides rememberWallpaperBitmap(
            settings.wallpaper.localPath.takeIf { settings.wallpaper.kind != WallpaperKind.BUILT_IN },
        ),
    ) {
        EquiluxScaffoldContent(
            navController = navController,
            selectedTab = selectedTab,
            quickLogOpen = quickLogOpen,
            onToggleQuickLog = { quickLogOpen = !quickLogOpen },
            reducedMotion = reducedMotion,
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            wallpaperViewModel = wallpaperViewModel,
            account = account,
            onOpenAuth = onOpenAuth,
            onSyncNow = onSyncNow,
            onSignOut = onSignOut,
            profile = profile,
            todayLayout = todayLayout,
            onUpdateTodayLayout = onUpdateTodayLayout,
            todaySteps = todaySteps,
            stepStreak = stepStreak,
            weekSteps = weekSteps,
            monthSteps = monthSteps,
            onUpdateStepGoal = onUpdateStepGoal,
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
            openAiMealOnLaunch = openAiMealOnLaunch,
            onAiMealLaunchHandled = onAiMealLaunchHandled,
            updateViewModel = updateViewModel,
        )
    }
}

@Composable
private fun EquiluxScaffoldContent(
    navController: NavHostController,
    selectedTab: Int,
    quickLogOpen: Boolean,
    onToggleQuickLog: () -> Unit,
    reducedMotion: Boolean,
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    wallpaperViewModel: WallpaperViewModel?,
    account: AccountSummary?,
    onOpenAuth: (() -> Unit)?,
    onSyncNow: (() -> Unit)?,
    onSignOut: (() -> Unit)?,
    profile: UserProfile?,
    todayLayout: TodayLayout,
    onUpdateTodayLayout: ((TodayLayout) -> Unit)?,
    todaySteps: Int?,
    stepStreak: Int,
    weekSteps: List<StepDay>,
    monthSteps: List<StepDay>,
    onUpdateStepGoal: ((Int) -> Unit)?,
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    openAiMealOnLaunch: Boolean = false,
    onAiMealLaunchHandled: (() -> Unit)? = null,
    updateViewModel: UpdateViewModel? = null,
) {
    var notificationMealOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openAiMealOnLaunch) {
        if (openAiMealOnLaunch) {
            notificationMealOpen = true
            onAiMealLaunchHandled?.invoke()
        }
    }
    EqScaffold(
        modifier = Modifier.equiluxRootModifier(),
        bottomBar = {
            AppBottomBar(
                selectedTab = selectedTab,
                quickLogOpen = quickLogOpen,
                onSelect = { index -> navigateTab(navController, index) },
                onToggleQuickLog = onToggleQuickLog,
            )
        },
        overlay = {
            QuickLogOverlay(
                open = quickLogOpen,
                onDismiss = { onToggleQuickLog() },
                wellness = wellness,
                onUpdateWellness = onUpdateWellness,
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tab_swipe_area")
                .tabSwipe(
                    navController = navController,
                    selectedTab = selectedTab,
                    enabled = selectedTab in 0..3 && !quickLogOpen && !reducedMotion,
                ),
        ) {
            EquiluxNavHost(
                navController = navController,
                settings = settings,
                onUpdateSettings = onUpdateSettings,
                reducedMotion = reducedMotion,
                wallpaperViewModel = wallpaperViewModel,
                account = account,
                onOpenAuth = onOpenAuth,
                onSyncNow = onSyncNow,
                onSignOut = onSignOut,
                profile = profile,
                todayLayout = todayLayout,
                onUpdateTodayLayout = onUpdateTodayLayout,
                todaySteps = todaySteps,
                stepStreak = stepStreak,
                weekSteps = weekSteps,
                monthSteps = monthSteps,
                onUpdateStepGoal = onUpdateStepGoal,
                wellness = wellness,
                onUpdateWellness = onUpdateWellness,
                updateViewModel = updateViewModel,
            )
        }
    }
    if (notificationMealOpen) {
        AiMealSheet(
            settings = wellness.aiSettings,
            onDismiss = { notificationMealOpen = false },
            autoLaunchCamera = true,
        )
    }
}

@Composable
private fun BoxScope.AppBottomBar(
    selectedTab: Int,
    quickLogOpen: Boolean,
    onSelect: (Int) -> Unit,
    onToggleQuickLog: () -> Unit,
) {
    val tabs = rememberAppTabs()
    AnimatedVisibility(
        visible = selectedTab >= 0,
        enter = slideInVertically(
            animationSpec = tween(NAV_EASE_DURATION, easing = FastOutSlowInEasing),
        ) { it } + fadeIn(tween(NAV_FADE_DURATION, easing = FastOutSlowInEasing)),
        exit = slideOutVertically(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
        ) { it } + fadeOut(tween(180, easing = FastOutSlowInEasing)),
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        GlassBottomBar(
            tabs = tabs,
            selectedIndex = selectedTab.coerceAtLeast(0),
            onSelect = onSelect,
            onQuickLog = onToggleQuickLog,
            quickLogExpanded = quickLogOpen,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun Modifier.tabSwipe(
    navController: NavHostController,
    selectedTab: Int,
    enabled: Boolean,
): Modifier =
    pointerInput(navController, selectedTab, enabled) {
        if (!enabled) return@pointerInput
        val threshold = 64.dp.toPx()
        var totalDrag = 0f
        detectHorizontalDragGestures(
            onDragStart = { totalDrag = 0f },
            onHorizontalDrag = { change, dragAmount ->
                totalDrag += dragAmount
                change.consume()
            },
            onDragEnd = {
                if (totalDrag <= -threshold) {
                    navigateTab(navController, selectedTab + 1)
                } else if (totalDrag >= threshold) {
                    navigateTab(navController, selectedTab - 1)
                }
                totalDrag = 0f
            },
            onDragCancel = { totalDrag = 0f },
        )
    }

@Composable
private fun rememberAppTabs(): List<EqBottomTab> =
    listOf(
        EqBottomTab(
            label = stringResource(R.string.nav_today),
            icon = EqIcons.Home,
            selectedIcon = EqIcons.HomeFilled,
            outlinePath = EqIconPaths.HOME,
        ),
        EqBottomTab(
            label = stringResource(R.string.nav_move),
            icon = EqIcons.MoveSteps,
            selectedIcon = EqIcons.MoveStepsFilled,
            outlinePath = EqIconPaths.MOVE_STEPS,
        ),
        EqBottomTab(
            label = stringResource(R.string.nav_fuel),
            icon = EqIcons.Fuel,
            selectedIcon = EqIcons.FuelFilled,
            outlinePath = EqIconPaths.FUEL,
        ),
        EqBottomTab(
            label = stringResource(R.string.nav_train),
            icon = EqIcons.Train,
            selectedIcon = EqIcons.TrainFilled,
            outlinePath = EqIconPaths.TRAIN,
        ),
    )

@Composable
private fun ApplyLauncherIcon(
    settings: ThemeSettings,
    settingsLoaded: Boolean,
) {
    val context = LocalContext.current
    LaunchedEffect(settings.iconLook, settingsLoaded) {
        if (settingsLoaded) LauncherIconManager.apply(context, settings.iconLook)
    }
}

private fun Modifier.equiluxRootModifier(): Modifier =
    fillMaxSize().let { base ->
        if (BuildConfig.DEBUG) base.semantics { testTagsAsResourceId = true } else base
    }

@Composable
private fun QuickLogOverlay(
    open: Boolean,
    onDismiss: () -> Unit,
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
) {
    val context = LocalContext.current
    var scannerOpen by rememberSaveable { mutableStateOf(false) }
    var scannedCode by rememberSaveable { mutableStateOf<String?>(null) }
    var aiMealOpen by rememberSaveable { mutableStateOf(false) }
    val scannerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                scannedCode = result.data?.getStringExtra(BarcodeScanActivity.EXTRA_CODE)
                scannerOpen = scannedCode != null
            }
        }

    fun launchScanner() {
        scannerLauncher.launch(BarcodeScanActivity.intent(context))
    }
    EqBottomSheet(
        visible = open,
        onDismiss = onDismiss,
        title = stringResource(R.string.quick_log_title),
    ) {
        QuickLogSheetContent(
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
            onOpenBarcode = { launchScanner() },
            onOpenAiMeal = {
                onDismiss()
                aiMealOpen = true
            },
        )
    }
    if (aiMealOpen) {
        AiMealSheet(settings = wellness.aiSettings, onDismiss = { aiMealOpen = false })
    }
    if (scannerOpen) {
        BarcodeScannerSheet(
            onDismiss = {
                scannerOpen = false
                scannedCode = null
            },
            onSaveMeal = { meal ->
                onUpdateWellness?.invoke { snapshot -> snapshot.copy(meals = snapshot.meals + meal) }
            },
            initialCode = scannedCode,
            onLaunchScanner = { launchScanner() },
        )
    }
}

@Composable
private fun EquiluxNavHost(
    navController: NavHostController,
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    reducedMotion: Boolean,
    wallpaperViewModel: WallpaperViewModel?,
    account: AccountSummary?,
    onOpenAuth: (() -> Unit)?,
    onSyncNow: (() -> Unit)?,
    onSignOut: (() -> Unit)?,
    profile: UserProfile?,
    todayLayout: TodayLayout,
    onUpdateTodayLayout: ((TodayLayout) -> Unit)?,
    todaySteps: Int?,
    stepStreak: Int,
    weekSteps: List<StepDay>,
    monthSteps: List<StepDay>,
    onUpdateStepGoal: ((Int) -> Unit)?,
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    updateViewModel: UpdateViewModel? = null,
) {
    NavHost(
        navController = navController,
        startDestination = TodayRoute,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            navEnter(
                from = tabIndex(initialState.destination),
                to = tabIndex(targetState.destination),
                reduced = reducedMotion,
            )
        },
        exitTransition = {
            navExit(
                from = tabIndex(initialState.destination),
                to = tabIndex(targetState.destination),
                reduced = reducedMotion,
            )
        },
        popEnterTransition = { navPopEnter(reducedMotion) },
        popExitTransition = { navPopExit(reducedMotion) },
        predictivePopEnterTransition = { navPopEnter(reducedMotion) },
        predictivePopExitTransition = { navPopExit(reducedMotion) },
        sizeTransform = null,
    ) {
        equiluxDestinations(
            navController = navController,
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            wallpaperViewModel = wallpaperViewModel,
            account = account,
            onOpenAuth = onOpenAuth,
            onSyncNow = onSyncNow,
            onSignOut = onSignOut,
            profile = profile,
            todayLayout = todayLayout,
            onUpdateTodayLayout = onUpdateTodayLayout,
            todaySteps = todaySteps,
            stepStreak = stepStreak,
            weekSteps = weekSteps,
            monthSteps = monthSteps,
            onUpdateStepGoal = onUpdateStepGoal,
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
            updateViewModel = updateViewModel,
        )
    }
}

private fun NavGraphBuilder.equiluxDestinations(
    navController: NavHostController,
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    wallpaperViewModel: WallpaperViewModel?,
    account: AccountSummary?,
    onOpenAuth: (() -> Unit)?,
    onSyncNow: (() -> Unit)?,
    onSignOut: (() -> Unit)?,
    profile: UserProfile?,
    todayLayout: TodayLayout,
    onUpdateTodayLayout: ((TodayLayout) -> Unit)?,
    todaySteps: Int?,
    stepStreak: Int,
    weekSteps: List<StepDay>,
    monthSteps: List<StepDay>,
    onUpdateStepGoal: ((Int) -> Unit)?,
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    updateViewModel: UpdateViewModel? = null,
) {
    composable<TodayRoute> {
        TodayRouteContent(
            navController = navController,
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            profile = profile,
            todayLayout = todayLayout,
            onUpdateTodayLayout = onUpdateTodayLayout,
            todaySteps = todaySteps,
            weekSteps = weekSteps,
            monthSteps = monthSteps,
            wellness = wellness,
            onOpenCalendar = { navController.navigate(HistoryCalendarRoute) },
        )
    }
    composable<MoveRoute> {
        MoveScreen(
            stepGoal = profile?.stepGoal ?: 8000,
            todaySteps = todaySteps ?: 0,
            weekSteps = weekSteps,
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
        )
    }
    composable<HistoryCalendarRoute> {
        CalendarHistoryScreen(onBack = { navController.popBackStack() })
    }
    composable<BalanceRoute> {
        BalanceScreen(onBack = { navController.popBackStack() })
    }
    composable<FuelRoute> {
        FuelScreen(wellness = wellness, onUpdateWellness = onUpdateWellness, profile = profile, onOpenBalance = {
            navController.navigate(BalanceRoute)
        })
    }
    composable<TrainRoute> {
        TrainScreen(
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
            weekSteps = weekSteps,
            profile = profile,
        )
    }
    composable<SettingsRoute> {
        SettingsScreen(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onBack = { navController.popBackStack() },
            onOpenDesignLab = { navController.navigate(DesignLabRoute) },
            onSelectIconLook = { look -> onUpdateSettings { it.copy(iconLook = look) } },
            wallpaperViewModel = wallpaperViewModel,
            account = account,
            onOpenAuth = onOpenAuth,
            onSyncNow = onSyncNow,
            onSignOut = onSignOut,
            profile = profile,
            onEditProfile = { navController.navigate(ProfileEditRoute) },
            wellness = wellness,
            onUpdateWellness = onUpdateWellness,
            updateViewModel = updateViewModel,
        )
    }
    composable<ProfileEditRoute> {
        ProfileEditScreen(onBack = { navController.popBackStack() })
    }
    composable<DesignLabRoute> {
        DesignLabScreen(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onBack = { navController.popBackStack() },
        )
    }
}

@Composable
private fun TodayRouteContent(
    navController: NavHostController,
    settings: ThemeSettings,
    onUpdateSettings: ((ThemeSettings) -> ThemeSettings) -> Unit,
    profile: UserProfile?,
    todayLayout: TodayLayout,
    onUpdateTodayLayout: ((TodayLayout) -> Unit)?,
    todaySteps: Int?,
    weekSteps: List<StepDay>,
    monthSteps: List<StepDay>,
    wellness: WellnessSnapshot,
    onOpenCalendar: () -> Unit,
) {
    val today = LocalDate.now()
    val todayKey = today.toString()
    val steps = todaySteps ?: 0
    val goal = profile?.stepGoal ?: 8000
    val meals = wellness.mealsFor(todayKey)
    val sleep = wellness.sleep.lastOrNull { it.localDate == todayKey }
    val sleepMins = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) }
    val workoutToday = wellness.workouts.lastOrNull { it.localDate == todayKey }
    val active = wellness.activeWorkoutName
    val ruleInsight = if (wellness.lastInsight.isBlank()) {
        InsightEngine
            .generate(
                InsightInput(
                    steps = steps,
                    stepGoal = goal,
                    waterMl = wellness.waterFor(todayKey),
                    waterGoalMl = profile?.waterGoalMl ?: 2500,
                    caloriesKcal = meals.sumOf { it.kcal },
                    proteinG = meals.sumOf { it.proteinG },
                    proteinGoalG = profile?.proteinTargetG ?: 100.0,
                    sleepMinutes = sleepMins ?: 0,
                    workouts = wellness.workouts.count { it.localDate == todayKey },
                ),
            ).firstOrNull()
            .orEmpty()
    } else {
        wellness.lastInsight
    }
    val workoutMinutesToday = wellness.workouts.filter { it.localDate == todayKey }.sumOf { it.durationMinutes }
    val balanceReport = profile?.let {
        calculateBalance(
            profile = it,
            ageYears = ageFromBirthDate(it.birthDate, today),
            intakeKcal = meals.sumOf { meal -> meal.kcal }.toDouble(),
            todaySteps = steps,
            workoutMinutes = workoutMinutesToday,
            sessionsLast7Days = wellness.workouts.count { workout ->
                workout.localDate >= today.minusDays(6).toString()
            },
            proteinG = meals.sumOf { meal -> meal.proteinG },
        )
    }
    val weekDayFormatter = java.time.format.DateTimeFormatter
        .ofPattern("EEE", java.util.Locale.US)
    val weekMetrics = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val key = date.toString()
        TodayDayMetrics(
            localDate = key,
            label = date.format(weekDayFormatter),
            steps = weekSteps.firstOrNull { it.localDate == key }?.steps ?: 0,
            stepGoal = goal,
            caloriesKcal = wellness.mealsFor(key).sumOf { it.kcal },
            sleepMinutes = wellness.sleep.lastOrNull { it.localDate == key }?.let {
                sleepMinutes(it.bedtimeMinutes, it.wakeMinutes)
            } ?: 0,
            workoutMinutes = wellness.workouts.filter { it.localDate == key }.sumOf { it.durationMinutes },
        )
    }
    val state = TodayUiState(
        steps = steps,
        stepGoal = goal,
        distanceText = String.format(Locale.US, "%.1f km", steps * 0.762 / 1000.0),
        stepKcalText = stringResource(R.string.onboarding_kcal_value, (steps * 0.04).roundToInt()),
        caloriesEaten = meals.sumOf { it.kcal },
        calorieGoal = (profile?.kcalTarget ?: 2000.0).roundToInt(),
        proteinCurrent = meals.sumOf { it.proteinG }.toFloat(),
        proteinGoal = (profile?.proteinTargetG ?: 100.0).toFloat(),
        carbsCurrent = meals.sumOf { it.carbsG }.toFloat(),
        carbsGoal = (profile?.carbsTargetG ?: 250.0).toFloat(),
        fatCurrent = meals.sumOf { it.fatG }.toFloat(),
        fatGoal = (profile?.fatTargetG ?: 70.0).toFloat(),
        waterLitres = wellness.waterFor(todayKey) / 1000f,
        waterGoalLitres = (profile?.waterGoalMl ?: 2500) / 1000f,
        planTitle = active ?: workoutToday?.name ?: stringResource(R.string.today_plan_empty_title),
        planSubtitle = when {
            active != null -> stringResource(R.string.today_plan_active_subtitle)
            workoutToday != null -> stringResource(R.string.today_plan_done_progress)
            else -> stringResource(R.string.today_plan_empty_subtitle)
        },
        planMetric = stringResource(R.string.today_plan_duration_metric, workoutToday?.durationMinutes ?: 0),
        planProgress = if (workoutToday !=
            null
        ) {
            stringResource(R.string.today_plan_done_progress)
        } else {
            stringResource(R.string.today_plan_empty_progress)
        },
        sleepText = sleepMins?.let { "${it / 60}h ${it % 60}m" } ?: stringResource(R.string.today_sleep_none),
        sleepScore =
            sleepMins?.let { sleepScore(it / 60.0, wellness.sleepGoalHours.toDouble(), null, 0, false, 0.05) } ?: 0,
        insightTitle = stringResource(R.string.today_insight_title),
        insightBody = ruleInsight.ifBlank { stringResource(R.string.today_insight_empty_body) },
        insightAction = stringResource(R.string.today_insight_empty_action),
        weekEntries = todayWeekEntries(weekSteps, goal, today),
        weekDaysMet = todayWeekEntries(weekSteps, goal, today).count { it.metGoal },
        dailyBalanceKcal = balanceReport?.balanceKcal?.roundToInt() ?: 0,
        workoutMinutesToday = workoutMinutesToday,
        workoutLoggedToday = workoutMinutesToday > 0,
        weekMetrics = weekMetrics,
    )
    TodayScreen(
        state = state,
        displayName = settings.displayName,
        onOpenSettings = { navController.navigate(SettingsRoute) },
        onOpenMove = { navigateTab(navController, 1) },
        onOpenFuel = { navigateTab(navController, 2) },
        onOpenTrain = { navigateTab(navController, 3) },
        layout = todayLayout,
        calmLayout = settings.calmMode,
        onUpdateLayout = onUpdateTodayLayout,
        onToggleCalmLayout = { calm -> onUpdateSettings { it.copy(calmMode = calm) } },
        monthSteps = monthSteps,
        wellness = wellness,
        onOpenCalendar = onOpenCalendar,
    )
}

private fun todayWeekEntries(
    weekSteps: List<StepDay>,
    stepGoal: Int,
    today: LocalDate,
): List<WeekBarEntry> {
    val byDate = weekSteps.associateBy { it.localDate }
    val formatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val steps = byDate[date.toString()]?.steps ?: 0
        WeekBarEntry(
            label = if (offset == 0) "Today" else date.format(formatter),
            value = steps.toLong(),
            metGoal = stepGoal > 0 && steps >= stepGoal,
        )
    }
}

private fun tabIndex(destination: NavDestination?): Int? =
    when {
        destination == null -> null
        destination.hasRoute<TodayRoute>() -> 0
        destination.hasRoute<MoveRoute>() -> 1
        destination.hasRoute<FuelRoute>() -> 2
        destination.hasRoute<TrainRoute>() -> 3
        else -> -1
    }

private fun navigateTab(
    navController: NavHostController,
    index: Int,
) {
    if (index !in 0..3) return
    val route: Any = when (index) {
        0 -> TodayRoute
        1 -> MoveRoute
        2 -> FuelRoute
        else -> TrainRoute
    }
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private const val NAV_EASE_DURATION = 280
private const val NAV_FADE_DURATION = 240

private fun navPopEnter(reduced: Boolean): EnterTransition =
    if (reduced) {
        fadeIn(tween(120))
    } else {
        fadeIn(tween(300, delayMillis = 60, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(300, easing = FastOutSlowInEasing)) { -it / 36 }
    }

private fun navPopExit(reduced: Boolean): ExitTransition =
    if (reduced) {
        fadeOut(tween(120))
    } else {
        fadeOut(tween(200, easing = FastOutSlowInEasing)) +
            slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { it / 36 }
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.navEnter(
    from: Int?,
    to: Int?,
    reduced: Boolean,
): EnterTransition {
    val fromTab = from ?: -1
    val toTab = to ?: -1
    val forward = toTab >= fromTab
    return when {
        reduced -> {
            fadeIn(tween(120))
        }

        fromTab >= 0 && toTab >= 0 -> {
            slideInHorizontally(tween(NAV_EASE_DURATION, easing = FastOutSlowInEasing)) {
                if (forward) it / 5 else -it / 5
            } + fadeIn(tween(NAV_FADE_DURATION, easing = FastOutSlowInEasing))
        }

        else -> {
            slideInHorizontally(tween(NAV_EASE_DURATION, easing = FastOutSlowInEasing)) { it / 4 } +
                fadeIn(tween(NAV_FADE_DURATION, easing = FastOutSlowInEasing))
        }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.navExit(
    from: Int?,
    to: Int?,
    reduced: Boolean,
): ExitTransition {
    val fromTab = from ?: -1
    val toTab = to ?: -1
    val forward = toTab >= fromTab
    return when {
        reduced -> {
            fadeOut(tween(120))
        }

        fromTab >= 0 && toTab >= 0 -> {
            slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                if (forward) -it / 8 else it / 8
            } + fadeOut(tween(200, easing = FastOutSlowInEasing))
        }

        else -> {
            slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 10 } +
                fadeOut(tween(200, easing = FastOutSlowInEasing))
        }
    }
}
