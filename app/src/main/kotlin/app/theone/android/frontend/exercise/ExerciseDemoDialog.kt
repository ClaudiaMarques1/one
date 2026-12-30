package app.theone.android.frontend.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.exercise.dto.EXERCISE_MEDIA_ATTRIBUTION
import app.theone.android.frontend.shared.theme.WarmField
import app.theone.android.frontend.shared.theme.WarmHint
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import coil3.compose.SubcomposeAsyncImage

/**
 * How an exercise is done (#86): its looping catalog GIF with the Gym visual credit. The GIF stays at
 * 180x180, as its licence asks (THIRD_PARTY_NOTICES.md). Loaded over the network when opened.
 */
@Composable
fun ExerciseDemoDialog(name: String, gifUrl: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(name) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                SubcomposeAsyncImage(
                    model = gifUrl,
                    contentDescription = "How to do $name",
                    loading = {
                        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator(modifier = Modifier.size(32.dp)) }
                    },
                    error = {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Couldn't load the demo. Check your connection.",
                                fontSize = 13.sp,
                                color = WarmSecondaryText,
                                textAlign = TextAlign.Center
                            )
                        }
                    },
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(WarmField)
                )
                Text(EXERCISE_MEDIA_ATTRIBUTION, fontSize = 11.sp, color = WarmHint, textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
