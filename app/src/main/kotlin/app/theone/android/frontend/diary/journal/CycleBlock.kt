package app.theone.android.frontend.diary.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.diary.dto.PeriodFlow
import app.theone.android.backend.diary.cycle.CYCLE_SYMPTOMS
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.CycleColors
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.DiaryColors
import app.theone.android.frontend.shared.theme.DiaryDeepInk
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmField
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

// 4b: the journal composer's Cycle block (design_handoff_cycle_tracking, #91). Selected states match the mood picker.

/**
 * Period flow (single choice; tapping the selected one clears it) and symptoms (multi). [dayText] is the
 * header's `Day 3 of 28`, hidden when null.
 */
@Composable
internal fun CycleBlock(
    dayText: String?,
    flow: PeriodFlow?,
    onFlowChange: (PeriodFlow?) -> Unit,
    symptoms: List<String>,
    onToggleSymptom: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text("Cycle", style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface))
            dayText?.let { Text(it, style = TextStyle(fontSize = 13.sp, color = WarmSecondaryText)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Period")
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                PeriodFlow.entries.forEach { option ->
                    FlowOption(
                        option = option,
                        selected = option == flow,
                        onClick = { onFlowChange(if (option == flow) null else option) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Symptoms")
            SymptomChips(symptoms = symptoms, onToggle = onToggleSymptom)
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = TextStyle(fontSize = 14.sp, color = WarmBodyText))
}

private val OptionShape = RoundedCornerShape(14.dp)

@Composable
private fun FlowOption(option: PeriodFlow, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier
            .height(60.dp)
            .clip(OptionShape)
            .background(if (selected) DiaryColors.Container else WarmField)
            .then(if (selected) Modifier.border(2.dp, DiaryAccent, OptionShape) else Modifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = option.label
                role = Role.RadioButton
                this.selected = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(modifier = Modifier.height(18.dp), verticalAlignment = Alignment.CenterVertically) {
            when (option) {
                PeriodFlow.NONE ->
                    Icon(Icons.Filled.Remove, contentDescription = null, tint = WarmMutedIcon, modifier = Modifier.size(18.dp))
                PeriodFlow.SPOTTING -> Drop(11)
                else -> repeat(option.drops) { Drop(15) }
            }
        }
        Text(
            option.label,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) DiaryDeepInk else WarmBodyText
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun Drop(sizeDp: Int) {
    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = CycleColors.Accent, modifier = Modifier.size(sizeDp.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SymptomChips(symptoms: List<String>, onToggle: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CYCLE_SYMPTOMS.forEach { symptom ->
            val on = symptom in symptoms
            FilterChip(
                selected = on,
                onClick = { onToggle(symptom) },
                label = { Text(symptom, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium) },
                leadingIcon = if (on) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else {
                    null
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(36.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = CardSurface,
                    labelColor = WarmOnSurface,
                    selectedContainerColor = DiaryColors.Container,
                    selectedLabelColor = DiaryDeepInk,
                    selectedLeadingIconColor = DiaryDeepInk
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = on,
                    borderColor = WarmButtonOutline,
                    selectedBorderColor = DiaryAccent,
                    borderWidth = 1.dp,
                    selectedBorderWidth = 1.dp
                )
            )
        }
    }
}
