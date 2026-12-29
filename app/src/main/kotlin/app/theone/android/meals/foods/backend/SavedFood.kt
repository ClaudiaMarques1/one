package app.theone.android.meals.foods.backend

import app.theone.android.meals.backend.MealSlot
import app.theone.android.meals.backend.PlannedMeal
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

const val GRAMS = "g"
const val MILLILITRES = "ml"
const val SOURCE_OWN = "own"
const val SOURCE_OPEN_FOOD_FACTS = "openfoodfacts"
const val DEFAULT_FOOD_AMOUNT = 100.0

/** A food the user saved (`users/{uid}/foods`, #89). Values are per 100 [unit]. */
data class SavedFood(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val barcode: String = "",
    /** [GRAMS], or [MILLILITRES] for drinks. */
    val unit: String = GRAMS,
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    /** In [unit]; 0 = unknown. */
    val packSize: Double = 0.0,
    val source: String = SOURCE_OWN,
    val createdAt: Long = System.currentTimeMillis(),
    /** Also listed in the Add sheet's Favourites tab. */
    val favourite: Boolean = false
)

/** A food on its way in - looked up, or being edited. A null value isn't known yet, so the form asks for it. */
data class FoodDraft(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val barcode: String = "",
    val unit: String = GRAMS,
    val kcal: Double? = null,
    val proteinG: Double? = null,
    val carbsG: Double? = null,
    val fatG: Double? = null,
    val packSize: Double? = null,
    val source: String = SOURCE_OWN,
    val createdAt: Long = System.currentTimeMillis(),
    val favourite: Boolean = false
) {
    /** The food to save, or null while the name or a value is missing or impossible. */
    fun toSaved(): SavedFood? {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || kcal == null || proteinG == null || carbsG == null || fatG == null) return null
        if (kcal < 0 || listOf(proteinG, carbsG, fatG, packSize ?: 0.0).any { it < 0 } || tooManyGrams()) return null
        return SavedFood(
            id = id,
            name = trimmed,
            brand = brand.trim(),
            barcode = barcode,
            unit = unit,
            kcal = kcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            packSize = packSize ?: 0.0,
            source = source,
            createdAt = createdAt,
            favourite = favourite
        )
    }

    /** 100 g can't hold more than 100 g of protein, carbs and fat (a little slack for rounding on labels). */
    fun tooManyGrams(): Boolean = unit == GRAMS && (proteinG ?: 0.0) + (carbsG ?: 0.0) + (fatG ?: 0.0) > MAX_GRAMS_PER_100
}

private const val MAX_GRAMS_PER_100 = 101.0

fun SavedFood.toDraft(): FoodDraft =
    FoodDraft(id, name, brand, barcode, unit, kcal, proteinG, carbsG, fatG, packSize.takeIf { it > 0 }, source, createdAt, favourite)

/** kcal and grams for an amount of a food. */
data class FoodValues(val kcal: Double, val proteinG: Double, val carbsG: Double, val fatG: Double)

fun SavedFood.valuesFor(amount: Double): FoodValues =
    FoodValues(kcal * amount / 100, proteinG * amount / 100, carbsG * amount / 100, fatG * amount / 100)

/** A food picked in the Add sheet, and how much of it. */
data class FoodPortion(val food: SavedFood, val amount: Double)

/** The values are copied in, like every planned meal, so editing the food later doesn't change past days. */
fun FoodPortion.toPlannedMeal(date: String, slot: MealSlot): PlannedMeal {
    val values = food.valuesFor(amount)
    return PlannedMeal(
        date = date,
        slot = slot.name,
        name = "${food.name} (${formatAmount(amount)} ${food.unit})",
        kcal = values.kcal.roundToInt(),
        proteinG = values.proteinG.roundToInt(),
        carbsG = values.carbsG.roundToInt(),
        fatG = values.fatG.roundToInt()
    )
}

/** `150`, `8.9`: up to [decimals] decimals, no trailing zeros. */
fun formatAmount(value: Double, decimals: Int = 2): String =
    BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** A typed number of at least 0, with a comma or a point; null when blank or not a number. */
fun parseDecimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 && it.isFinite() }

/** An amount someone could eat: above 0. */
fun parsePortion(text: String): Double? = parseDecimal(text)?.takeIf { it > 0.0 && it <= MAX_PORTION }

private const val MAX_PORTION = 10_000.0

/** The same code can come with or without leading zeros (UPC-A and EAN-13). */
fun sameBarcode(a: String, b: String): Boolean = a.isNotEmpty() && a.trimStart('0') == b.trimStart('0')

/** Foods whose name or brand has every word of [query]. */
fun List<SavedFood>.matching(query: String): List<SavedFood> {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return filter { food -> words.all { "${food.name} ${food.brand}".contains(it, ignoreCase = true) } }
}
