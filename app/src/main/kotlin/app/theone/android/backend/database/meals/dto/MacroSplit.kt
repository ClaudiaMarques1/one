package app.theone.android.backend.database.meals.dto

import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * How a day's calories are shared between carbs, fat and protein, in whole % that are multiples of
 * [STEP] (#121). Only a split that adds up to 100% is saved as targets.
 */
data class MacroSplit(val carbsPct: Int, val fatPct: Int, val proteinPct: Int) {
    val total: Int get() = carbsPct + fatPct + proteinPct
    val isComplete: Boolean get() = total == 100

    /** The targets for [kcal] with this split: grams = kcal x % / kcal per gram, rounded. */
    fun targetsFor(kcal: Int) = MealTargets(
        kcal = kcal,
        proteinG = grams(kcal, proteinPct, KCAL_PER_G_PROTEIN),
        carbsG = grams(kcal, carbsPct, KCAL_PER_G_CARBS),
        fatG = grams(kcal, fatPct, KCAL_PER_G_FAT),
        carbsPct = carbsPct,
        fatPct = fatPct,
        proteinPct = proteinPct
    )

    /** "Total 100%", or what to add / remove to get there. */
    fun totalLine(): String = when {
        total < 100 -> "Total $total% · add ${100 - total}%"
        total > 100 -> "Total $total% · remove ${total - 100}%"
        else -> "Total 100%"
    }

    fun withCarbs(pct: Int) = copy(carbsPct = clamp(pct))

    fun withFat(pct: Int) = copy(fatPct = clamp(pct))

    fun withProtein(pct: Int) = copy(proteinPct = clamp(pct))

    companion object {
        const val STEP = 5
        const val KCAL_PER_G_CARBS = 4
        const val KCAL_PER_G_PROTEIN = 4
        const val KCAL_PER_G_FAT = 9

        /** The old default gram targets, to the nearest 5%. */
        val DEFAULT = MacroSplit(carbsPct = 45, fatPct = 30, proteinPct = 25)

        fun grams(kcal: Int, pct: Int, kcalPerGram: Int): Int = (kcal * pct / 100.0 / kcalPerGram).roundToInt()

        private fun clamp(pct: Int) = pct.coerceIn(0, 100)

        /**
         * The split [targets] use: their own % when they add up to 100, else (targets saved before #121)
         * each macro's share of the macros' calories, rounded to [STEP]s that still add up to 100.
         */
        fun of(targets: MealTargets): MacroSplit {
            val stored = MacroSplit(targets.carbsPct, targets.fatPct, targets.proteinPct)
            if (stored.isComplete) return stored
            val kcal = listOf(
                targets.carbsG * KCAL_PER_G_CARBS,
                targets.fatG * KCAL_PER_G_FAT,
                targets.proteinG * KCAL_PER_G_PROTEIN
            )
            val sum = kcal.sum()
            if (sum <= 0) return DEFAULT
            // Largest remainder over 20 steps of 5%.
            val steps = 100 / STEP
            val exact = kcal.map { it * steps.toDouble() / sum }
            val whole = exact.map { floor(it).toInt() }.toMutableList()
            exact.indices
                .sortedByDescending { exact[it] - whole[it] }
                .take(steps - whole.sum())
                .forEach { whole[it]++ }
            return MacroSplit(whole[0] * STEP, whole[1] * STEP, whole[2] * STEP)
        }

        /** [targets] with grams worked out from their split - converts pre-#121 gram targets. */
        fun normalized(targets: MealTargets): MealTargets = of(targets).targetsFor(targets.kcal)
    }
}
