package app.theone.android.backend.database.meals.dto

/** One ingredient line as TheMealDB gives it: the amount is free text ("200g", "1 1/2 cups", "pinch"). */
data class IdeaIngredient(val name: String, val measure: String)

/**
 * A recipe found in Meals -> Recipes -> Search Recipe (#87). [portions] is 0 when the source doesn't say. Not stored: "Save to my recipes" turns it
 * into a [Recipe] draft ([RecipeIdeaText.toRecipeDraft]).
 */
data class RecipeIdea(
    val id: String,
    val name: String,
    val category: String = "",
    val area: String = "",
    val instructions: String = "",
    val ingredients: List<IdeaIngredient> = emptyList(),
    val sourceUrl: String = "",
    val imageUrl: String = "",
    val portions: Int = 0
)
