package app.theone.android.workout.cardio.backend

import java.text.NumberFormat
import java.util.Locale

// Step courses (#108): steps are estimated from pace, like distance - no step sensor. Placeholder numbers,
// like the speed targets: cadence rises with speed, so a faster pace reaches the steps sooner.

/** Below this a speed counts as walking. */
private const val RUN_FROM_KMH = 7.5

/** Estimated steps per minute at [kmh]: walking `100 + 6 x (kmh - 4)`, running `150 + 2.5 x (kmh - 8)`. */
fun stepsPerMinute(kmh: Double): Double = when {
    kmh <= 0.0 -> 0.0
    kmh < RUN_FROM_KMH -> maxOf(60.0, 100 + 6 * (kmh - 4))
    else -> 150 + 2.5 * (kmh - 8)
}

fun stepsPerSecond(kmh: Double): Double = stepsPerMinute(kmh) / 60

/** `10,000` - steps with a thousands separator. */
fun formatSteps(steps: Int): String = NumberFormat.getIntegerInstance(Locale.ENGLISH).format(steps)

/** `12500` -> `12,500`, digit by digit (keeps whatever is typed, e.g. a leading 0), for the goal field. */
fun groupDigits(digits: String): String = buildString {
    digits.forEachIndexed { i, c ->
        if (i > 0 && (digits.length - i) % 3 == 0) append(',')
        append(c)
    }
}

/** Where cursor [offset] in the digits lands in [groupDigits]'s text: past the commas before it. */
fun groupedOffset(digits: String, offset: Int): Int =
    offset + (1 until offset).count { i -> (digits.length - i) % 3 == 0 }
