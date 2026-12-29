package app.theone.android.frontend.dashboard

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.R
import app.theone.android.backend.auth.UserProfile
import app.theone.android.backend.dashboard.CalorieRing
import app.theone.android.backend.dashboard.DashboardText
import app.theone.android.backend.dashboard.DashboardUi
import app.theone.android.backend.dashboard.GoalRows
import app.theone.android.backend.dashboard.MacroUi
import app.theone.android.backend.dashboard.TodayUi
import app.theone.android.backend.dashboard.UpNextUi
import app.theone.android.backend.dashboard.WeekCell
import app.theone.android.backend.dashboard.WeekCellLook
import app.theone.android.backend.dashboard.WeekUi
import app.theone.android.backend.dashboard.guides.GuideCardUi
import app.theone.android.backend.dashboard.guides.NutritionText
import app.theone.android.backend.dashboard.guides.NutritionViewModel
import app.theone.android.backend.dashboard.guides.TipCardUi
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.backend.diary.goals.GoalViewModel
import app.theone.android.backend.diary.journal.DiaryViewModel
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.backend.workout.sessions.StrengthViewModel
import app.theone.android.frontend.dashboard.guides.GuidesSection
import app.theone.android.frontend.dashboard.guides.TipCard
import app.theone.android.frontend.dashboard.guides.nutritionViewModel
import app.theone.android.frontend.meals.mealsViewModel
import app.theone.android.frontend.shared.ProfileAvatar
import app.theone.android.frontend.shared.theme.HomeAccent
import app.theone.android.frontend.shared.theme.HomeColors
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.utils.profileInitials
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
    val goals by goalViewModel.goals.collectAsState()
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
        onOpenGoals = onOpenGoals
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

private val CardShape = RoundedCornerShape(20.dp)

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
    onOpenGoals: () -> Unit
) {
    // Texts here set only fontSize; without this they'd keep bodyLarge's 24sp line height, which spreads
    // the 13sp macro rows and tile summaries far wider than the handover. Unspecified = the font's own.
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = TextUnit.Unspecified)) {
        DashboardColumn(ui, nutrition, profile, onAvatarClick, onTapGlass, onStartWorkout, onOpenMeals, onOpenDiary, onOpenGoals)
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
    onOpenGoals: () -> Unit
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
            item { GoalsCard(ui.goals, onOpenGoals) }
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

@Composable
private fun TopBar(greeting: String, dateLine: String, profile: UserProfile?, onAvatarClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val openProfile = stringResource(R.string.dashboard_open_profile)
        // 40dp avatar in a 48dp touch target.
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = openProfile, role = Role.Button, onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            ProfileAvatar(
                photoUrl = profile?.photoUrl,
                initials = profileInitials(profile?.name.orEmpty(), profile?.email.orEmpty()),
                size = 40.dp,
                initialsSize = 15.sp
            )
        }
        Column {
            Text(
                greeting,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = HomeColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(dateLine, fontSize = 14.sp, color = HomeColors.SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun HomeCard(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(16.dp), content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(HomeColors.Card)
            .border(1.dp, HomeColors.Border, CardShape)
            .padding(padding)
    ) { content() }
}

@Composable
private fun CardHeader(title: String, trailing: String?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, fontSize = 13.sp, color = HomeColors.SecondaryText)
    }
}

@Composable
private fun TodayCard(today: TodayUi, onTapGlass: (Int) -> Unit) {
    HomeCard {
        CardHeader("Today", today.note)
        Row(modifier = Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CalorieRingView(today.ring)
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(today.eatenLine, fontSize = 13.sp, color = HomeColors.SecondaryText)
                today.macros.forEach { MacroRow(it) }
            }
        }
        HorizontalDivider(color = HomeColors.Border, modifier = Modifier.padding(top = 16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Water", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
            Text(today.waterLine, fontSize = 13.sp, color = HomeColors.SecondaryText)
        }
        WaterRow(today.water, today.waterGoal, onTapGlass)
    }
}

@Composable
private fun CalorieRingView(ring: CalorieRing) {
    val track = HomeColors.Track
    val fill = HomeColors.Meals.fill
    Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(fill, -90f, 360f * ring.progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val over = ring.over > 0
            Text(
                DashboardText.kcal(if (over) ring.over else ring.left, LocalUnits.current.energy),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = HomeColors.OnSurface
            )
            Text(if (over) "over" else "${LocalUnits.current.energy.label} left", fontSize = 12.sp, color = HomeColors.SecondaryText)
        }
    }
}

@Composable
private fun MacroRow(macro: MacroUi) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                macro.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(macro.value, fontSize = 13.sp, color = HomeColors.SecondaryText)
        }
        Bar(macro.progress, HomeColors.Meals.fill, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Bar(progress: Float, fill: Color, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(HomeColors.Track)) {
        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(3.dp)).background(fill))
    }
}

