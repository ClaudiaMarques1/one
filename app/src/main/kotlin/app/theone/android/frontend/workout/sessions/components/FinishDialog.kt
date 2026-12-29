package app.theone.android.frontend.workout.sessions.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import app.theone.android.backend.workout.sessions.TemplateUpdate

/** Finish with unticked sets: only the ticked ones are logged; the user picks what the template keeps (#48). */
@Composable
internal fun FinishDialog(templateName: String, doneSets: Int, totalSets: Int, onSave: (TemplateUpdate) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finish workout?") },
        text = {
            Text("$doneSets of $totalSets sets ticked - only those are logged. What should happen to the \"$templateName\" template?")
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = { onSave(TemplateUpdate.KEEP_FULL) }) { Text("Keep full template") }
                TextButton(onClick = { onSave(TemplateUpdate.TRIM_TO_DONE) }) { Text("Trim template to ticked sets") }
                TextButton(onClick = onDismiss) { Text("Keep going") }
            }
        }
    )
}
