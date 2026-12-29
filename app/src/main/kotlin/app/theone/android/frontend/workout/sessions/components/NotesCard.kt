package app.theone.android.frontend.workout.sessions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmHint
import app.theone.android.frontend.shared.theme.WarmSecondaryText

private val CardShape = RoundedCornerShape(20.dp)

/** The workout's notes (#48), in the workout bar's Notes sheet (#124) and session detail's Edit sets. */
@Composable
internal fun NotesCard(notes: String, onNotesChange: (String) -> Unit, showTitle: Boolean = true, minLines: Int = 1) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, CardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showTitle) Text("Notes", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WarmSecondaryText)
        BasicTextField(
            value = notes,
            onValueChange = onNotesChange,
            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = WarmBodyText),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            minLines = minLines,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { field ->
                if (notes.isEmpty()) Text("How did it go?", fontSize = 14.sp, color = WarmHint)
                field()
            }
        )
    }
}
