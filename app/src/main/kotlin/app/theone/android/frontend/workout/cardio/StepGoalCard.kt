package app.theone.android.frontend.workout.cardio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.workout.dto.MAX_STEP_GOAL
import app.theone.android.backend.database.workout.dto.MIN_STEP_GOAL
import app.theone.android.backend.workout.cardio.formatSteps
import app.theone.android.backend.workout.cardio.groupDigits
import app.theone.android.backend.workout.cardio.groupedOffset
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText

// The Steps course's goal (#108, no handover - the user's layout): type a number, or − / + 1,000.

/**
 * [text] is what's typed (digits only); [valid] says whether it's within 5,000 - 25,000 - Start is
 * disabled and the hint turns red otherwise.
 */
@Composable
internal fun StepGoalCard(
    text: String,
    valid: Boolean,
    onTextChange: (String) -> Unit,
    onLower: () -> Unit,
    onRaise: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Step goal", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = WarmOnSurface)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GoalButton(Icons.Filled.Remove, "1,000 fewer steps", onLower)
            OutlinedTextField(
                value = text,
                onValueChange = { typed -> onTextChange(typed.filter(Char::isDigit).take(6)) },
                singleLine = true,
                isError = !valid,
                suffix = { Text("steps") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = ThousandsSeparator,
                textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = WarmButtonOutline,
                    focusedBorderColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.weight(1f)
            )
            GoalButton(Icons.Filled.Add, "1,000 more steps", onRaise)
        }
        Text(
            "Between ${formatSteps(MIN_STEP_GOAL)} and ${formatSteps(MAX_STEP_GOAL)} steps",
            fontSize = 13.sp,
            color = if (valid) WarmSecondaryText else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun GoalButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(44.dp)
            .border(1.dp, WarmButtonOutline, CircleShape)
    ) {
        Icon(icon, contentDescription = description, tint = WarmIcon)
    }
}

/** Shows the typed digits as `12,500`; the stored text stays digits only. */
private object ThousandsSeparator : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val grouped = groupDigits(digits)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = groupedOffset(digits, offset)

            override fun transformedToOriginal(offset: Int): Int = grouped.take(offset).count(Char::isDigit)
        }
        return TransformedText(AnnotatedString(grouped), mapping)
    }
}
