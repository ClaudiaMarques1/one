package app.theone.android.frontend.calendar.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.calendar.ActivityType
import app.theone.android.backend.calendar.CalendarDateKeys
import app.theone.android.backend.calendar.DayActivity
import app.theone.android.backend.calendar.MonthStats
import app.theone.android.backend.calendar.cellSections
import app.theone.android.backend.calendar.monthStats
import app.theone.android.backend.diary.cycle.CycleCalendar
import app.theone.android.backend.workout.planner.DayState
import app.theone.android.frontend.calendar.CalendarDateLabels
import app.theone.android.frontend.calendar.CycleCellDot
import app.theone.android.frontend.calendar.CycleMark
import app.theone.android.frontend.calendar.CyclePeriodSwatch
import app.theone.android.frontend.calendar.CyclePredictedSwatch
import app.theone.android.frontend.calendar.CycleSummaryCard
import app.theone.android.frontend.calendar.markOn
import app.theone.android.frontend.shared.dashedBorder
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.shared.theme.DiaryInk

private val C = CalendarColors

@Composable
internal fun MonthGridSection(
    selectedDate: String,
    todayKey: String,
    firstDayOfWeek: Int,
    dayByDate: Map<String, DayActivity>,
    planStates: Map<String, DayState>,
    weekCard: @Composable () -> Unit,
    cycle: CycleCalendar?,
    onSelectDate: (String) -> Unit
) {
    val year = CalendarDateKeys.yearOf(selectedDate)
    val month = CalendarDateKeys.monthOf(selectedDate)

    MonthTotalsRow(stats = monthStats(year, month, dayByDate))
    // 6a: the cycle summary sits between the month stats and the week card.
    cycle?.let { CycleSummaryCard(it) }
    // 5a section 3, between the stat tiles and the grid.
    weekCard()

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CalendarDateLabels.weekdayLetterLabels(firstDayOfWeek).forEach { label ->
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.SecondaryText)
            )
        }
    }

    val cells = CalendarDateKeys.monthGridCells(year, month, firstDayOfWeek)
    val rows = cells.chunked(7)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowCells ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                rowCells.forEach { dateKey ->
                    Box(modifier = Modifier.weight(1f)) {
                        if (dateKey == null) {
                            Spacer(modifier = Modifier.aspectRatio(1f).height(46.dp))
                        } else {
                            MonthDayCell(
                                dateKey = dateKey,
                                isSelected = dateKey == selectedDate,
                                isToday = dateKey == todayKey,
                                isFuture = dateKey > todayKey,
                                sections = cellSectionsWithPlan(
                                    dayByDate[dateKey]?.cellSections(dateKey, todayKey).orEmpty(),
                                    planStates[dateKey]
                                ),
                                plan = planStates[dateKey],
                                cycleMark = cycle?.markOn(dateKey),
                                onClick = { onSelectDate(dateKey) }
                            )
                        }
                    }
                }
                repeat(7 - rowCells.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }

    LegendRow(showCycle = cycle != null)
}

/** 5a stat tiles: Workouts, Diary entries, Meals eaten / planned (the Best streak tile went with 5a). */
@Composable
private fun MonthTotalsRow(stats: MonthStats) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 4.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MonthTotalCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            background = C.WorkoutSoft,
            label = "Workouts"
        ) {
            Text(stats.workouts.toString(), style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = C.WorkoutInk))
        }
        MonthTotalCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            background = C.DiarySoft,
            label = "Diary entries"
        ) {
            Text(stats.diaryEntries.toString(), style = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = C.DiaryInk))
        }
        MonthTotalCard(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            background = C.MealSoft,
            label = "Meals eaten / planned"
        ) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = C.MealNumber)) {
                        append(stats.mealsEaten.toString())
                    }
                    withStyle(SpanStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = C.MealInk)) {
                        append(" / ${stats.mealsPlanned}")
                    }
                }
            )
        }
    }
}

@Composable
private fun MonthTotalCard(modifier: Modifier, background: Color, label: String, number: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .background(background, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        number()
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = label, style = TextStyle(fontSize = 12.sp, color = C.BodySecondary))
    }
}

