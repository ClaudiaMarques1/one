package app.theone.android.frontend.dashboard.support

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.theone.android.R
import app.theone.android.frontend.shared.BackTopBar
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.NeutralIconTile
import app.theone.android.frontend.shared.theme.NeutralSelected
import app.theone.android.frontend.shared.theme.NeutralSwitchOff
import app.theone.android.frontend.shared.theme.NeutralSwitchOnThumb
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmDisabledFill
import app.theone.android.frontend.shared.theme.WarmHint
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface

// Shared parts of Contact us and Report a problem (#104, handover 5d / 5e): the frame with a pinned Send
// footer, chips, the message field, the switch card and the sent state.

/** Top bar, a scrolling form body and the pinned Send footer - or, once [sent], the sent state instead. */
@Composable
internal fun SupportFormFrame(
    title: String,
    onBack: () -> Unit,
    sent: Boolean,
    canSend: Boolean,
    sending: Boolean,
    onSend: () -> Unit,
    snackbarHostState: SnackbarHostState,
    sentContent: @Composable () -> Unit,
    form: @Composable () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(WarmSurface)) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            BackTopBar(title = title, onBack = onBack)
            if (sent) {
                sentContent()
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) { form() }
                SendButton(enabled = canSend, sending = sending, onClick = onSend)
            }
        }
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }
}

@Composable
private fun SendButton(enabled: Boolean, sending: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp)
            .height(48.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = WarmOnSurface,
            contentColor = WarmSurface,
            disabledContainerColor = WarmDisabledFill,
            disabledContentColor = WarmHint
        )
    ) {
        if (sending) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = WarmHint)
        } else {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                stringResource(R.string.support_send),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
internal fun FieldLabel(text: String) {
    Text(text, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WarmBodyText)
}

/** Single-select chips; a check shows on the picked one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceChips(options: List<T>, selected: T?, label: (T) -> String, onClick: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option == selected
            val shape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(shape)
                    .background(if (isSelected) NeutralSelected else CardSurface)
                    .border(1.dp, if (isSelected) WarmOnSurface else WarmButtonOutline, shape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onClick(option) })
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) Icon(Icons.Filled.Check, contentDescription = null, tint = WarmOnSurface, modifier = Modifier.size(16.dp))
                Text(label(option), fontSize = 13.sp, color = WarmOnSurface)
            }
        }
    }
}

/** The multi-line message box: [lines] rows tall, a placeholder while empty. */
@Composable
internal fun MessageField(value: String, onValueChange: (String) -> Unit, hint: String, lines: Int) {
    val style = TextStyle(fontSize = 15.sp, lineHeight = 1.45.em, color = WarmOnSurface)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = style,
        cursorBrush = SolidColor(WarmOnSurface),
        minLines = lines,
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardSurface)
                    .border(1.dp, WarmButtonOutline, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (value.isEmpty()) Text(hint, style = style.copy(color = WarmHint))
                inner()
            }
        }
    )
}

/** "I'd like a reply" / "Include device info": a card with a title, a subtitle and a switch. */
@Composable
internal fun SwitchCard(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = WarmOnSurface)
            Text(subtitle, fontSize = 13.sp, color = WarmSecondaryText, modifier = Modifier.padding(top = 2.dp))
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

/** Replaces the form once sent: a tick, a title, a line of text and "Send another". */
@Composable
internal fun SentState(title: String, text: String, onSendAnother: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, bottom = 96.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(72.dp).clip(CircleShape).background(NeutralIconTile),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(36.dp))
            }
            Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface, textAlign = TextAlign.Center)
            Text(text, fontSize = 15.sp, lineHeight = 1.5.em, color = WarmBodyText, textAlign = TextAlign.Center)
            OutlinedButton(
                onClick = onSendAnother,
                modifier = Modifier.padding(top = 4.dp).height(40.dp),
                border = BorderStroke(1.dp, WarmButtonOutline)
            ) {
                Text(stringResource(R.string.support_send_another), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WarmOnSurface)
            }
        }
    }
}
