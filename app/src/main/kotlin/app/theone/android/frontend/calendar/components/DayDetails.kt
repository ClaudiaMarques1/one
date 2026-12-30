package app.theone.android.frontend.calendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.calendar.DayActivity
import app.theone.android.frontend.calendar.CalendarDateLabels
import app.theone.android.frontend.calendar.mealsCardTitle
import app.theone.android.frontend.shared.dashedBorder
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors

@Composable
internal fun DayDetailsSection(
    selectedDate: String,
    todayKey: String,
    activity: DayActivity,
    onOpenWorkoutSession: (String) -> Unit,
    onOpenMeals: (String) -> Unit,
    onLogWorkout: () -> Unit,
    onAddDiaryEntry: () -> Unit
) {
    Column(
        modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DayCards(
            dateKey = selectedDate,
            todayKey = todayKey,
            activity = activity,
            onOpenWorkoutSession = onOpenWorkoutSession,
            onOpenMeals = onOpenMeals,
            onLogWorkout = onLogWorkout,
            onAddDiaryEntry = onAddDiaryEntry
        )
    }
}

/** The day's cards, top to bottom as in 5a: workouts done, meals, diary - or the empty state. */
@Composable
private fun DayCards(
    dateKey: String,
    todayKey: String,
    activity: DayActivity,
    onOpenWorkoutSession: (String) -> Unit,
    onOpenMeals: (String) -> Unit,
    onLogWorkout: () -> Unit,
    onAddDiaryEntry: () -> Unit,
    showFutureEmpty: Boolean = true
) {
    activity.sessions.forEach { session ->
        WorkoutCard(session = session, onClick = { onOpenWorkoutSession(session.id) })
    }
    activity.cardio.forEach { CardioCard(it) }
    if (activity.meals.isNotEmpty()) {
        MealsCard(
            title = mealsCardTitle(activity.meals.size, activity.mealsEaten, isPast = dateKey < todayKey),
            onClick = { onOpenMeals(dateKey) }
        )
    }
    activity.diary?.let { diary -> DiaryCard(diary) }
    if (!activity.hasAnything && (showFutureEmpty || dateKey <= todayKey)) {
        EmptyDayState(
            isFuture = dateKey > todayKey,
            onLogWorkout = onLogWorkout,
            onLogMeal = { onOpenMeals(dateKey) },
            onAddDiaryEntry = onAddDiaryEntry
        )
    }
}

/** 5a day sheet: tapping a day in Month. Scrolls inside the sheet; closes on the scrim or the close button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaySheet(
    dateKey: String,
    todayKey: String,
    activity: DayActivity,
    cycleCard: @Composable () -> Unit,
    planCard: @Composable () -> Unit,
    onDismiss: () -> Unit,
    onOpenWorkoutSession: (String) -> Unit,
    onOpenMeals: (String) -> Unit,
    onLogWorkout: () -> Unit,
    onAddDiaryEntry: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = C.Surface
    ) {
        // 5a: at most 86% of the screen, scrolling inside.
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "${CalendarDateLabels.dayOfWeekFullLabel(dateKey)}, ${CalendarDateLabels.dayTitle(dateKey)}",
                        style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface),
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (dateKey == todayKey) {
                        Text(
                            "Today",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = C.AccentOnContainer),
                            modifier = Modifier
                                .background(C.AccentContainer, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = C.IconTint)
                }
            }
            // 6a: the Cycle card comes first, above the Training plan.
            cycleCard()
            // 5a card order: Training plan (or Missed) first, then what was logged.
            planCard()
            DayCards(
                dateKey = dateKey,
                todayKey = todayKey,
                activity = activity,
                // The Training plan card covers a future day (rest day -> Plan a workout).
                showFutureEmpty = false,
                onOpenWorkoutSession = onOpenWorkoutSession,
                onOpenMeals = onOpenMeals,
                onLogWorkout = onLogWorkout,
                onAddDiaryEntry = onAddDiaryEntry
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyDayState(isFuture: Boolean, onLogWorkout: () -> Unit, onLogMeal: () -> Unit, onAddDiaryEntry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .dashedBorder(C.DashedBorder, 16.dp)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isFuture) "Nothing planned for this day yet" else "Nothing logged this day",
            style = TextStyle(fontSize = 14.sp, color = C.SecondaryText),
            textAlign = TextAlign.Center
        )
        // Wraps: three buttons don't fit next to each other on most phones.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EmptyStateButton(icon = Icons.Filled.FitnessCenter, label = "Log workout", onClick = onLogWorkout)
            EmptyStateButton(icon = Icons.Filled.Restaurant, label = stringResource(R.string.calendar_log_meal), onClick = onLogMeal)
            EmptyStateButton(icon = Icons.Filled.EditNote, label = "Diary entry", onClick = onAddDiaryEntry)
        }
    }
}

@Composable
private fun EmptyStateButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.height(40.dp),
        border = BorderStroke(1.dp, C.OutlineButton),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = CalendarColors.Card),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(icon, contentDescription = null, tint = C.OnSurface, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.OnSurface))
    }
}
