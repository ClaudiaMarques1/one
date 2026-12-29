package app.theone.android.frontend.calendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.StrengthExercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.workout.cardio.summary
import app.theone.android.frontend.calendar.exerciseSummaryLabel
import app.theone.android.frontend.diary.journal.bodyPartLabels
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.utils.LocalUnits
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private val C = CalendarColors

@Composable
internal fun WorkoutCard(session: StrengthSession, onClick: () -> Unit) {
    val totalSets = session.exercises.sumOf { it.sets.size }
    val volumeKg = session.exercises.sumOf { exercise -> exercise.sets.sumOf { it.reps * it.weightKg } }
    val unit = LocalUnits.current.weight
    val volumeLabel = NumberFormat.getIntegerInstance(Locale.getDefault()).format(unit.fromKg(volumeKg).roundToLong())

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CalendarColors.Card, RoundedCornerShape(16.dp))
            .border(1.dp, C.CardBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp).background(C.WorkoutTint, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = C.WorkoutInk, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(session.templateName, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Text(
                    "${session.exercises.size} exercises · $totalSets sets · $volumeLabel ${unit.label}",
                    style = TextStyle(fontSize = 13.sp, color = C.SecondaryText)
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = C.ChevronStrong, modifier = Modifier.size(20.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(C.InnerDivider))

        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
            session.exercises.forEach { exercise -> ExerciseRow(exercise) }
        }
    }
}

/** A saved cardio course (#85). No detail screen is designed for it, so it doesn't open anything. */
@Composable
internal fun CardioCard(session: CardioSession) {
    val units = LocalUnits.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CalendarColors.Card, RoundedCornerShape(16.dp))
            .border(1.dp, C.CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).background(C.WorkoutTint, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, tint = C.WorkoutInk, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(session.courseName, style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
            Text(
                "${session.summary(units.distance)} · ${units.energy.fromKcal(session.kcal)} ${units.energy.label}",
                style = TextStyle(fontSize = 13.sp, color = C.SecondaryText)
            )
        }
    }
}

@Composable
private fun ExerciseRow(exercise: StrengthExercise) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(exercise.name, style = TextStyle(fontSize = 14.sp, color = C.OnSurface))
        Text(exerciseSummaryLabel(exercise.sets, LocalUnits.current.weight), style = TextStyle(fontSize = 14.sp, color = C.SecondaryText))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiaryCard(diary: DiaryEntry) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CalendarColors.Card, RoundedCornerShape(16.dp))
            .border(1.dp, C.CardBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(40.dp).background(C.DiaryTint, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Book, contentDescription = null, tint = C.DiaryInk, modifier = Modifier.size(22.dp))
            }
            Text(
                "Diary entry",
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile(modifier = Modifier.weight(1f), label = "Mood") {
                Text(diary.mood, style = TextStyle(fontSize = 22.sp))
            }
            StatTile(modifier = Modifier.weight(1f), label = "Energy") {
                Text("${diary.energyLevel}/10", style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(CalendarColors.ProgressTrack, RoundedCornerShape(2.dp))) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = (diary.energyLevel.coerceIn(0, 10)) / 10f)
                            .height(4.dp)
                            .background(C.DiaryDot, RoundedCornerShape(2.dp))
                    )
                }
            }
            StatTile(modifier = Modifier.weight(1f), label = "Sleep") {
                Text("${diary.sleepHours} h", style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
            }
        }

        if (diary.sorePartIds.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Sore", style = TextStyle(fontSize = 12.sp, color = C.SecondaryText), modifier = Modifier.padding(end = 2.dp))
                diary.sorePartIds.distinct().forEach { partId ->
                    Box(
                        modifier = Modifier
                            .border(1.dp, C.ChipBorder, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(bodyPartLabels[partId] ?: partId, style = TextStyle(fontSize = 12.sp, color = C.BodySecondary))
                    }
                }
            }
        }

        if (diary.reflection.isNotBlank()) {
            Text(
                diary.reflection,
                style = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, color = C.BodySecondary),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: String, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .background(C.StatTile, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, style = TextStyle(fontSize = 12.sp, color = C.SecondaryText))
        Spacer(modifier = Modifier.height(4.dp))
        content()
    }
}

/** 5a Meals card: "1 of 4 meals eaten" / "3 meals logged"; opens Meals on that date. */
@Composable
internal fun MealsCard(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CalendarColors.Card, RoundedCornerShape(16.dp))
            .border(1.dp, C.CardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).background(C.MealTint, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = C.MealInk, modifier = Modifier.size(22.dp))
        }
        Text(
            title,
            style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface),
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = C.ChevronStrong, modifier = Modifier.size(20.dp))
    }
}