@Composable
private fun MonthDayCell(
    dateKey: String,
    isSelected: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    sections: List<ActivityType>,
    plan: DayState?,
    cycleMark: CycleMark? = null,
    onClick: () -> Unit
) {
    val day = dateKey.substringAfterLast("-").toInt()
    // 5a outline (#78): dashed blue on a planned day, dashed grey on a missed one; the ring sits inside it.
    val outline = when (plan) {
        DayState.PLANNED -> C.WorkoutDot
        DayState.MISSED -> C.ChevronWeak
        else -> null
    }

    val borderWidth = when {
        isSelected -> 2.dp
        isToday -> 2.dp
        outline != null -> 0.dp
        isFuture -> 1.dp
        else -> 0.dp
    }
    val targetBorderColor = when {
        isSelected -> C.OnSurface
        isToday -> C.AccentSolid
        isFuture -> C.CardBorder
        else -> Color.Transparent
    }
    val borderColor by animateColorAsState(targetValue = targetBorderColor, animationSpec = tween(150), label = "dayCellBorder")

    // Future numbers stay greyer than past ones but readable (#69): the handoff's muted grey was 2.6:1 on the page
    // and 1.6:1 on a tinted cell. Secondary text on the page (5.3+), body-secondary on a tint (5.9+).
    val textColor = when {
        isFuture && sections.isNotEmpty() -> C.BodySecondary
        isFuture -> C.SecondaryText
        isToday -> C.AccentOnContainer
        else -> C.OnSurface
    }
    val fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal

    val shape = RoundedCornerShape(12.dp)
    // With a dashed outline the today / selected ring is drawn inside it (handover: ring inset 2dp).
    val ringInside = outline != null && borderWidth > 0.dp
    val base = Modifier
        .height(46.dp)
        .fillMaxWidth()
        .clip(shape)
        .clickable(onClick = onClick)
        .then(if (borderWidth > 0.dp && !ringInside) Modifier.border(borderWidth, borderColor, shape) else Modifier)

    // 5a: one diagonal band per section with activity; nothing -> grey in the past, clear from today on.
    val tints = sections.map { section ->
        when (section) {
            ActivityType.WORKOUT -> C.WorkoutTint
            ActivityType.MEAL -> C.MealTint
            ActivityType.DIARY -> C.DiaryTint
        }
    }
    val background = when {
        tints.size > 1 -> Modifier.diagonalBandsBackground(tints, 12.dp)
        tints.size == 1 -> Modifier.background(tints.single(), shape)
        isFuture -> Modifier
        else -> Modifier.background(C.EmptyCell, shape)
    }

    Box(modifier = base.then(background), contentAlignment = Alignment.Center) {
        if (outline != null) {
            // Over the tint, so the bands don't paint over it. The edge clips half the stroke: 3dp shows as 1.5dp.
            Box(Modifier.matchParentSize().dashedBorder(outline, 12.dp, width = 3.dp, dash = 4.dp, gap = 3.dp))
        }
        if (ringInside) {
            Box(Modifier.matchParentSize().padding(3.dp).border(borderWidth, borderColor, RoundedCornerShape(9.dp)))
        }
        Text(text = day.toString(), style = TextStyle(fontSize = 15.sp, fontWeight = fontWeight, color = textColor))
        cycleMark?.let { CycleCellDot(it) }
    }
}

/** A planned day (today or later) shows the workout band even before anything is logged (5a fill rule). */
private fun cellSectionsWithPlan(sections: List<ActivityType>, plan: DayState?): List<ActivityType> =
    if (plan == DayState.PLANNED && ActivityType.WORKOUT !in sections) listOf(ActivityType.WORKOUT) + sections else sections

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendRow(showCycle: Boolean = false) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp, start = 24.dp, end = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // User's order (#108): Today, Workout, Planned, then the rest as before. `Missed` was dropped (#108) -
        // missed days still get their grey dashed outline.
        LegendItem(
            swatch = { Box(Modifier.size(12.dp).border(2.dp, C.AccentSolid, RoundedCornerShape(4.dp))) },
            label = "Today"
        )
        LegendItem(swatch = { Box(Modifier.size(12.dp).background(C.WorkoutTint, RoundedCornerShape(4.dp))) }, label = "Workout")
        LegendItem(swatch = { DashedSwatch(C.WorkoutDot) }, label = "Planned")
        LegendItem(swatch = { Box(Modifier.size(12.dp).background(C.MealTint, RoundedCornerShape(4.dp))) }, label = "Meals")
        LegendItem(swatch = { Box(Modifier.size(12.dp).background(C.DiaryTint, RoundedCornerShape(4.dp))) }, label = "Diary")
        if (showCycle) {
            LegendItem(swatch = { CyclePeriodSwatch() }, label = "Period")
            LegendItem(swatch = { CyclePredictedSwatch() }, label = "Predicted")
        }
    }
    Text(
        text = "Tap a day to see what you logged or change what is planned",
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
        textAlign = TextAlign.Center,
        style = TextStyle(fontSize = 13.sp, color = C.Hint)
    )
}

/** A 12dp legend swatch with a short-dash outline (the edge clips half the 3dp stroke: 1.5dp shows). */
@Composable
private fun DashedSwatch(color: Color) {
    Box(Modifier.size(12.dp).dashedBorder(color, 4.dp, width = 3.dp, dash = 3.dp, gap = 2.dp))
}

@Composable
private fun LegendItem(swatch: @Composable () -> Unit, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        swatch()
        Text(text = label, style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
    }
}

/** Equal diagonal bands from top-left to bottom-right with hard stops, one per colour (5a month cells). */
private fun Modifier.diagonalBandsBackground(colors: List<Color>, cornerRadius: Dp): Modifier =
    this.drawWithCache {
        val stops = colors.flatMapIndexed { index, color ->
            listOf(index.toFloat() / colors.size to color, (index + 1).toFloat() / colors.size to color)
        }
        val brush = Brush.linearGradient(
            colorStops = stops.toTypedArray(),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        onDrawBehind {
            drawRoundRect(brush = brush, cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()))
        }
    }
