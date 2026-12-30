package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.theme.HomeAccent
import app.theone.android.frontend.shared.theme.HomeColors

private val CardShape = RoundedCornerShape(20.dp)

@Composable
internal fun SnapshotTile(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: HomeAccent,
    onClick: () -> Unit,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(HomeColors.Card)
            .border(1.dp, HomeColors.Border, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
    ) {
        AccentTile(icon, accent, 40.dp, 12.dp)
        Text(
            title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = HomeColors.OnSurface,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(summary, fontSize = 13.sp, color = HomeColors.SecondaryText, modifier = Modifier.padding(top = 2.dp))
    }
}
