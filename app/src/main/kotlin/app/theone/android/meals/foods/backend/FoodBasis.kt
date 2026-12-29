package app.theone.android.meals.foods.backend

import app.theone.android.backend.database.meals.dto.formatAmount
import app.theone.android.backend.database.meals.dto.parseDecimal

/** What the values typed in the food form are for (#89). A food always stores them per 100 g or ml. */
enum class FoodBasis {
    ONE,
    HUNDRED,
    PACK,

    /** A meal's totals, logged as they are instead of saved as a food. */
    MEAL;

    /** In the food's unit; null for a meal, or a pack of unknown size. */
    fun amount(packSize: Double?): Double? = when (this) {
        ONE -> 1.0
        HUNDRED -> 100.0
        PACK -> packSize?.takeIf { it > 0 }
        MEAL -> null
    }

    fun label(unit: String): String = when (this) {
        ONE -> "1 $unit"
        HUNDRED -> "100 $unit"
        PACK -> "Whole pack"
        MEAL -> "Whole meal"
    }
}

private const val STORED_DECIMALS = 6

/** A number in the form: the typed [text] and its [exact] value, so switching the basis back and forth loses nothing. */
data class FoodNumber(val text: String = "", val exact: Double? = parseDecimal(text)) {
    /** Converted from one basis to another; as typed when there is nothing to convert. */
    fun converted(from: FoodBasis, to: FoodBasis, packSize: Double?): FoodNumber {
        val old = from.amount(packSize)
        val new = to.amount(packSize)
        return if (from == to || exact == null || old == null || new == null) this else of(exact * new / old)
    }

    /** The value per 100 g or ml, or null while it can't be known. */
    fun per100(basis: FoodBasis, packSize: Double?): Double? {
        val amount = basis.amount(packSize) ?: return null
        return exact?.let { formatAmount(it * 100 / amount, STORED_DECIMALS).toDouble() }
    }

    companion object {
        fun of(value: Double?): FoodNumber =
            if (value == null) FoodNumber() else FoodNumber(formatAmount(value, if (value < 10) 3 else 2), value)
    }
}

/**
 * Whether the form can go from one basis to another. With values typed, a pack of unknown size would leave them unconverted
 * under the wrong label, so its size comes first. A meal's totals are never converted, only relabelled.
 */
fun canSwitchBasis(from: FoodBasis, to: FoodBasis, packSize: Double?, hasValues: Boolean): Boolean {
    if (from == to || to == FoodBasis.MEAL || !hasValues) return true
    val needsPack = from == FoodBasis.PACK || to == FoodBasis.PACK
    return !needsPack || FoodBasis.PACK.amount(packSize) != null
}

/** The quick choice an [amount] matches: 1, 100 or the whole pack; null for any other. */
fun basisOf(amount: Double?, packSize: Double): FoodBasis? =
    listOf(FoodBasis.ONE, FoodBasis.HUNDRED, FoodBasis.PACK).firstOrNull { amount != null && it.amount(packSize) == amount }
