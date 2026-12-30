package app.theone.android.frontend.workout.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.workout.planner.PlanTab
import app.theone.android.frontend.shared.theme.CalendarColors

private val C = CalendarColors

/** 4a tabs: an M3-style two-segment button, Routine | Upcoming. */
@Composable
internal fun PlanTabs(tab: PlanTab, onTabChange: (PlanTab) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .border(1.dp, C.OutlineSegmented, shape)
    ) {
        listOf(PlanTab.ROUTINE to "Routine", PlanTab.UPCOMING to "Upcoming").forEachIndexed { i, (value, label) ->
            val selected = value == tab
            if (i > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(C.OutlineSegmented))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (selected) C.AccentContainer else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onTabChange(value) }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = C.AccentOnContainer, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    label,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) C.AccentOnContainer else C.OnSurface
                    )
                )
            }
        }
    }
}
