package app.theone.android.frontend.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.diary.dto.MIN_CYCLE_LENGTH
import app.theone.android.backend.database.settings.dto.LengthUnit
import app.theone.android.backend.diary.cycle.cycleLengthText
import app.theone.android.frontend.shared.theme.NeutralSwitchOff
import app.theone.android.frontend.shared.theme.NeutralSwitchOnThumb
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmDisabledFill
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

// 1f Settings > Diary (design_handoff_cycle_tracking, #91).

private val LengthUnit.settingLabel: String
    get() = if (this == LengthUnit.CM) "cm" else "Inches"

/** Settings > Diary: the body measurements unit (#83), then the `Journal` card - cycle tracking switch, then (when on) cycle length and last start. */
@Composable
internal fun DiarySettingsSection(
    settings: CycleSettings,
    lastStart: String,
    onEnabledChange: (Boolean) -> Unit,
    onShorten: () -> Unit,
    onLengthen: () -> Unit,
    lengthUnit: LengthUnit = LengthUnit.CM,
    onLengthUnitChange: (LengthUnit) -> Unit = {}
) {
    SettingsCard {
        ChoiceRow("Body measurements", LengthUnit.entries.map { it to it.settingLabel }, lengthUnit, onLengthUnitChange)
        Text(
            "Body weight uses the weight unit from Workout settings.",
            fontSize = 13.sp,
            color = WarmSecondaryText,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        )
    }
    Text(
        "Journal",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = WarmSecondaryText,
        modifier = Modifier.padding(start = 8.dp, top = 4.dp, end = 8.dp)
    )
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = settings.enabled, role = Role.Switch, onValueChange = onEnabledChange)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RowIcon(Icons.Outlined.WaterDrop)
            Column(modifier = Modifier.weight(1f)) {
                Text("Track menstrual cycle", fontSize = 16.sp, color = WarmOnSurface)
                Text("Adds period and symptoms to journal entries", fontSize = 13.sp, color = WarmSecondaryText)
            }
            Switch(
                checked = settings.enabled,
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
        if (settings.enabled) {
            HorizontalDivider(color = WarmDivider)
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RowIcon(Icons.Outlined.Autorenew)
                Text("Typical cycle length", fontSize = 16.sp, color = WarmOnSurface, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepButton(Icons.Filled.Remove, "Shorter cycle", enabled = settings.cycleLength > MIN_CYCLE_LENGTH, onClick = onShorten)
                    Text(
                        cycleLengthText(settings.cycleLength),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmOnSurface,
                        textAlign = TextAlign.Center,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.widthIn(min = 64.dp)
                    )
                    StepButton(Icons.Filled.Add, "Longer cycle", enabled = true, onClick = onLengthen)
                }
            }
            HorizontalDivider(color = WarmDivider)
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RowIcon(Icons.Outlined.Event)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Last period started", fontSize = 16.sp, color = WarmOnSurface)
                    Text("Updates when you log a new period", fontSize = 13.sp, color = WarmSecondaryText)
                }
                Text(lastStart, fontSize = 15.sp, color = WarmSecondaryText)
            }
        }
    }
}

@Composable
private fun RowIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(24.dp))
}

@Preview(showBackground = true)
@Composable
private fun DiarySettingsSectionPreview() {
    OneTheme {
        NeutralTheme {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DiarySettingsSection(CycleSettings(enabled = true), "8 October", {}, {}, {})
            }
        }
    }
}
