package app.theone.android.frontend.diary.measurements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import app.theone.android.backend.diary.measurements.BodyMeasure
import app.theone.android.backend.diary.measurements.isValidMeasure
import app.theone.android.backend.diary.measurements.summary
import app.theone.android.backend.diary.measurements.toTyped
import app.theone.android.backend.diary.measurements.withTyped
import app.theone.android.frontend.diary.journal.DiaryDateLabels
import app.theone.android.frontend.shared.EditDeleteMenu
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.LocalUnits

/** Weight and measurements for one day (#90), in the units from Settings; every field is optional. */
@Composable
internal fun BodyCheckInDialog(checkIn: BodyCheckIn, onSave: (BodyCheckIn) -> Unit, onDismiss: () -> Unit) {
    val units = LocalUnits.current
    var typed by rememberSaveable(checkIn.date) { mutableStateOf(checkIn.toTyped(units)) }
    val result = checkIn.withTyped(typed, units)

    FullScreenDialog(title = "Body check-in", subtitle = DiaryDateLabels.fullDateLabel(checkIn.date), onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Fill in what you measured and leave the rest empty.", fontSize = 14.sp, color = WarmSecondaryText)
            BodyMeasure.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { measure ->
                        MeasureField(
                            label = measure.label,
                            unit = measure.unitLabel(units),
                            text = typed[measure].orEmpty(),
                            onText = { typed = typed + (measure to it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            // Right under the fields, not at the bottom of the screen, where the number keyboard covers it.
            Button(
                onClick = { result?.let(onSave) },
                enabled = result != null,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DiaryAccent)
            ) {
                Text("Save check-in", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MeasureField(label: String, unit: String, text: String, onText: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = text,
        onValueChange = onText,
        label = { Text(label) },
        suffix = { Text(unit) },
        singleLine = true,
        isError = !isValidMeasure(text),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = WarmButtonOutline,
            focusedBorderColor = DiaryAccent,
            focusedLabelColor = DiaryInk,
            cursorColor = DiaryAccent
        ),
        modifier = modifier
    )
}

/** Every check-in, newest first, each with Edit and Delete. */
@Composable
internal fun BodyCheckInHistoryDialog(
    checkIns: List<BodyCheckIn>,
    onEdit: (BodyCheckIn) -> Unit,
    onDelete: (BodyCheckIn) -> Unit,
    onDismiss: () -> Unit
) {
    var deleting by remember { mutableStateOf<BodyCheckIn?>(null) }
    FullScreenDialog(title = "Check-in history", subtitle = null, onDismiss = onDismiss) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (checkIns.isEmpty()) item { Text("No check-ins yet.", fontSize = 14.sp, color = WarmSecondaryText) }
            items(checkIns, key = { it.id }) { checkIn ->
                HistoryRow(checkIn, onEdit = { onEdit(checkIn) }, onDelete = { deleting = checkIn })
            }
        }
    }
    deleting?.let { checkIn ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete check-in?") },
            text = { Text("${DiaryDateLabels.fullDateLabel(checkIn.date)} will be removed for good.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(checkIn)
                    deleting = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel", color = WarmOnSurface) } },
            containerColor = CardSurface
        )
    }
}

@Composable
private fun HistoryRow(checkIn: BodyCheckIn, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(DiaryDateLabels.fullDateLabel(checkIn.date), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
            Text(checkIn.summary(LocalUnits.current), fontSize = 14.sp, lineHeight = 20.sp, color = WarmBodyText)
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = WarmIcon, modifier = Modifier.size(22.dp))
            }
            EditDeleteMenu(expanded = menuOpen, onDismiss = { menuOpen = false }, onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun FullScreenDialog(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(WarmSurface).imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmOnSurface)
                }
                Column {
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
                    subtitle?.let { Text(it, fontSize = 13.sp, color = WarmSecondaryText) }
                }
            }
            HorizontalDivider(color = WarmDivider)
            content()
        }
    }
}
