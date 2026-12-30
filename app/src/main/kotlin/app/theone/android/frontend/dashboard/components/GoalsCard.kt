package app.theone.android.frontend.dashboard.components

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.dashboard.GoalRows
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.frontend.diary.goals.TickBox
import app.theone.android.frontend.diary.goals.label
import app.theone.android.frontend.shared.theme.HomeColors

/** Today's habits and open tasks, three at a time, ticked here or in Goals (#137). */
@Composable
internal fun GoalsCard(goals: GoalRows, onSetDone: (CheckItem, Boolean) -> Unit, onSeeAll: () -> Unit) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    HomeCard(padding = PaddingValues(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Goals", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
            if (goals.total > 0) {
                Text(stringResource(R.string.goals_done_today, goals.done, goals.total), fontSize = 13.sp, color = HomeColors.SecondaryText)
            }
            // Always shown (user, 2026-12-11): this is Home's way into Goals.
            Text(
                "See all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.Diary.ink,
                modifier = Modifier.clickable(role = Role.Button, onClick = onSeeAll).padding(8.dp)
            )
        }
        if (goals.items.isEmpty()) {
            Text(
                stringResource(R.string.home_goals_empty),
                fontSize = 15.sp,
                color = HomeColors.SecondaryText,
                modifier = Modifier.height(48.dp).padding(top = 14.dp)
            )
        }
        goals.items.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .toggleable(value = item.done, role = Role.Checkbox, onValueChange = { onSetDone(item, it) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TickBox(
                    done = item.done,
                    fill = HomeColors.Diary.fill,
                    empty = HomeColors.Card,
                    outline = HomeColors.SecondaryText,
                    tick = HomeColors.OnAccent
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    item.label(is24Hour),
                    fontSize = 15.sp,
                    color = if (item.done) HomeColors.SecondaryText else HomeColors.OnSurface,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
