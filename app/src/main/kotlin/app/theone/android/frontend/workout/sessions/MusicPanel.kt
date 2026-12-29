package app.theone.android.frontend.workout.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.workout.sessions.MusicControls
import app.theone.android.backend.workout.sessions.connectedMusicApp
import app.theone.android.backend.workout.sessions.musicApps
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WorkoutInk
import kotlinx.coroutines.delay

/** The workout bar's Music sheet (#124): the phone's player, and [storedApp] (Settings -> Workout) to open. */
@Composable
internal fun MusicPanel(storedApp: String) {
    val context = LocalContext.current
    val music = remember(context) { MusicControls(context) }
    val app = remember(context, storedApp) { connectedMusicApp(storedApp, musicApps(context)) }
    var playing by remember { mutableStateOf(music.isPlaying) }
    var noMusicApp by remember { mutableStateOf(false) }
    // Android has no callback for this without extra access; checked only while the sheet is open.
    LaunchedEffect(music) {
        while (true) {
            playing = music.isPlaying
            delay(500)
        }
    }
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            SkipButton(Icons.Filled.SkipPrevious, "Previous track", music::previous)
            FilledIconButton(onClick = music::playPause, modifier = Modifier.size(64.dp)) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Play",
                    modifier = Modifier.size(32.dp)
                )
            }
            SkipButton(Icons.Filled.SkipNext, "Next track", music::next)
        }
        Text("Controls the music app you used last", fontSize = 13.sp, color = WarmSecondaryText)
        TextButton(onClick = { noMusicApp = !music.openMusicApp(app) }) {
            Text("Open music app", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = WorkoutInk)
        }
        if (noMusicApp) Text("No music app found on this phone.", fontSize = 13.sp, color = WarmSecondaryText)
    }
}

@Composable
private fun SkipButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
        Icon(icon, contentDescription = label, tint = WarmOnSurface, modifier = Modifier.size(32.dp))
    }
}
