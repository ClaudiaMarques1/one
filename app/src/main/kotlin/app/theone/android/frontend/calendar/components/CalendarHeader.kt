package app.theone.android.frontend.calendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.calendar.CalendarDateKeys
import app.theone.android.backend.calendar.CalendarView
import app.theone.android.frontend.calendar.CalendarDateLabels
import app.theone.android.frontend.shared.GuideInfoButton
import app.theone.android.frontend.shared.GuideSection
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.utils.LocalWeekStart

private val C = CalendarColors

@Composable
internal fun HeaderRow(
    view: CalendarView,
    selectedDate: String,
    todayKey: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    cycleTrackingOn: Boolean = false
) {
    val title = when (view) {
        CalendarView.MONTH, CalendarView.WEEK -> CalendarDateLabels.monthTitle(selectedDate)
        CalendarView.DAY -> CalendarDateLabels.dayTitle(selectedDate)
    }
    val subtitle = when (view) {
        // 5a: just the year under the month.
        CalendarView.MONTH -> CalendarDateKeys.yearOf(selectedDate).toString()
        CalendarView.WEEK -> CalendarDateLabels.weekRangeLabel(
            CalendarDateKeys.weekDateKeys(selectedDate, LocalWeekStart.current.toCalendarDay())
        )
        CalendarView.DAY -> {
            val base = "${CalendarDateLabels.dayOfWeekFullLabel(selectedDate)} · ${CalendarDateKeys.yearOf(selectedDate)}"
            if (selectedDate == todayKey) "$base · Today" else base
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp, color = C.OnSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = TextStyle(fontSize = 14.sp, color = C.SecondaryText))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // 5a: in Month, Today only shows off the current month (picking another day this month keeps it hidden).
            val showToday = if (view == CalendarView.MONTH) selectedDate.take(7) != todayKey.take(7) else selectedDate != todayKey
            if (showToday) {
                OutlinedButton(
                    onClick = onToday,
                    modifier = Modifier.height(32.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, C.OutlineButton),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text("Today", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = C.AccentOnContainer))
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.ChevronLeft,
                    contentDescription = "Previous ${view.name.lowercase()}",
                    tint = C.IconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Next ${view.name.lowercase()}",
                    tint = C.IconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            GuideInfoButton(GuideSection.CALENDAR, tint = C.IconTint, cycleTrackingOn = cycleTrackingOn)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ViewSwitcher(view: CalendarView, onViewChange: (CalendarView) -> Unit) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            .height(40.dp)
    ) {
        CalendarView.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = view == option,
                onClick = { onViewChange(option) },
                shape = SegmentedButtonDefaults.itemShape(index, CalendarView.entries.size, RoundedCornerShape(20.dp)),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = C.AccentContainer,
                    activeContentColor = C.AccentOnContainer,
                    activeBorderColor = C.OutlineSegmented,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = C.OnSurface,
                    inactiveBorderColor = C.OutlineSegmented
                ),
                icon = { SegmentedButtonDefaults.Icon(active = view == option) },
                label = {
                    Text(
                        text = when (option) {
                            CalendarView.MONTH -> "Month"
                            CalendarView.WEEK -> "Week"
                            CalendarView.DAY -> "Day"
                        },
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    )
                }
            )
        }
    }
}
