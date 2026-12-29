package app.theone.android.frontend.workout.sessions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.theme.NeutralNavBar
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSurface

/** What the workout bar opens (#124). */
enum class ActiveWorkoutPanel { NOTES, MUSIC, SETTINGS }

private data class BarItem(val label: String, val icon: ImageVector, val panel: ActiveWorkoutPanel?)

// Watch has no panel: it's there for the Wear OS connection to come, and stays dimmed until then.
private val BarItems = listOf(
    BarItem("Notes", Icons.AutoMirrored.Outlined.StickyNote2, ActiveWorkoutPanel.NOTES),
    BarItem("Music", Icons.Outlined.MusicNote, ActiveWorkoutPanel.MUSIC),
    BarItem("Settings", Icons.Outlined.Settings, ActiveWorkoutPanel.SETTINGS),
    BarItem("Watch", Icons.Outlined.Watch, null)
)

/** Takes the main bottom bar's place while a workout runs (#124); looks the same, but its items open sheets. */
@Composable
fun ActiveWorkoutBar(onOpen: (ActiveWorkoutPanel) -> Unit) {
    NavigationBar(containerColor = NeutralNavBar) {
        BarItems.forEach { item ->
            NavigationBarItem(
                selected = false,
                enabled = item.panel != null,
                onClick = { item.panel?.let(onOpen) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.label, fontWeight = FontWeight.Medium) },
                colors = NavigationBarItemDefaults.colors(
                    unselectedIconColor = WarmIcon,
                    unselectedTextColor = WarmIcon,
                    disabledIconColor = WarmMutedIcon,
                    disabledTextColor = WarmMutedIcon
                )
            )
        }
    }
}

/** The sheet behind a bar item, in the rest sheet's style. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActiveWorkoutSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = WarmSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            Text(
                title,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmOnSurface,
                modifier = Modifier.padding(start = 8.dp, bottom = 16.dp)
            )
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActiveWorkoutBarPreview() {
    OneTheme { ActiveWorkoutBar(onOpen = {}) }
}
