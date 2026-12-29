package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.backend.auth.UserProfile
import app.theone.android.frontend.shared.ProfileAvatar
import app.theone.android.frontend.shared.theme.HomeColors
import app.theone.android.frontend.utils.profileInitials

@Composable
internal fun TopBar(greeting: String, dateLine: String, profile: UserProfile?, onAvatarClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val openProfile = stringResource(R.string.dashboard_open_profile)
        // 40dp avatar in a 48dp touch target.
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = openProfile, role = Role.Button, onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            ProfileAvatar(
                photoUrl = profile?.photoUrl,
                initials = profileInitials(profile?.name.orEmpty(), profile?.email.orEmpty()),
                size = 40.dp,
                initialsSize = 15.sp
            )
        }
        Column {
            Text(
                greeting,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = HomeColors.OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(dateLine, fontSize = 14.sp, color = HomeColors.SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
