package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.WeekCell
import app.theone.android.backend.dashboard.WeekCellLook
import app.theone.android.backend.dashboard.WeekUi
import app.theone.android.frontend.shared.theme.HomeColors

@Composable
internal fun WeekCard(week: WeekUi) {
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
