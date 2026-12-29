package app.theone.android.meals.backend

import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.meals.dto.Recipe
import kotlin.math.roundToInt

// #88: how many servings of a recipe were eaten. The planned meal stores the scaled kcal and macros, so the
// day's totals, the Week plan and the summary use them as they are; the shopping list scales by them too.

const val MIN_SERVINGS = 0.5
const val MAX_SERVINGS = 20.0
const val SERVINGS_STEP = 0.5
const val DEFAULT_SERVINGS = 1.0

fun nextServings(servings: Double): Double = (servings + SERVINGS_STEP).coerceAtMost(MAX_SERVINGS)

fun previousServings(servings: Double): Double = (servings - SERVINGS_STEP).coerceAtLeast(MIN_SERVINGS)

/** `1`, `1.5`, `2` - no trailing `.0`. */
fun formatServings(servings: Double): String =
    if (servings % 1.0 == 0.0) servings.toInt().toString() else servings.toString()

/** `1 serving`, `1.5 servings`. */
fun servingsLabel(servings: Double): String = "${formatServings(servings)} ${if (servings == 1.0) "serving" else "servings"}"

/** One planned meal from [this] recipe at [servings] portions: kcal and macros per portion x servings, rounded. */
fun Recipe.toPlannedMeal(date: String, slot: MealSlot, servings: Double = DEFAULT_SERVINGS): PlannedMeal = PlannedMeal(
    date = date,
    slot = slot.name,
    name = name,
    kcal = (kcal * servings).roundToInt(),
    proteinG = (proteinG * servings).roundToInt(),
    carbsG = (carbsG * servings).roundToInt(),
    fatG = (fatG * servings).roundToInt(),
    recipeId = id,
    servings = servings
)
