package app.theone.android.frontend.calendar

import androidx.compose.foundation.layout.size
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.workout.dto.StrengthSet

internal fun exerciseSummaryLabel(sets: List<StrengthSet>, unit: WeightUnit = WeightUnit.KG): String {
    if (sets.isEmpty()) return "0 × 0"
    val reps = sets.map { it.reps }
    val repsLabel = if (reps.distinct().size == 1) reps.first().toString() else "${reps.min()}-${reps.max()}"
    val weightLabel = weightRangeLabel(sets.map { it.weightKg }, unit)
    val base = "${sets.size} × $repsLabel"
    return if (weightLabel == null) base else "$base · $weightLabel ${unit.label}"
}

internal fun weightRangeLabel(weights: List<Double>, unit: WeightUnit = WeightUnit.KG): String? {
    if (weights.all { it == 0.0 }) return null
    val distinct = weights.distinct()
    if (distinct.size == 1) return formatWeight(distinct.first(), unit)
    return "${formatWeight(weights.min(), unit)}-${formatWeight(weights.max(), unit)}"
}

internal fun formatWeight(weightKg: Double, unit: WeightUnit = WeightUnit.KG): String = unit.format(weightKg)