/** One row whatever the goal (Settings, default 10): glasses shrink from the design's 36dp slot to fit. */
@Composable
private fun WaterRow(glasses: Int, goal: Int, onTapGlass: (Int) -> Unit) {
    val plus = 44.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        val slot: Dp = if (goal <= 0) 36.dp else min(36.dp, (maxWidth - plus - 8.dp) / goal)
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (n in 1..goal) {
                val filled = n <= glasses
                Box(
                    modifier = Modifier
                        .width(slot)
                        .height(44.dp)
                        .clickable(role = Role.Button) { onTapGlass(n) }
                        .semantics { contentDescription = "Glass $n of $goal" + if (filled) ", full" else ", empty" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (filled) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        tint = if (filled) HomeColors.Workout.fill else HomeColors.SecondaryText,
                        modifier = Modifier.size(slot * 26f / 36f)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(plus)
                    .clip(CircleShape)
                    .border(1.dp, HomeColors.Border, CircleShape)
                    .clickable(enabled = glasses < goal, role = Role.Button) { onTapGlass(glasses + 1) }
                    .semantics { contentDescription = "Add a glass" },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = HomeColors.OnSurface)
            }
        }
    }
}

@Composable
private fun AccentTile(icon: androidx.compose.ui.graphics.vector.ImageVector, accent: HomeAccent, size: Dp, radius: Dp) {
    Box(
        modifier = Modifier.size(size).clip(RoundedCornerShape(radius)).background(accent.tint),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent.ink, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun UpNextCard(upNext: UpNextUi, onStart: (String) -> Unit) {
    HomeCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentTile(Icons.Outlined.EventRepeat, HomeColors.Calendar, 44.dp, 14.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(upNext.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.Calendar.ink)
                Text(
                    upNext.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(upNext.detail, fontSize = 13.sp, color = HomeColors.SecondaryText)
            }
            upNext.startTemplateId?.let { id ->
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(HomeColors.Workout.fill)
                        .clickable(role = Role.Button) { onStart(id) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = HomeColors.OnAccent, modifier = Modifier.size(20.dp))
                    Text("Start", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnAccent)
                }
            }
        }
    }
}

@Composable
private fun WeekCard(week: WeekUi) {
    HomeCard {
        CardHeader("This week", week.range)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            week.cells.forEach { cell -> WeekDay(cell, Modifier.weight(1f)) }
        }
        HorizontalDivider(color = HomeColors.Border, modifier = Modifier.padding(top = 16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Stat(week.workouts, "Workouts", Modifier.weight(1f))
            Stat(week.prs, "PRs", Modifier.weight(1f))
            Stat(week.sleep, "Avg sleep", Modifier.weight(1f))
        }
        week.newBest?.let { best ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(HomeColors.Workout.tint)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = HomeColors.Workout.ink, modifier = Modifier.size(20.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("New best: ") }
                        append(best)
                    },
                    fontSize = 14.sp,
                    color = HomeColors.OnSurface
                )
            }
        }
    }
}

@Composable
private fun WeekDay(cell: WeekCell, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            cell.letter,
            fontSize = 12.sp,
            fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (cell.isToday) HomeColors.OnSurface else HomeColors.SecondaryText
        )
        Spacer(Modifier.height(8.dp))
        val workout = HomeColors.Workout
        val onSurface = HomeColors.OnSurface
        val track = HomeColors.Track
        val description = when (cell.look) {
            WeekCellLook.DONE -> "done"
            WeekCellLook.TODAY_PLANNED, WeekCellLook.PLANNED -> "planned"
            WeekCellLook.REST -> "rest"
        }
        Box(
            modifier = Modifier.size(36.dp).semantics { contentDescription = "${cell.letter} $description" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(36.dp)) {
                val r = size.minDimension / 2
                when (cell.look) {
                    WeekCellLook.DONE -> drawCircle(workout.fill, r)
                    WeekCellLook.TODAY_PLANNED -> {
                        drawCircle(workout.tint, r)
                        drawCircle(onSurface, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                    }
                    WeekCellLook.PLANNED -> drawCircle(
                        workout.fill,
                        r - 1.dp.toPx(),
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())))
                    )
                    WeekCellLook.REST -> drawCircle(track, r)
                }
            }
            when (cell.look) {
                WeekCellLook.DONE -> Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = HomeColors.OnAccent,
                    modifier = Modifier.size(18.dp)
                )
                WeekCellLook.TODAY_PLANNED, WeekCellLook.PLANNED ->
                    Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = workout.ink, modifier = Modifier.size(18.dp))
                WeekCellLook.REST -> Unit
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HomeColors.OnSurface)
        Text(label, fontSize = 12.sp, color = HomeColors.SecondaryText)
    }
}

@Composable
private fun SnapshotTile(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: HomeAccent,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(HomeColors.Card)
            .border(1.dp, HomeColors.Border, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        AccentTile(icon, accent, 40.dp, 12.dp)
        Text(
            title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = HomeColors.OnSurface,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(summary, fontSize = 13.sp, color = HomeColors.SecondaryText, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Read-only in phase 1 (#82): habits have no per-day done state yet. */
@Composable
private fun GoalsCard(goals: GoalRows, onSeeAll: () -> Unit) {
    HomeCard(padding = PaddingValues(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Goals", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
            // Always shown (user, 2026-12-11): the rows are read-only, so this is Home's way into Goals.
            Text(
                "See all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.Diary.ink,
                modifier = Modifier.clickable(role = Role.Button, onClick = onSeeAll).padding(8.dp)
            )
        }
        if (goals.habits.isEmpty()) {
            Text(
                "No habits yet",
                fontSize = 15.sp,
                color = HomeColors.SecondaryText,
                modifier = Modifier.height(48.dp).padding(top = 14.dp)
            )
        }
        goals.habits.forEach { habit ->
            Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(HomeColors.Diary.fill))
                Spacer(Modifier.width(14.dp))
                Text(habit, fontSize = 15.sp, color = HomeColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            onOpenGoals = {}
        )
    }
}
