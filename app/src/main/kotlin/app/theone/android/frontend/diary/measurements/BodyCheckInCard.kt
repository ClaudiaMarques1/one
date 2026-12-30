package app.theone.android.frontend.diary.measurements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import app.theone.android.backend.diary.measurements.summary
import app.theone.android.backend.diary.measurements.weightChange
import app.theone.android.backend.utils.formatDisplayDate
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.DiaryAccent
import app.theone.android.frontend.shared.theme.DiaryInk
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.WarmBodyText
import app.theone.android.frontend.shared.theme.WarmCardBorder
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.utils.LocalUnits

/** The Journal tab's body check-in card (#90): the latest one and the weight change since the one before. */
@Composable
internal fun BodyCheckInCard(checkIns: List<BodyCheckIn>, todayKey: String, onCheckIn: () -> Unit, onOpenHistory: () -> Unit) {
    val units = LocalUnits.current
    val latest = checkIns.firstOrNull()
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardSurface)
            .border(1.dp, WarmCardBorder, shape)
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.MonitorWeight, contentDescription = null, tint = DiaryAccent, modifier = Modifier.size(22.dp))
            Text(
                "Body check-in",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmOnSurface,
                modifier = Modifier.weight(1f)
            )
            if (latest != null) {
                Text(
                    if (latest.date == todayKey) "Today" else formatDisplayDate(latest.date),
                    fontSize = 13.sp,
                    color = WarmSecondaryText
                )
            }
        }
        Text(
            latest?.summary(units) ?: "Log your weight and measurements to see how they change.",
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = WarmBodyText
        )
        weightChange(checkIns, units)?.let { Text(it, fontSize = 13.sp, color = WarmSecondaryText) }
        // No start padding, so the labels line up with the text above.
        val padding = PaddingValues(end = 24.dp)
        Row {
            TextButton(onClick = onCheckIn, contentPadding = padding) {
                val label = if (latest?.date == todayKey) "Edit today's" else "Check in"
                Text(label, fontWeight = FontWeight.SemiBold, color = DiaryInk)
            }
            if (latest != null) {
                TextButton(onClick = onOpenHistory, contentPadding = padding) {
                    Text("History", fontWeight = FontWeight.SemiBold, color = DiaryInk)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BodyCheckInCardPreview() {
    OneTheme {
        BodyCheckInCard(
            checkIns = listOf(
                BodyCheckIn(date = "2026-12-28", weightKg = 72.4, waistCm = 80.0),
                BodyCheckIn(date = "2026-12-01", weightKg = 73.0)
            ),
            todayKey = "2026-12-28",
            onCheckIn = {},
            onOpenHistory = {}
        )
    }
}
