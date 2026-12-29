package app.theone.android.frontend.workout.cardio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.NordicWalking
import androidx.compose.material.icons.rounded.Rowing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsGymnastics
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.theone.android.R
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.backend.workout.cardio.Segment
import app.theone.android.frontend.shared.theme.CardioColors
import app.theone.android.frontend.shared.theme.CourseRunColors
import app.theone.android.frontend.shared.theme.WorkoutAccent

// Shared by the course list (5a), detail (5b) and course in progress (5e).

val CardioActivity.icon: ImageVector
    get() = when (this) {
        CardioActivity.RUNNING -> Icons.AutoMirrored.Rounded.DirectionsRun
        CardioActivity.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
        CardioActivity.JUMPING -> Icons.Rounded.SportsGymnastics
        CardioActivity.TREADMILL -> Icons.Rounded.Speed
        CardioActivity.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
        CardioActivity.CROSS_TRAINER -> Icons.Rounded.NordicWalking
        CardioActivity.ROWING -> Icons.Rounded.Rowing
    }

val Scene.icon: ImageVector
    get() = when (this) {
        Scene.COAST -> Icons.Rounded.Waves
        Scene.FOREST -> Icons.Rounded.Forest
        Scene.DESERT -> Icons.Rounded.Landscape
    }

val Scene.photo: Int
    get() = when (this) {
        Scene.COAST -> R.drawable.road_coast
        Scene.FOREST -> R.drawable.road_forest
        Scene.DESERT -> R.drawable.road_desert
    }

/** Bar height as a share of the chart (handover: 28 / 42 / 64 / 100 %). */
internal val Intensity.barHeight: Float
    get() = when (this) {
        Intensity.WARM -> 0.28f
        Intensity.EASY -> 0.42f
        Intensity.MODERATE -> 0.64f
        Intensity.HARD -> 1f
    }

/** Profile colour by intensity; also the Steps dots. */
@Composable
internal fun intensityColor(intensity: Intensity): Color = when (intensity) {
    Intensity.HARD -> WorkoutAccent
    Intensity.MODERATE -> CardioColors.Moderate
    Intensity.EASY -> CardioColors.Easy
    Intensity.WARM -> CardioColors.Warm
}

/** The course as bars, widths in proportion to time (list thumbnails and the detail card). */
@Composable
internal fun ProfileBars(segments: List<Segment>, gap: Dp, corner: Dp, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.Bottom) {
        segments.forEach { segment ->
            Box(
                modifier = Modifier
                    .weight(segment.seconds.toFloat().coerceAtLeast(1f))
                    .fillMaxHeight(segment.intensity.barHeight)
                    .fillMaxWidth()
                    .background(intensityColor(segment.intensity), RoundedCornerShape(topStart = corner, topEnd = corner))
            )
        }
    }
}

/**
 * 5e's course profile: one stepped outline (white 2.5dp stroke, faint fill), the finished part filled
 * in accent up to [progress], and a playhead reaching 6dp above the chart.
 */
@Composable
internal fun SteppedProfile(segments: List<Segment>, progress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val overshoot = 6.dp.toPx()
        val top = overshoot
        val chartHeight = size.height - top
        val total = segments.sumOf { it.seconds }.coerceAtLeast(1).toFloat()
        val path = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            segments.forEach { segment ->
                val y = size.height - chartHeight * segment.intensity.barHeight
                lineTo(x, y)
                x += size.width * segment.seconds / total
                lineTo(x, y)
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, CourseRunColors.ProfileFill)
        val doneX = size.width * progress.coerceIn(0f, 1f)
        clipRect(right = doneX) { drawPath(path, CourseRunColors.Fill.copy(alpha = 0.92f)) }
        drawPath(path, Color.White, style = Stroke(width = 2.5.dp.toPx(), join = StrokeJoin.Miter))
        val shadowX = doneX + 1.dp.toPx()
        drawLine(CourseRunColors.Shadow, Offset(shadowX, 0f), Offset(shadowX, size.height), strokeWidth = 4.dp.toPx())
        drawLine(Color.White, Offset(doneX, 0f), Offset(doneX, size.height), strokeWidth = 2.dp.toPx())
    }
}
