package app.theone.android.frontend.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.settings.dao.DEFAULT_MUSIC_APP
import app.theone.android.backend.workout.sessions.MusicApp
import app.theone.android.backend.workout.sessions.connectedMusicApp
import app.theone.android.backend.workout.sessions.openMusicAppInStore
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.NeutralSelected
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

/**
 * Connects the app that the workout bar's Music sheet opens (#124). Shows the current one; tapping the
 * card lists the phone's default, the installed apps, and the others with a link to Google Play.
 */
@Composable
internal fun MusicAppCard(stored: String, apps: List<MusicApp>, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(20.dp)
    val connected = connectedMusicApp(stored, apps)
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = !expanded }
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Connect music app", fontSize = 16.sp, color = WarmOnSurface)
                Text(connected?.let { "Connected: ${it.label}" } ?: PHONE_DEFAULT, fontSize = 13.sp, color = WarmSecondaryText)
            }
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Hide music apps" else "Show music apps",
                tint = WarmIcon
            )
        }
        if (expanded) {
            Column(modifier = Modifier.selectableGroup().padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) {
                AppRow(PHONE_DEFAULT, selected = connected == null) { onChange(DEFAULT_MUSIC_APP) }
                apps.forEach { app ->
                    AppRow(app.label, selected = app == connected, installed = app.installed) {
                        if (app.installed) onChange(app.packageName) else openMusicAppInStore(context, app.packageName)
                    }
                }
            }
        }
    }
}

private const val PHONE_DEFAULT = "Phone's default music app"

@Composable
private fun AppRow(label: String, selected: Boolean, installed: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) NeutralSelected else CardSurface)
            .then(
                if (installed) {
                    Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                }
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, color = if (installed) WarmOnSurface else WarmSecondaryText, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = WarmOnSurface, modifier = Modifier.size(20.dp))
        if (!installed) Text("Get it", fontSize = 13.sp, color = WarmSecondaryText)
    }
}
