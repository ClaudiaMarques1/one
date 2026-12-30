package app.theone.android.frontend.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.theone.android.backend.dashboard.CalorieRing
import app.theone.android.backend.dashboard.DashboardText
import app.theone.android.backend.dashboard.MacroUi
import app.theone.android.backend.dashboard.TodayUi
import app.theone.android.frontend.shared.theme.HomeColors
import app.theone.android.frontend.utils.LocalUnits

@Composable
internal fun TodayCard(today: TodayUi, onTapGlass: (Int) -> Unit) {
    HomeCard {
        CardHeader("Today", today.note)
        Row(modifier = Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CalorieRingView(today.ring)
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(today.eatenLine, fontSize = 13.sp, color = HomeColors.SecondaryText)
                today.macros.forEach { MacroRow(it) }
            }
        }
        HorizontalDivider(color = HomeColors.Border, modifier = Modifier.padding(top = 16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Water", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = HomeColors.OnSurface, modifier = Modifier.weight(1f))
            Text(today.waterLine, fontSize = 13.sp, color = HomeColors.SecondaryText)
        }
        WaterRow(today.water, today.waterGoal, onTapGlass)
    }
}

@Composable
private fun CalorieRingView(ring: CalorieRing) {
    val track = HomeColors.Track
    val fill = HomeColors.Meals.fill
    Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(fill, -90f, 360f * ring.progress, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                DashboardText.kcal(ring.left, LocalUnits.current.energy),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = HomeColors.OnSurface
            )
            Text(
                "${LocalUnits.current.energy.label} ${if (ring.left < 0) "over" else "left"}",
                fontSize = 12.sp,
                color = HomeColors.SecondaryText
            )
        }
    }
}

@Composable
private fun MacroRow(macro: MacroUi) {
    Column {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                macro.label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = HomeColors.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Text(macro.value, fontSize = 13.sp, color = HomeColors.SecondaryText)
        }
        Bar(macro.progress, HomeColors.Meals.fill, Modifier.padding(top = 4.dp))
    }
}

/** One row whatever the goal (Settings, default 10): glasses shrink from the design's 36dp slot to fit. */
@Composable
private fun WaterRow(glasses: Int, goal: Int, onTapGlass: (Int) -> Unit) {
    val plus = 44.dp
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        val slot: Dp = if (goal <= 0) 36.dp else min(36.dp, (maxWidth - plus - 8.dp) / goal)
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (n in 1..goal) {
                val filled = n <= glasses
                Box(
                    modifier = Modifier
                        .width(slot)
                        .height(44.dp)
                        .clickable(role = Role.Button) { onTapGlass(n) }
                        .semantics { contentDescription = "Glass $n of $goal" + if (filled) ", full" else ", empty" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (filled) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop,
                        contentDescription = null,
                        tint = if (filled) HomeColors.Workout.fill else HomeColors.SecondaryText,
                        modifier = Modifier.size(slot * 26f / 36f)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(plus)
                    .clip(CircleShape)
                    .border(1.dp, HomeColors.Border, CircleShape)
                    .clickable(enabled = glasses < goal, role = Role.Button) { onTapGlass(glasses + 1) }
                    .semantics { contentDescription = "Add a glass" },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, tint = HomeColors.OnSurface)
            }
        }
    }
}
