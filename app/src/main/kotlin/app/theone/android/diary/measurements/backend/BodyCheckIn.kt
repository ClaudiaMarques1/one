package app.theone.android.diary.measurements.backend

import app.theone.android.settings.backend.Units
import app.theone.android.ui.formatDisplayDate
import kotlin.math.abs

/** One day's body check-in (#90), stored in metric; null = not measured. [id] is the date, so a day has one. */
data class BodyCheckIn(
    val id: String = "",
    /** ISO `yyyy-MM-dd`. */
    val date: String = "",
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val hipsCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

enum class BodyMeasure(val label: String) {
    WEIGHT("Weight"),
    WAIST("Waist"),
    CHEST("Chest"),
    HIPS("Hips"),
    ARM("Arm"),
    THIGH("Thigh");

    fun unitLabel(units: Units): String = if (this == WEIGHT) units.weight.label else units.length.label

    /** A stored value as a number in the chosen unit. */
    fun format(value: Double, units: Units): String = if (this == WEIGHT) units.weight.format(value) else units.length.format(value)

    fun toMetric(value: Double, units: Units): Double = if (this == WEIGHT) units.weight.toKg(value) else units.length.toCm(value)
}

private const val MAX_TYPED = 1000.0
private const val MINUS = "−"

// Extensions, not members: Firestore would write a public getter into each document.
fun BodyCheckIn.value(measure: BodyMeasure): Double? = when (measure) {
    BodyMeasure.WEIGHT -> weightKg
    BodyMeasure.WAIST -> waistCm
    BodyMeasure.CHEST -> chestCm
    BodyMeasure.HIPS -> hipsCm
    BodyMeasure.ARM -> armCm
    BodyMeasure.THIGH -> thighCm
}

/** The form's text for each measure. */
fun BodyCheckIn.toTyped(units: Units): Map<BodyMeasure, String> =
    BodyMeasure.entries.associateWith { measure -> value(measure)?.let { measure.format(it, units) }.orEmpty() }

/** Blank, or a number above 0; a comma works as the decimal separator. */
fun isValidMeasure(text: String): Boolean = text.isBlank() || parseMeasure(text) != null

private fun parseMeasure(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 && it <= MAX_TYPED }

/**
 * This check-in with the form's values, or null when nothing is filled in or something isn't a number. A field left as
 * it was keeps its exact stored value, so editing in other units doesn't shift the rest.
 */
fun BodyCheckIn.withTyped(typed: Map<BodyMeasure, String>, units: Units): BodyCheckIn? {
    if (typed.values.any { !isValidMeasure(it) }) return null
    val before = toTyped(units)

    fun read(measure: BodyMeasure): Double? {
        val text = typed[measure].orEmpty()
        return if (text == before[measure]) value(measure) else parseMeasure(text)?.let { measure.toMetric(it, units) }
    }
    val result = copy(
        weightKg = read(BodyMeasure.WEIGHT),
        waistCm = read(BodyMeasure.WAIST),
        chestCm = read(BodyMeasure.CHEST),
        hipsCm = read(BodyMeasure.HIPS),
        armCm = read(BodyMeasure.ARM),
        thighCm = read(BodyMeasure.THIGH)
    )
    return result.takeIf { checkIn -> BodyMeasure.entries.any { checkIn.value(it) != null } }
}

/** `72.4 kg · Waist 80 cm · Hips 95 cm`. */
fun BodyCheckIn.summary(units: Units): String = BodyMeasure.entries.mapNotNull { measure ->
    val amount = value(measure)?.let { "${measure.format(it, units)} ${measure.unitLabel(units)}" }
    amount?.let { if (measure == BodyMeasure.WEIGHT) it else "${measure.label} $it" }
}.joinToString(" · ")

/** `−0.6 kg since 01-12-2026`: the newest weight against the one before; null until there are two. Newest first. */
fun weightChange(checkIns: List<BodyCheckIn>, units: Units): String? {
    val (latest, before) = checkIns.filter { it.weightKg != null }.take(2).takeIf { it.size == 2 } ?: return null
    val delta = latest.weightKg!! - before.weightKg!!
    val amount = units.weight.format(abs(delta))
    val since = formatDisplayDate(before.date)
    return if (amount == "0") "Same weight as $since" else "${if (delta > 0) "+" else MINUS}$amount ${units.weight.label} since $since"
}
