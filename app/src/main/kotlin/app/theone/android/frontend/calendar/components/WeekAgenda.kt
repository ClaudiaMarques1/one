package app.theone.android.frontend.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.calendar.DayActivity
import app.theone.android.backend.workout.cardio.summary
import app.theone.android.frontend.calendar.CalendarDateLabels
import app.theone.android.frontend.calendar.mealsCardTitle
import app.theone.android.frontend.calendar.mealsKcalLabel
import app.theone.android.frontend.calendar.weekSummaryLabel
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.utils.LocalUnits

private val C = CalendarColors

@Composable
internal fun WeekStrip(
    weekKeys: List<String>,
    selectedDate: String,
    todayKey: String,
    dayByDate: Map<String, DayActivity>,
    onSelectDate: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weekKeys.forEach { dateKey ->
            WeekStripColumn(
                modifier = Modifier.weight(1f),
                dateKey = dateKey,
                isSelected = dateKey == selectedDate,
                isToday = dateKey == todayKey,
                isFuture = dateKey > todayKey,
                activity = dayByDate[dateKey],
                onClick = { onSelectDate(dateKey) }
            )
        }
    }
}

@Composable
private fun WeekStripColumn(
    modifier: Modifier,
    dateKey: String,
    isSelected: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    activity: DayActivity?,
    onClick: () -> Unit
) {
    val day = dateKey.substringAfterLast("-").toInt()
    val circleBackground = if (isSelected) C.AccentSolid else Color.Transparent
    val circleBorder = if (isToday && !isSelected) 1.5.dp else 0.dp
    val numberColor = when {
        isSelected -> C.OnAccentSolid
        isToday -> C.AccentOnContainer
        isFuture -> C.SecondaryText
        else -> C.OnSurface
    }
    val numberWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = CalendarDateLabels.shortWeekdayLabel(dateKey).take(3),
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.SecondaryText)
        )
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(circleBackground, CircleShape)
                .then(if (circleBorder > 0.dp) Modifier.border(circleBorder, C.AccentSolid, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(text = day.toString(), style = TextStyle(fontSize = 16.sp, fontWeight = numberWeight, color = numberColor))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (activity?.sessions?.isNotEmpty() == true || activity?.cardio?.isNotEmpty() == true) ActivityDot(C.WorkoutDot)
            if (activity?.diary != null) ActivityDot(C.DiaryDot)
            if (activity?.meals?.isNotEmpty() == true) ActivityDot(C.MealDot)
        }
    }
}

@Composable
private fun ActivityDot(color: Color) {
    Box(modifier = Modifier.size(5.dp).background(color, CircleShape))
}

@Composable
internal fun WeekAgendaSection(
    weekKeys: List<String>,
    selectedDate: String,
    todayKey: String,
    dayByDate: Map<String, DayActivity>,
    onSelectRow: (String) -> Unit
) {
    val workoutCount = weekKeys.sumOf { (dayByDate[it]?.sessions?.size ?: 0) + (dayByDate[it]?.cardio?.size ?: 0) }
    val diaryCount = weekKeys.count { dayByDate[it]?.diary != null }
    val mealDays = weekKeys.count { dayByDate[it]?.meals?.isNotEmpty() == true }

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 24.dp, end = 24.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text("This week", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.BodySecondary))
        Text(weekSummaryLabel(workoutCount, diaryCount, mealDays), style = TextStyle(fontSize = 13.sp, color = C.SecondaryText))
    }

    Column(
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        weekKeys.forEach { dateKey ->
            AgendaRow(
                dateKey = dateKey,
                isSelected = dateKey == selectedDate,
                isToday = dateKey == todayKey,
                isFuture = dateKey > todayKey,
                activity = dayByDate[dateKey],
                onClick = { onSelectRow(dateKey) }
            )
        }
    }
}

@Composable
private fun AgendaRow(
    dateKey: String,
    isSelected: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    activity: DayActivity?,
    onClick: () -> Unit
) {
    val day = dateKey.substringAfterLast("-").toInt()
    val dayNumberColor = when {
        isToday -> C.AccentOnContainer
        isFuture -> C.SecondaryText
        else -> C.OnSurface
    }
    val background = if (isSelected) C.AccentContainer else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                CalendarDateLabels.shortWeekdayLabel(dateKey).take(3),
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.SecondaryText)
            )
            Text(day.toString(), style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = dayNumberColor))
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val sessions = activity?.sessions.orEmpty()
            val diary = activity?.diary
            val isPast = !isToday && !isFuture
            val hasItems = activity?.hasAnything == true

            sessions.forEach { session ->
                AgendaItem(
                    background = C.WorkoutTint,
                    icon = Icons.Filled.FitnessCenter,
                    iconTint = C.WorkoutInk,
                    title = session.templateName,
                    subtitle = "${session.exercises.size} exercises · ${session.exercises.sumOf { it.sets.size }} sets"
                )
            }
            activity?.cardio.orEmpty().forEach { cardio ->
                AgendaItem(
                    background = C.WorkoutTint,
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    iconTint = C.WorkoutInk,
                    title = cardio.courseName,
                    subtitle = cardio.summary(LocalUnits.current.distance)
                )
            }
            if (diary != null) {
                AgendaItem(
                    background = C.DiaryTint,
                    icon = Icons.Filled.Book,
                    iconTint = C.DiaryInk,
                    title = "Diary · ${diary.mood}",
                    subtitle = "Energy ${diary.energyLevel}/10 · Sleep ${diary.sleepHours} h"
                )
            }
            if (activity != null && activity.meals.isNotEmpty()) {
                AgendaItem(
                    background = C.MealTint,
                    icon = Icons.Filled.Restaurant,
                    iconTint = C.MealInk,
                    title = mealsCardTitle(activity.meals.size, activity.mealsEaten, isPast),
                    subtitle = mealsKcalLabel(activity.mealsKcal, activity.mealsKcalEaten, isPast, LocalUnits.current.energy)
                )
            }
            if (!hasItems) {
                Text(
                    text = if (isFuture) "Upcoming" else "Rest day",
                    style = TextStyle(fontSize = 14.sp, color = C.Hint)
                )
            }
        }

        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = C.ChevronWeak, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AgendaItem(background: Color, icon: ImageVector, iconTint: Color, title: String, subtitle: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(32.dp).background(background, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(
                title,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(subtitle, style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
        }
    }
}
