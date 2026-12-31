package app.theone.android.frontend.dashboard

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.backend.auth.UserProfile
import app.theone.android.backend.dashboard.DashboardUi
import app.theone.android.backend.dashboard.guides.GuideCardUi
import app.theone.android.backend.dashboard.guides.NutritionText
import app.theone.android.backend.dashboard.guides.NutritionViewModel
import app.theone.android.backend.dashboard.guides.TipCardUi
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.backend.diary.goals.GoalViewModel
import app.theone.android.backend.diary.journal.DiaryViewModel
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.backend.workout.sessions.StrengthViewModel
import app.theone.android.frontend.dashboard.components.GoalsCard
import app.theone.android.frontend.dashboard.components.SnapshotTile
import app.theone.android.frontend.dashboard.components.TodayCard
import app.theone.android.frontend.dashboard.components.TopBar
import app.theone.android.frontend.dashboard.components.UpNextCard
import app.theone.android.frontend.dashboard.components.WeekCard
import app.theone.android.frontend.dashboard.guides.GuidesSection
import app.theone.android.frontend.dashboard.guides.TipCard
import app.theone.android.frontend.dashboard.guides.nutritionViewModel
import app.theone.android.frontend.meals.mealsViewModel
import app.theone.android.frontend.shared.theme.HomeColors
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.workout.planner.trainingPlanViewModel
import app.theone.android.frontend.workout.strengthViewModel
import java.time.LocalDate
import java.time.LocalDateTime

// Home dashboard (#82, design_handoff_home_dashboard 3a / 3b). Reads each section through its own ViewModel;
// DashboardUi.build turns that into what the cards say. The avatar opens the profile drawer (OneNavHost).

@Composable
fun DashboardScreen(
    profile: UserProfile?,
    onAvatarClick: () -> Unit,
    onStartWorkout: (templateId: String) -> Unit = {},
    onOpenMeals: (dateKey: String) -> Unit = {},
    onOpenDiary: () -> Unit = {},
    onOpenGoals: () -> Unit = {},
    onOpenGuide: (guideId: String) -> Unit = {},
    mealsViewModel: MealsViewModel = mealsViewModel(),
    planViewModel: TrainingPlanViewModel = trainingPlanViewModel(),
    strengthViewModel: StrengthViewModel = strengthViewModel(),
    diaryViewModel: DiaryViewModel = viewModel(),
    goalViewModel: GoalViewModel = viewModel(),
    nutritionViewModel: NutritionViewModel = nutritionViewModel()
) {
    val mealsDay by mealsViewModel.day.collectAsState()
    val mealSettings by mealsViewModel.mealSettings.collectAsState()
    val plan by planViewModel.snapshot.collectAsState()
    val sessions by strengthViewModel.sessions.collectAsState()
    val entries by diaryViewModel.entries.collectAsState()
    val goals by goalViewModel.todayGoals.collectAsState()
    LifecycleResumeEffect(goalViewModel) {
        goalViewModel.refreshDay()
        onPauseOrDispose { }
    }
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)

    val units = LocalUnits.current
    val ui = remember(mealsDay, mealSettings, plan, sessions, entries, goals, profile, is24Hour, units) {
        DashboardUi.build(
            now = LocalDateTime.now(),
            displayName = profile?.name.orEmpty(),
            mealsDay = mealsDay,
            mealSettings = mealSettings,
            plan = plan,
            sessions = sessions,
            diaryEntries = entries,
            goals = goals,
            is24Hour = is24Hour,
            units = units
        )
    }

    // Tips and guides (#94): a training day for the tip order is a planned workout (the date line's "Training day")
    // or a Meals training day (a logged workout, or the day switched off rest).
    val trainingDay = plan?.plannedToday == true || mealsDay.isTrainingDay
    val tipIndex by nutritionViewModel.tipIndex.collectAsState()
    val savedTips by nutritionViewModel.savedTipIds.collectAsState()
    val nutrition = remember(tipIndex, savedTips, trainingDay, onOpenGuide) {
        val content = nutritionViewModel.content
        NutritionCards(
            tip = NutritionText.tipCard(content.tips, LocalDate.now(), trainingDay, tipIndex, savedTips),
            guides = NutritionText.guideCards(content.guides),
            onToggleTip = nutritionViewModel::toggleTipSaved,
            onNextTip = nutritionViewModel::nextTip,
            onOpenGuide = onOpenGuide
        )
    }

    DashboardScreenContent(
        ui = ui,
        nutrition = nutrition,
        profile = profile,
        onAvatarClick = onAvatarClick,
        onTapGlass = mealsViewModel::tapWaterGlass,
        onStartWorkout = onStartWorkout,
        onOpenMeals = { onOpenMeals(mealsViewModel.todayKey) },
        onOpenDiary = onOpenDiary,
        onOpenGoals = onOpenGoals,
        onSetDone = goalViewModel::setDone
    )
}

