package app.theone.android.backend.meals.foods

import app.theone.android.backend.database.meals.dto.MILLILITRES
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.meals.search.IngredientFood
import app.theone.android.backend.meals.search.IngredientNutrition

private const val MAX_SUGGESTIONS = 3
private const val ML_PER_CUP = 240.0

/**
 * Saved foods that could be the recipe ingredient [name] (#89): "rice" offers "Basmati rice". One name has to hold all of
 * the other's words and share its last one, the noun - so "chicken" doesn't offer "Chicken stock".
 */
fun suggestFoods(name: String, foods: List<SavedFood>): List<SavedFood> {
    val wanted = words(name)
    if (wanted.isEmpty()) return emptyList()
    return foods.filter { food ->
        val own = words(food.name)
        own.isNotEmpty() && own.last() == wanted.last() && (own.containsAll(wanted) || wanted.containsAll(own))
    }.take(MAX_SUGGESTIONS)
}

/** Without sizes such as "500g" in a product's name. */
private fun words(name: String): List<String> =
    IngredientNutrition.normalize(name).split(' ').filter { word -> word.isNotEmpty() && word.none { it.isDigit() } }

/** This food for the recipe estimate; typical weights (a piece, a cup) come from the [generic] food of the same kind. */
fun SavedFood.toIngredientFood(generic: IngredientFood?): IngredientFood = IngredientFood(
    names = listOf(name),
    kcal = kcal,
    proteinG = proteinG,
    carbsG = carbsG,
    fatG = fatG,
    cupG = if (unit == MILLILITRES) ML_PER_CUP else generic?.cupG,
    pieceG = generic?.pieceG,
    bunchG = generic?.bunchG,
    packG = packSize.takeIf { it > 0 } ?: generic?.packG,
    sliceG = generic?.sliceG,
    cookingOil = generic?.cookingOil == true
)
