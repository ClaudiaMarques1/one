package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.UpNextUi
import app.theone.android.frontend.shared.theme.HomeColors

@Composable
internal fun UpNextCard(upNext: UpNextUi, onStart: (String) -> Unit) {
    HomeCard {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentTile(Icons.Outlined.EventRepeat, HomeColors.Calendar, 44.dp, 14.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(upNext.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.Calendar.ink)
                Text(
                    upNext.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(upNext.detail, fontSize = 13.sp, color = HomeColors.SecondaryText)
            }
            upNext.startTemplateId?.let { id ->
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(HomeColors.Workout.fill)
                        .clickable(role = Role.Button) { onStart(id) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = HomeColors.OnAccent, modifier = Modifier.size(20.dp))
                    Text("Start", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = HomeColors.OnAccent)
                }
            }
        }
    }
}
