package app.theone.android.meals.foods.frontend

import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.database.meals.dto.formatAmount
import app.theone.android.backend.database.meals.dto.valuesFor
import app.theone.android.backend.database.settings.dto.EnergyUnit

/** `525 kcal · P 13.4 · C 112.5 · F 1.7` for [amount] of the food; two decimals for small amounts, such as 1 g. */
internal fun foodValuesLine(food: SavedFood, amount: Double, energy: EnergyUnit): String {
    val values = food.valuesFor(amount)
    val small = amount < 10
    val grams = if (small) 2 else 1
    val calories = formatAmount(energy.fromKcal(values.kcal), if (small) 2 else 0)
    return "$calories ${energy.label} · P ${formatAmount(values.proteinG, grams)}" +
        " · C ${formatAmount(values.carbsG, grams)} · F ${formatAmount(values.fatG, grams)}"
}

/** Under a saved food: `Tesco · 100 g: 350 kcal · P 8.9 · C 75 · F 1.1`. */
internal fun foodLine(food: SavedFood, energy: EnergyUnit): String =
    listOf(food.brand, "100 ${food.unit}: ${foodValuesLine(food, 100.0, energy)}").filter { it.isNotEmpty() }.joinToString(" · ")

/** Under a search result; one without all its values says so. */
internal fun resultLine(result: FoodDraft, energy: EnergyUnit): String =
    result.toSaved()?.let { foodLine(it, energy) }
        ?: listOf(result.brand, "Some values missing").filter { it.isNotEmpty() }.joinToString(" · ")

/** The form's `1 g`, and `Whole pack (500 g)` when the pack size is known: label to values. */
internal fun foodTable(food: SavedFood, energy: EnergyUnit): List<Pair<String, String>> = buildList {
    add("1 ${food.unit}" to foodValuesLine(food, 1.0, energy))
    add("100 ${food.unit}" to foodValuesLine(food, 100.0, energy))
    if (food.packSize > 0) add("Whole pack (${formatAmount(food.packSize)} ${food.unit})" to foodValuesLine(food, food.packSize, energy))
}
