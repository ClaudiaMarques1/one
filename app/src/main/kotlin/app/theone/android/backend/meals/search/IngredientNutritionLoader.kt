package app.theone.android.backend.meals.search

import android.content.Context

/** Reads the bundled USDA table (`assets/ingredient_nutrition.tsv`, #87); the parsing is in [IngredientNutrition]. */
object IngredientNutritionLoader {
    fun load(context: Context): IngredientNutrition =
        IngredientNutrition.parse(context.assets.open("ingredient_nutrition.tsv").bufferedReader().use { it.readText() })
}
