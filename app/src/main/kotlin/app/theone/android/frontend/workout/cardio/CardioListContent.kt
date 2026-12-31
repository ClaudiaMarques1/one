package app.theone.android.frontend.workout.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.workout.cardio.CardioListState
import app.theone.android.backend.workout.cardio.CourseRow
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.workout.WorkoutRail
import app.theone.android.frontend.workout.WorkoutSearchField

// 5a / 5c in the cardio handoff - the Cardio tab's body (no top bar inside the tab).

@Composable
fun CardioListContent(
    state: CardioListState,
    onSelectActivity: (CardioActivity) -> Unit,
    onQueryChange: (String) -> Unit,
    onShorten: () -> Unit,
    onLengthen: () -> Unit,
    onOpenCourse: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        WorkoutRail(
            items = CardioActivity.entries,
            selected = state.prefs.activity,
            label = { it.label },
            icon = { it.icon },
            onSelect = onSelectActivity
        )
        Column(modifier = Modifier.weight(1f)) {
            WorkoutSearchField(query = state.query, onQueryChange = onQueryChange)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    state.heading,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    color = WarmSecondaryText,
                    modifier = Modifier.weight(1f)
                )
                LengthStepper(
                    minutes = state.prefs.lengthMinutes,
                    canShorten = state.canShorten,
                    canLengthen = state.canLengthen,
                    onShorten = onShorten,
                    onLengthen = onLengthen
                )
            }
            if (state.rows.isEmpty()) {
                Text(
                    "No matches",
                    fontSize = 14.sp,
                    color = WarmSecondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    items(state.rows, key = { it.course.id }) { row ->
                        CourseListRow(row, onClick = { onOpenCourse(row.course.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun LengthStepper(
    minutes: Int,
    canShorten: Boolean,
    canLengthen: Boolean,
    onShorten: () -> Unit,
    onLengthen: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(36.dp)
            .background(CardSurface, RoundedCornerShape(18.dp))
            .border(1.dp, WarmCardBorder, RoundedCornerShape(18.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onShorten, enabled = canShorten, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Remove,
                contentDescription = "Shorter",
                tint = if (canShorten) WarmOnSurface else WarmCardBorder,
                modifier = Modifier.size(18.dp)
            )
        }
        Text("$minutes min", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
        IconButton(onClick = onLengthen, enabled = canLengthen, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "Longer",
                tint = if (canLengthen) WarmOnSurface else WarmCardBorder,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CourseListRow(row: CourseRow, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(CardSurface, RoundedCornerShape(12.dp))
                .border(1.dp, WarmCardBorder, RoundedCornerShape(12.dp))
                .padding(start = 6.dp, top = 8.dp, end = 6.dp, bottom = 6.dp)
        ) {
            ProfileBars(row.plan.segments, gap = 1.dp, corner = 1.dp, modifier = Modifier.fillMaxSize())
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                row.course.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = WarmOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(row.meta, fontSize = 12.sp, color = WarmSecondaryText)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = WarmMutedIcon, modifier = Modifier.size(22.dp))
    }
}
