package app.theone.android.frontend.workout.mobility

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.backend.workout.mobility.MobilityListState
import app.theone.android.backend.workout.mobility.meta
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutContainer
import app.theone.android.frontend.shared.theme.WorkoutInk
import app.theone.android.frontend.workout.WorkoutRail
import app.theone.android.frontend.workout.WorkoutSearchField

// 7a / 7b in the mobility handoff - the Mobility tab's body.

@Composable
fun MobilityListContent(
    state: MobilityListState,
    onSelectCategory: (MobilityCategory) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenRoutine: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSurface)
    ) {
        WorkoutRail(
            items = MobilityCategory.entries,
            selected = state.category.takeUnless { state.searching },
            label = { it.label },
            icon = { it.icon },
            onSelect = onSelectCategory
        )
        Column(modifier = Modifier.weight(1f)) {
            WorkoutSearchField(query = state.query, onQueryChange = onQueryChange)
            Text(
                state.heading,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                color = WarmSecondaryText,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
            )
            if (state.searching && state.groups.isEmpty()) {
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
                    state.groups.forEach { group ->
                        group.title?.let { title -> item(key = title) { GroupHeading(title) } }
                        items(group.routines, key = { it.id }) { routine ->
                            RoutineRow(routine, onClick = { onOpenRoutine(routine.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupHeading(title: String) {
    Text(
        title,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = WarmSecondaryText,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun RoutineRow(routine: MobilityRoutine, onClick: () -> Unit) {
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
                .background(WorkoutContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(routine.category.icon, contentDescription = null, tint = WorkoutInk, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(routine.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = WarmOnSurface)
            Text(routine.meta(), fontSize = 12.sp, color = WarmSecondaryText, modifier = Modifier.padding(top = 2.dp))
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = WarmMutedIcon, modifier = Modifier.size(22.dp))
    }
}
