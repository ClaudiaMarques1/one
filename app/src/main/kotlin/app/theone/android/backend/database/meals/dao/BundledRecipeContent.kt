package app.theone.android.backend.database.meals.dao

import android.content.Context
import app.theone.android.backend.database.meals.dto.IdeaIngredient
import app.theone.android.backend.database.meals.dto.RecipeIdea
import org.json.JSONArray
import org.json.JSONObject

/** Reads the app's own recipes (#178) from `assets/recipes/recipes.json`: cuisines TheMealDB doesn't have. */
object BundledRecipeContent {
    fun load(context: Context): List<RecipeIdea> {
        val recipes = JSONArray(context.assets.open("recipes/recipes.json").bufferedReader().use { it.readText() })
        return List(recipes.length()) { toIdea(recipes.getJSONObject(it)) }
    }

    private fun toIdea(json: JSONObject): RecipeIdea {
        val ingredients = json.getJSONArray("ingredients")
        return RecipeIdea(
            id = json.getString("id"),
            name = json.getString("name"),
            category = json.getString("category"),
            area = json.getString("area"),
            instructions = json.getString("instructions"),
            portions = json.getInt("portions"),
            ingredients = List(ingredients.length()) { i ->
                val ingredient = ingredients.getJSONObject(i)
                IdeaIngredient(ingredient.getString("name"), ingredient.getString("measure"))
            }
        )
    }
}
