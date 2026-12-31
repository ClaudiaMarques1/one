package app.theone.android.frontend.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.frontend.shared.GuideInfoButton
import app.theone.android.frontend.shared.GuideSection
import app.theone.android.frontend.shared.theme.CardioColors
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.shared.theme.WorkoutAccent
import app.theone.android.frontend.shared.theme.WorkoutInk

/** 7a / 7b: the Workout home's three tabs. Strength is the default. */
enum class WorkoutTab(val label: String, val guide: GuideSection) {
    STRENGTH("Strength", GuideSection.STRENGTH),
    CARDIO("Cardio", GuideSection.CARDIO),
    MOBILITY("Mobility", GuideSection.MOBILITY)
}

/** 48dp, equal columns, 64 x 3 indicator - the same shape as Diary's Journal / Goals bar. */
@Composable
fun WorkoutTabRow(selected: WorkoutTab, onSelect: (WorkoutTab) -> Unit) {
    Column(modifier = Modifier.background(WarmSurface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            WorkoutTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        tab.label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) WorkoutInk else WarmIcon,
                        modifier = Modifier.padding(bottom = 13.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(3.dp)
                            .background(
                                if (isSelected) WorkoutAccent else Color.Transparent,
                                RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
                            )
                    )
                }
            }
            GuideInfoButton(selected.guide)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(CardioColors.RailBorder)
        )
    }
}
