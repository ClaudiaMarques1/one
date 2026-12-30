package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.GoalRows
import app.theone.android.frontend.shared.theme.HomeColors

/** Read-only in phase 1 (#82): habits have no per-day done state yet. */
@Composable
internal fun GoalsCard(goals: GoalRows, onSeeAll: () -> Unit) {
    HomeCard(padding = PaddingValues(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Goals", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
            // Always shown (user, 2026-12-11): the rows are read-only, so this is Home's way into Goals.
            Text(
                "See all",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.Diary.ink,
                modifier = Modifier.clickable(role = Role.Button, onClick = onSeeAll).padding(8.dp)
            )
        }
        if (goals.habits.isEmpty()) {
            Text(
                "No habits yet",
                fontSize = 15.sp,
                color = HomeColors.SecondaryText,
                modifier = Modifier.height(48.dp).padding(top = 14.dp)
            )
        }
        goals.habits.forEach { habit ->
            Row(modifier = Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(HomeColors.Diary.fill))
                Spacer(Modifier.width(14.dp))
                Text(habit, fontSize = 15.sp, color = HomeColors.OnSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
