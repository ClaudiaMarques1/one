package app.theone.android.frontend.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.diary.cycle.CycleCalendar
import app.theone.android.backend.diary.cycle.CycleDayAction
import app.theone.android.backend.diary.cycle.dayText
import app.theone.android.backend.diary.cycle.futureDayNote
import app.theone.android.backend.diary.cycle.summaryText
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.shared.theme.CycleColors
import java.time.LocalDate

// 6a: cycle tracking in the Calendar (design_handoff_cycle_tracking, #91). Shown only when tracking is on.

private val C = CalendarColors

/** What a month cell shows for the cycle: a filled dot on a logged period day, a ring on a predicted one. */
internal enum class CycleMark { LOGGED, PREDICTED }

internal fun CycleCalendar.markOn(dateKey: String): CycleMark? {
    val date = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: return null
    return when {
        periodDay(date) != null -> CycleMark.LOGGED
        isPredicted(date) -> CycleMark.PREDICTED
        else -> null
    }
}

/** The 6dp dot, centred, 4dp above the cell's bottom - over the tint, outline and today ring. */
@Composable
internal fun BoxScope.CycleCellDot(mark: CycleMark) {
    val modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp).size(6.dp)
    when (mark) {
        CycleMark.LOGGED -> Box(modifier.background(CycleColors.Accent, CircleShape))
        CycleMark.PREDICTED -> Box(modifier.border(1.5.dp, CycleColors.Accent, CircleShape))
    }
}

/** Legend swatches: `Period` (8dp filled dot) and `Predicted` (8dp ring), placed before `Today`. */
@Composable
internal fun CyclePeriodSwatch() {
    Box(Modifier.size(8.dp).background(CycleColors.Accent, CircleShape))
}

@Composable
internal fun CyclePredictedSwatch() {
    Box(Modifier.size(8.dp).border(1.5.dp, CycleColors.Accent, CircleShape))
}

/** The summary card between the month stats and `Training this week`. */
@Composable
internal fun CycleSummaryCard(cycle: CycleCalendar) {
    val text = cycle.summaryText()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .background(CycleColors.Tint, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = CycleColors.Accent, modifier = Modifier.size(22.dp))
        Column {
            Text(text.title, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
            Text(text.detail, style = TextStyle(fontSize = 13.sp, color = C.BodySecondary))
        }
    }
}

/** The day sheet's first card: the day's place in the cycle and what can be logged on it. */
@Composable
internal fun CycleDayCard(
    cycle: CycleCalendar,
    dateKey: String,
    onStart: (LocalDate) -> Unit,
    onEnd: (LocalDate) -> Unit,
    onRemove: (LocalDate) -> Unit
) {
    val date = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: return
    val day = cycle.dayText(date)
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(C.Card, shape)
            .border(1.dp, C.CardBorder, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(CycleColors.Tint, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = CycleColors.Accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Cycle", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.OnSurface))
                Text(day.status, style = TextStyle(fontSize = 13.sp, color = C.SecondaryText))
            }
        }
        when (day.action) {
            CycleDayAction.START -> StartButton(day.startLabel, enabled = true) { onStart(date) }
            CycleDayAction.FUTURE -> {
                StartButton(day.startLabel, enabled = false) {}
                Text(futureDayNote(cycle.cycleLength), style = TextStyle(fontSize = 13.sp, color = C.SecondaryText))
            }
            CycleDayAction.REMOVE -> TextButton(onClick = { onRemove(date) }, modifier = Modifier.height(40.dp)) {
                Text("Remove this period", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = CycleColors.Accent))
            }
            CycleDayAction.END -> OutlinedButton(
                onClick = { onEnd(date) },
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                border = BorderStroke(1.dp, C.OutlineButton)
            ) {
                Icon(Icons.Filled.EventAvailable, contentDescription = null, tint = C.OnSurface, modifier = Modifier.size(18.dp))
                Text(
                    "Period ended this day",
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.OnSurface),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            CycleDayAction.NONE -> Unit
        }
    }
}

@Composable
private fun StartButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.height(40.dp),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = CycleColors.Accent,
            contentColor = CycleColors.OnAccent,
            disabledContainerColor = CycleColors.DisabledFill,
            disabledContentColor = CycleColors.DisabledText
        )
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(label, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium), modifier = Modifier.padding(start = 6.dp))
    }
}
