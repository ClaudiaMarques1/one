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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.workout.cardio.CardioListState
import app.theone.android.backend.workout.cardio.CourseRow
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.CardioColors
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutAccent
import app.theone.android.frontend.shared.theme.WorkoutContainer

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
        ActivityRail(selected = state.prefs.activity, onSelect = onSelectActivity)
        Column(modifier = Modifier.weight(1f)) {
            SearchField(query = state.query, onQueryChange = onQueryChange)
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
private fun ActivityRail(selected: CardioActivity, onSelect: (CardioActivity) -> Unit) {
    Column(
        modifier = Modifier
            .width(104.dp)
            .fillMaxHeight()
            .background(CardioColors.Rail)
            .padding(vertical = 8.dp)
    ) {
        CardioActivity.entries.forEach { activity ->
            val isSelected = activity == selected
            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isSelected) WorkoutContainer else CardioColors.Rail, RoundedCornerShape(12.dp))
                        .clickable { onSelect(activity) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val ink = if (isSelected) CardioColors.SelectedRailInk else CardioColors.RailInk
                    Icon(activity.icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                    Text(
                        activity.label,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
                if (isSelected) {
                    // 3dp bar on the rail's left edge.
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(vertical = 8.dp)
                            .height(28.dp)
                            .width(3.dp)
                            .background(WorkoutAccent, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    )
                }
            }
        }
    }
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(CardioColors.RailBorder)
    )
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 8.dp)
            .fillMaxWidth()
            .height(44.dp)
            .background(CardioColors.Search, RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Search", fontSize = 15.sp, color = WarmSecondaryText)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = WarmOnSurface),
                cursorBrush = SolidColor(WorkoutAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth()
            )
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