/** The tip card and guides row with their actions - kept together so the column's signature stays short. */
private class NutritionCards(
    val tip: TipCardUi?,
    val guides: List<GuideCardUi>,
    val onToggleTip: (String) -> Unit,
    val onNextTip: () -> Unit,
    val onOpenGuide: (String) -> Unit
)

@Composable
private fun DashboardScreenContent(
    ui: DashboardUi,
    nutrition: NutritionCards,
    profile: UserProfile?,
    onAvatarClick: () -> Unit,
    onTapGlass: (Int) -> Unit,
    onStartWorkout: (String) -> Unit,
    onOpenMeals: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenGoals: () -> Unit,
    onSetDone: (CheckItem, Boolean) -> Unit
) {
    // Texts here set only fontSize; without this they'd keep bodyLarge's 24sp line height, which spreads
    // the 13sp macro rows and tile summaries far wider than the handover. Unspecified = the font's own.
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified)) {
        DashboardColumn(ui, nutrition, profile, onAvatarClick, onTapGlass, onStartWorkout, onOpenMeals, onOpenDiary, onOpenGoals, onSetDone)
    }
}

@Composable
private fun DashboardColumn(
    ui: DashboardUi,
    nutrition: NutritionCards,
    profile: UserProfile?,
    onAvatarClick: () -> Unit,
    onTapGlass: (Int) -> Unit,
    onStartWorkout: (String) -> Unit,
    onOpenMeals: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenGoals: () -> Unit,
    onSetDone: (CheckItem, Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(HomeColors.Surface)) {
        TopBar(ui.greeting, ui.dateLine, profile, onAvatarClick)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { TodayCard(ui.today, onTapGlass) }
            ui.upNext?.let { upNext -> item { UpNextCard(upNext, onStartWorkout) } }
            item { WeekCard(ui.week) }
            item {
                // Both tiles as tall as the taller one when a summary wraps.
                Row(modifier = Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val tile = Modifier.weight(1f).fillMaxHeight()
                    SnapshotTile("Meals", ui.mealsLine, Icons.Outlined.Restaurant, HomeColors.Meals, onOpenMeals, tile)
                    SnapshotTile("Diary", ui.diaryLine, Icons.Outlined.Book, HomeColors.Diary, onOpenDiary, tile)
                }
            }
            item { GoalsCard(ui.goals, onSetDone, onOpenGoals) }
            nutrition.tip?.let { tip ->
                item { TipCard(tip, onToggleSave = { nutrition.onToggleTip(tip.id) }, onNext = nutrition.onNextTip) }
            }
            if (nutrition.guides.isNotEmpty()) {
                item {
                    // See all opens the first guide until a guide list is designed (handover).
                    GuidesSection(
                        cards = nutrition.guides,
                        onOpenGuide = nutrition.onOpenGuide,
                        onSeeAll = { nutrition.onOpenGuide(nutrition.guides.first().id) }
                    )
                }
            }
        }
    }
}

private fun previewUi(): DashboardUi = DashboardUi.build(
    now = LocalDateTime.of(2026, 11, 25, 9, 41),
    displayName = "Claudia Marques",
    mealsDay = app.theone.android.backend.meals.MealsDay(date = "2026-11-25", waterGlasses = 5),
    mealSettings = app.theone.android.backend.database.meals.dto.MealSettings(),
    plan = null,
    sessions = emptyList(),
    diaryEntries = emptyList(),
    goals = emptyList()
)

@Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    NeutralTheme {
        DashboardScreenContent(
            ui = previewUi(),
            nutrition = NutritionCards(
                tip = TipCardUi("p", "Tip · Protein", "Spread protein across the day.", "1 of 5", saved = false),
                guides = listOf(GuideCardUi("g", "Protein basics", "4 min read", GuideAccent.MEALS, "restaurant")),
                onToggleTip = {},
                onNextTip = {},
                onOpenGuide = {}
            ),
            profile = UserProfile(name = "Claudia Marques", email = "claudia@example.com"),
            onAvatarClick = {},
            onTapGlass = {},
            onStartWorkout = {},
            onOpenMeals = {},
            onOpenDiary = {},
            onOpenGoals = {},
            onSetDone = { _, _ -> }
        )
    }
}
