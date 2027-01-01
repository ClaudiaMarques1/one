package app.theone.android.frontend.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.theone.android.R
import app.theone.android.backend.auth.SignInMethod
import app.theone.android.backend.auth.AuthViewModel
import app.theone.android.backend.dashboard.tour.TourStep
import app.theone.android.backend.dashboard.tour.TourViewModel
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.frontend.auth.AccountDetailsScreen
import app.theone.android.frontend.calendar.CalendarScreen
import app.theone.android.frontend.dashboard.DashboardScreen
import app.theone.android.frontend.dashboard.ProfileDrawerSheet
import app.theone.android.frontend.dashboard.guides.GuideScreen
import app.theone.android.frontend.dashboard.tour.TourPopup
import app.theone.android.frontend.dashboard.tour.tourViewModel
import app.theone.android.frontend.dashboard.support.ComingSoonScreen
import app.theone.android.frontend.dashboard.support.ContactScreen
import app.theone.android.frontend.dashboard.support.ReportProblemScreen
import app.theone.android.frontend.dashboard.support.SupportScreen
import app.theone.android.frontend.diary.DiaryScreen
import app.theone.android.frontend.meals.MealsScreen
import app.theone.android.frontend.meals.MealsWeekScreen
import app.theone.android.frontend.meals.ShoppingListScreen
import app.theone.android.frontend.settings.SettingsScreen
import app.theone.android.frontend.settings.SettingsSection
import app.theone.android.frontend.settings.SettingsSectionScreen
import app.theone.android.frontend.settings.settingsViewModel
import app.theone.android.frontend.shared.theme.LocalOneColors
import app.theone.android.frontend.shared.theme.NeutralNavBar
import app.theone.android.frontend.shared.theme.NeutralSelected
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.utils.LocalSignInMethod
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.workout.WorkoutScreen
import app.theone.android.frontend.workout.planner.WorkoutReminderSync
import app.theone.android.frontend.workout.planner.trainingPlanViewModel
import app.theone.android.frontend.workout.cardio.CourseDetailScreen
import app.theone.android.frontend.workout.cardio.CourseRunScreen
import app.theone.android.frontend.workout.cardio.cardioViewModel
import app.theone.android.frontend.workout.cardio.courseRunViewModel
import app.theone.android.frontend.workout.sessions.ActiveWorkoutBar
import app.theone.android.frontend.workout.sessions.ActiveWorkoutPanel
import app.theone.android.frontend.workout.mobility.MobilityRoutineScreen
import app.theone.android.frontend.workout.mobility.mobilityViewModel
import app.theone.android.frontend.workout.sessions.SessionDetailScreen
import app.theone.android.frontend.workout.strengthViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun OneNavHost(authViewModel: AuthViewModel, tour: TourViewModel = tourViewModel()) {
    // Keeps the planned-workout notifications (#101) in step with the plan while the app is open.
    val plan = trainingPlanViewModel()
    WorkoutReminderSync(plan)

    // The first-time app tour (#167): the popup's page decides which tab is behind it.
    val tourStep by tour.step.collectAsState()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val profile by authViewModel.profile.collectAsState()

    // Switches bottom-nav tab the way the bar does: one entry per tab, each tab's stack saved and restored.
    val switchTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val distance = LocalUnits.current.distance

    // While a workout runs, the Workout tab shows its own bar (#124). Same ViewModel as WorkoutScreen's.
    val workoutEntry = backStackEntry?.takeIf { it.destination.route == Destination.Workout.route }
    val activeWorkout = workoutEntry?.let { strengthViewModel(owner = it).activeTemplateName.collectAsState().value }
    val workoutActive = !activeWorkout.isNullOrEmpty()
    LaunchedEffect(workoutActive) { if (workoutActive) plan.markWorkoutStarted() }
    var workoutPanel by rememberSaveable { mutableStateOf<ActiveWorkoutPanel?>(null) }

    // The profile drawer covers the whole screen, bottom nav included (handoff 1b), so it wraps the
    // Scaffold. Opened only from Home's avatar; gestures are on while open so a swipe left closes it.
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    CompositionLocalProvider(LocalSignInMethod provides (profile?.signInMethod ?: SignInMethod.OTHER)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            // Black at 32% in light, 60% in dark (home handoff).
            scrimColor = if (LocalOneColors.current.isDark) Color.Black.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.32f),
            drawerContent = {
                NeutralTheme {
                    ProfileDrawerSheet(
                        profile = profile,
                        onAccountDetails = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.Account.route)
                        },
                        onSettings = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.Settings.route)
                        },
                        onSupport = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.Support.route)
                        },
                        onFaq = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.Faq.route)
                        },
                        onContact = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.Contact.route)
                        },
                        onReportProblem = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Destination.ReportProblem.route)
                        }
                    )
                }
            }
        ) {
            Scaffold(
                // The course in progress (#85) draws its photo under the status bar and handles its own insets.
                contentWindowInsets = if (currentDestination?.route == Destination.WorkoutCourseRun.route) {
                    WindowInsets(0)
                } else {
                    ScaffoldDefaults.contentWindowInsets
                },
                bottomBar = {
                    if (workoutActive) {
                        ActiveWorkoutBar(onOpen = { workoutPanel = it })
                    } else if (bottomNavDestinations.any { it.route == currentDestination?.route }) {
                        NavigationBar(containerColor = NeutralNavBar) {
                            bottomNavDestinations.forEach { destination ->
                                val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                                // Home has no accent: its selected item is neutral, never dynamic colour.
                                val accent = destination.accent?.current
                                val selectedInk = accent ?: WarmOnSurface
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { switchTab(destination.route) },
                                    icon = {
                                        Icon(
                                            if (selected) destination.selectedIcon else destination.icon,
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = {
                                        Text(destination.label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = selectedInk,
                                        selectedTextColor = selectedInk,
                                        indicatorColor = accent?.copy(alpha = 0.18f) ?: NeutralSelected,
                                        unselectedIconColor = WarmIcon,
                                        unselectedTextColor = WarmIcon
                                    )
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                NavHost(
                    navController = navController,
                    startDestination = Destination.Home.route,
                    // Consumed so a screen's imePadding() only adds what the keyboard covers beyond the
                    // bottom bar - otherwise the bar's height shows as an empty gap above the keyboard.
                    modifier = Modifier.padding(padding).consumeWindowInsets(padding)
                ) {
                    composable(Destination.Home.route) {
                        NeutralTheme {
                            // Each action switches tab like the bottom bar, then leaves a one-shot key on that tab's
                            // entry (the same pattern as Calendar -> Meals on a date, #69).
                            DashboardScreen(
                                profile = profile,
                                onAvatarClick = { scope.launch { drawerState.open() } },
                                onStartWorkout = { templateId ->
                                    switchTab(Destination.Workout.route)
                                    navController.currentBackStackEntry?.savedStateHandle?.set(
                                        Destination.Workout.KEY_START_TEMPLATE,
                                        templateId
                                    )
                                },
                                onOpenMeals = { dateKey ->
                                    switchTab(Destination.Meals.route)
                                    navController.currentBackStackEntry?.savedStateHandle?.set(Destination.Meals.KEY_OPEN_DATE, dateKey)
                                },
                                onOpenDiary = { switchTab(Destination.Diary.route) },
                                onOpenGoals = {
                                    switchTab(Destination.Diary.route)
                                    navController.currentBackStackEntry?.savedStateHandle?.set(Destination.Diary.KEY_OPEN_GOALS, true)
                                },
                                onOpenGuide = { guideId -> navController.navigate(Destination.Guide.routeFor(guideId)) }
                            )
                        }
                    }
                    composable(
                        Destination.Guide.route,
                        arguments = listOf(navArgument(Destination.Guide.ARG_GUIDE_ID) { type = NavType.StringType })
                    ) { entry ->
                        NeutralTheme {
                            GuideScreen(
                                guideId = entry.arguments?.getString(Destination.Guide.ARG_GUIDE_ID),
                                onBack = { navController.popBackStack() },
                                onPlanMeals = { dateKey ->
                                    // Leave the guide first, so the Home tab comes back on Home, not on this page.
                                    navController.popBackStack()
                                    switchTab(Destination.Meals.route)
                                    navController.currentBackStackEntry?.savedStateHandle?.set(Destination.Meals.KEY_OPEN_DATE, dateKey)
                                }
                            )
                        }
                    }
                    composable(Destination.Calendar.route) {
                        SectionTheme(SectionAccent.Calendar) {
                            CalendarScreen(
                                // Tab switches, not pushes: a pushed Workout/Diary sat on the Calendar tab's own stack,
                                // so tapping Calendar restored that stack and showed Diary again - Calendar looked stuck.
                                onNavigateToWorkout = { switchTab(Destination.Workout.route) },
                                onNavigateToDiary = { switchTab(Destination.Diary.route) },
                                // Session detail's Repeat needs the Workout tab under it, so open it from that tab.
                                onOpenWorkoutSession = { sessionId ->
                                    switchTab(Destination.Workout.route)
                                    navController.navigate(Destination.WorkoutSession.routeFor(sessionId))
                                },
                                // Meals on that date (#69): the tab reads the date from its entry once, then clears it.
                                onOpenMeals = { dateKey ->
                                    switchTab(Destination.Meals.route)
                                    navController.currentBackStackEntry?.savedStateHandle?.set(Destination.Meals.KEY_OPEN_DATE, dateKey)
                                }
                            )
                        }
                    }
                    composable(Destination.Workout.route) { entry ->
                        val startTemplate by entry.savedStateHandle
                            .getStateFlow<String?>(Destination.Workout.KEY_START_TEMPLATE, null).collectAsState()
                        SectionTheme(SectionAccent.Workout) {
                            WorkoutScreen(
                                onOpenSession = { navController.navigate(Destination.WorkoutSession.routeFor(it.id)) },
                                startTemplateId = startTemplate,
                                onStartHandled = { entry.savedStateHandle[Destination.Workout.KEY_START_TEMPLATE] = null },
                                onOpenCourse = { navController.navigate(Destination.WorkoutCourse.routeFor(it)) },
                                onOpenRoutine = { navController.navigate(Destination.WorkoutMobilityRoutine.routeFor(it)) },
                                activePanel = workoutPanel,
                                onClosePanel = { workoutPanel = null },
                                onBackDuringWorkout = { switchTab(Destination.Home.route) }
                            )
                        }
                    }
                    composable(
                        Destination.WorkoutCourse.route,
                        arguments = listOf(navArgument(Destination.WorkoutCourse.ARG_COURSE_ID) { type = NavType.StringType })
                    ) { entry ->
                        val courseId = entry.arguments?.getString(Destination.WorkoutCourse.ARG_COURSE_ID).orEmpty()
                        val workoutEntry = remember(entry) { navController.getBackStackEntry(Destination.Workout.route) }
                        val cardio = cardioViewModel(owner = workoutEntry)
                        val courseRun = courseRunViewModel(owner = workoutEntry)
                        val list by cardio.list.collectAsState()
                        val endMessage by courseRun.endMessage.collectAsState()
                        SectionTheme(SectionAccent.Workout) {
                            CourseDetailScreen(
                                detail = remember(courseId, list.prefs, distance) { cardio.detail(courseId, list.prefs, distance) },
                                endMessage = endMessage,
                                onEndMessageShown = courseRun::clearEndMessage,
                                onBack = { navController.popBackStack() },
                                onSelectScene = cardio::selectScene,
                                onStepGoalChange = cardio::setStepGoal,
                                onLowerStepGoal = cardio::lowerStepGoal,
                                onRaiseStepGoal = cardio::raiseStepGoal,
                                onStart = { stepGoal ->
                                    // The goal on screen, in case the typed one hasn't reached the saved prefs yet.
                                    courseRun.start(courseId, stepGoal?.let { list.prefs.copy(stepGoal = it) } ?: list.prefs)
                                    navController.navigate(Destination.WorkoutCourseRun.route)
                                }
                            )
                        }
                    }
                    composable(
                        Destination.WorkoutMobilityRoutine.route,
                        arguments = listOf(navArgument(Destination.WorkoutMobilityRoutine.ARG_ROUTINE_ID) { type = NavType.StringType })
                    ) { entry ->
                        val routineId = entry.arguments?.getString(Destination.WorkoutMobilityRoutine.ARG_ROUTINE_ID)
                        val workoutEntry = remember(entry) { navController.getBackStackEntry(Destination.Workout.route) }
                        val routines by mobilityViewModel(owner = workoutEntry).routines.collectAsState()
                        SectionTheme(SectionAccent.Workout) {
                            MobilityRoutineScreen(
                                routine = routines.firstOrNull { it.id == routineId },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(Destination.WorkoutCourseRun.route) { entry ->
                        LaunchedEffect(Unit) { plan.markWorkoutStarted() }
                        val workoutEntry = remember(entry) { navController.getBackStackEntry(Destination.Workout.route) }
                        val cardio = cardioViewModel(owner = workoutEntry)
                        val courseRun = courseRunViewModel(owner = workoutEntry)
                        val list by cardio.list.collectAsState()
                        val run by courseRun.run.collectAsState()
                        val endDialogOpen by courseRun.endDialogOpen.collectAsState()
                        // Ended (or nothing running after process death): back to the course detail.
                        LaunchedEffect(run == null) {
                            if (run == null) navController.popBackStack()
                        }
                        run?.let { current ->
                            CourseRunScreen(
                                run = current,
                                scene = list.prefs.scene,
                                endDialogOpen = endDialogOpen,
                                onNextScene = {
                                    val scenes = Scene.entries
                                    cardio.selectScene(scenes[(scenes.indexOf(list.prefs.scene) + 1) % scenes.size])
                                },
                                onTogglePause = courseRun::togglePause,
                                onSkip = courseRun::skip,
                                onEnd = courseRun::openEndDialog,
                                onDismissEnd = courseRun::dismissEndDialog,
                                onConfirmEnd = courseRun::end,
                                onAddFiveMinutes = courseRun::addFiveMinutes,
                                onCoolDownNow = courseRun::coolDownNow,
                                onAddCoolDownMinutes = courseRun::addCoolDownMinutes,
                                onAdjustSpeed = { faster -> courseRun.adjustSpeed(faster, distance) }
                            )
                        }
                    }
                    composable(
                        Destination.WorkoutSession.route,
                        arguments = listOf(navArgument(Destination.WorkoutSession.ARG_SESSION_ID) { type = NavType.StringType })
                    ) { entry ->
                        // Repeat starts the workout in the Workout tab's own StrengthViewModel, so it opens there.
                        val workoutEntry = remember(entry) { navController.getBackStackEntry(Destination.Workout.route) }
                        val strengthViewModel = strengthViewModel(owner = workoutEntry)
                        val defaultRestSeconds by settingsViewModel().defaultRestSeconds.collectAsState()
                        SectionTheme(SectionAccent.Workout) {
                            SessionDetailScreen(
                                onBack = { navController.popBackStack() },
                                onRepeat = { session, template ->
                                    strengthViewModel.repeatSession(session, template, defaultRestSeconds)
                                    navController.popBackStack(Destination.Workout.route, inclusive = false)
                                }
                            )
                        }
                    }
                    composable(Destination.Meals.route) { entry ->
                        val openDate by entry.savedStateHandle.getStateFlow<String?>(Destination.Meals.KEY_OPEN_DATE, null).collectAsState()
                        SectionTheme(SectionAccent.Meals) {
                            MealsScreen(
                                onOpenWeekPlan = { navController.navigate(Destination.MealsWeek.route) },
                                onOpenShoppingList = { navController.navigate(Destination.MealsShopping.routeFor(it)) },
                                openDate = openDate,
                                onOpenDateHandled = { entry.savedStateHandle[Destination.Meals.KEY_OPEN_DATE] = null }
                            )
                        }
                    }
                    composable(Destination.Diary.route) { entry ->
                        val openGoals by entry.savedStateHandle
                            .getStateFlow(Destination.Diary.KEY_OPEN_GOALS, false).collectAsState()
                        SectionTheme(SectionAccent.Diary) {
                            DiaryScreen(
                                openGoals = openGoals,
                                onOpenGoalsHandled = { entry.savedStateHandle[Destination.Diary.KEY_OPEN_GOALS] = false }
                            )
                        }
                    }
                    composable(Destination.Account.route) {
                        val signOutState by authViewModel.signOutState.collectAsState()
                        val passwordState by authViewModel.passwordChangeState.collectAsState()
                        NeutralTheme {
                            AccountDetailsScreen(
                                profile = profile,
                                onBack = { navController.popBackStack() },
                                signOutState = signOutState,
                                onSignOut = authViewModel::signOut,
                                onSignOutAnyway = authViewModel::signOutAnyway,
                                onStaySignedIn = authViewModel::staySignedIn,
                                passwordState = passwordState,
                                onChangePassword = authViewModel::changePassword,
                                onPasswordClosed = authViewModel::closePasswordChange
                            )
                        }
                    }
                    composable(Destination.Support.route) {
                        NeutralTheme { SupportScreen(onBack = { navController.popBackStack() }) }
                    }
                    // Help and About (#104).
                    composable(Destination.Faq.route) {
                        NeutralTheme {
                            ComingSoonScreen(
                                title = stringResource(R.string.help_faq),
                                icon = Icons.Outlined.Quiz,
                                text = stringResource(R.string.faq_text),
                                onBack = { navController.popBackStack() },
                                onContact = { navController.navigate(Destination.Contact.route) }
                            )
                        }
                    }
                    composable(Destination.Terms.route) {
                        NeutralTheme {
                            ComingSoonScreen(
                                title = stringResource(R.string.about_terms),
                                icon = Icons.Outlined.Description,
                                text = stringResource(R.string.terms_text),
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(Destination.Privacy.route) {
                        NeutralTheme {
                            ComingSoonScreen(
                                title = stringResource(R.string.about_privacy),
                                icon = Icons.Outlined.Shield,
                                text = stringResource(R.string.privacy_text),
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    composable(Destination.Contact.route) {
                        NeutralTheme { ContactScreen(email = profile?.email.orEmpty(), onBack = { navController.popBackStack() }) }
                    }
                    composable(Destination.ReportProblem.route) {
                        NeutralTheme { ReportProblemScreen(onBack = { navController.popBackStack() }) }
                    }
                    composable(Destination.Settings.route) {
                        NeutralTheme {
                            SettingsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenSection = { navController.navigate(Destination.SettingsSectionPage.routeFor(it.key)) },
                                onOpenTerms = { navController.navigate(Destination.Terms.route) },
                                onOpenPrivacy = { navController.navigate(Destination.Privacy.route) },
                                // The tour (#167) walks the tabs from Home, so leave Settings first.
                                onOpenTour = {
                                    navController.popBackStack(Destination.Home.route, inclusive = false)
                                    tour.replay()
                                }
                            )
                        }
                    }
                    composable(
                        Destination.SettingsSectionPage.route,
                        arguments = listOf(navArgument(Destination.SettingsSectionPage.ARG_SECTION) { type = NavType.StringType })
                    ) { entry ->
                        val section = SettingsSection.fromKey(entry.arguments?.getString(Destination.SettingsSectionPage.ARG_SECTION))
                        NeutralTheme {
                            if (section == null) {
                                // An unknown section key can't come from the app itself; just go back.
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            } else {
                                SettingsSectionScreen(section = section, onBack = { navController.popBackStack() })
                            }
                        }
                    }
                    composable(Destination.MealsWeek.route) {
                        SectionTheme(SectionAccent.Meals) {
                            MealsWeekScreen(
                                onBack = { navController.popBackStack() },
                                onOpenShoppingList = { navController.navigate(Destination.MealsShopping.routeFor(it)) }
                            )
                        }
                    }
                    composable(
                        Destination.MealsShopping.route,
                        arguments = listOf(navArgument(Destination.MealsShopping.ARG_DATE) { type = NavType.StringType })
                    ) { entry ->
                        val dayInWeek = entry.arguments?.getString(Destination.MealsShopping.ARG_DATE) ?: LocalDate.now().toString()
                        SectionTheme(SectionAccent.Meals) {
                            ShoppingListScreen(dayInWeek = dayInWeek, onBack = { navController.popBackStack() })
                        }
                    }
                }
                LaunchedEffect(tourStep) {
                    tourStep?.let { step ->
                        switchTab(step.destination.route)
                        navController.popBackStack(step.destination.route, inclusive = false)
                    }
                }
            }
        }
    }

    tourStep?.let { step ->
        TourPopup(
            step = step,
            onBack = tour::back,
            onNext = tour::next,
            onClose = {
                tour.close()
                switchTab(Destination.Home.route)
            }
        )
    }
}

private val TourStep.destination: Destination
    get() = when (this) {
        TourStep.HOME -> Destination.Home
        TourStep.CALENDAR -> Destination.Calendar
        TourStep.WORKOUT -> Destination.Workout
        TourStep.MEALS -> Destination.Meals
        TourStep.DIARY -> Destination.Diary
    }
