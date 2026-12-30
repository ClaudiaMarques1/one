package app.theone.android.frontend.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.settings.SettingsViewModel
import app.theone.android.backend.workout.sessions.musicApps
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.NeutralSwitchOff
import app.theone.android.frontend.shared.theme.NeutralSwitchOnThumb
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDisabledFill
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.notifications.WorkoutDoNotDisturb
import app.theone.android.notifications.dndAccessSettingsIntent
import kotlinx.coroutines.launch

/**
 * Settings -> Workout's controls, also in the sheet the workout bar opens during a workout (#124).
 * They apply straight away, mid-workout too.
 */
@Composable
internal fun WorkoutSettingsSection(viewModel: SettingsViewModel) {
    val vibrateOnRestEnd by viewModel.vibrateOnRestEnd.collectAsState()
    val dndDuringWorkout by viewModel.dndDuringWorkout.collectAsState()
    val defaultRestSeconds by viewModel.defaultRestSeconds.collectAsState()
    val units by viewModel.units.collectAsState()
    val musicApp by viewModel.musicApp.collectAsState()

    // Do Not Disturb needs access the user grants in system settings (#65): turning the switch on without
    // it opens that screen, and the setting is stored on return only if access was granted.
    val context = LocalContext.current
    // Read again on return, e.g. from installing one in Google Play.
    var musicApps by remember { mutableStateOf(musicApps(context)) }
    LifecycleResumeEffect(context) {
        musicApps = musicApps(context)
        onPauseOrDispose {}
    }
    val workoutDnd = remember(context) { WorkoutDoNotDisturb(context) }
    val scope = rememberCoroutineScope()
    val accessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (workoutDnd.hasAccess()) viewModel.setDndDuringWorkout(true)
    }
    val onDndDuringWorkoutChange: (Boolean) -> Unit = { enabled ->
        when {
            !enabled -> {
                viewModel.setDndDuringWorkout(false)
                scope.launch { workoutDnd.restore() } // also mid-workout
            }
            workoutDnd.hasAccess() -> viewModel.setDndDuringWorkout(true)
            else -> accessLauncher.launch(dndAccessSettingsIntent())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwitchRow(
            icon = Icons.Outlined.Vibration,
            title = "Vibrate when rest ends",
            subtitle = "Buzz when the rest timer reaches zero",
            checked = vibrateOnRestEnd,
            onCheckedChange = viewModel::setVibrateOnRestEnd
        )
        SwitchRow(
            icon = Icons.Outlined.DoNotDisturbOn,
            title = "Do Not Disturb during workouts",
            subtitle = "Priority only while a workout runs, then back to how it was",
            checked = dndDuringWorkout,
            onCheckedChange = onDndDuringWorkoutChange
        )
        DefaultRestCard(seconds = defaultRestSeconds, onChange = viewModel::setDefaultRestSeconds)
        SettingsCard {
            ChoiceRow("Weight unit", WeightUnit.entries.map { it to it.label }, units.weight) {
                viewModel.setUnits(units.copy(weight = it))
            }
            HorizontalDivider(color = WarmDivider)
            ChoiceRow("Distance unit", listOf(DistanceUnit.KM to "km", DistanceUnit.MILES to "Miles"), units.distance) {
                viewModel.setUnits(units.copy(distance = it))
            }
        }
        MusicAppCard(stored = musicApp, apps = musicApps, onChange = viewModel::setMusicApp)
    }
}

private val CardShape = RoundedCornerShape(20.dp)

@Composable
private fun SwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            // The whole row toggles the switch.
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = WarmOnSurface)
            Text(subtitle, fontSize = 13.sp, color = WarmSecondaryText)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = WarmOnSurface,
                checkedThumbColor = NeutralSwitchOnThumb,
                checkedBorderColor = WarmOnSurface,
                uncheckedTrackColor = WarmDisabledFill,
                uncheckedThumbColor = NeutralSwitchOff,
                uncheckedBorderColor = NeutralSwitchOff
            )
        )
    }
}
