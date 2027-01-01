package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.dto.OTHER_AISLE
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.database.meals.dto.RecipeIngredient

/** Pure helpers for Search Recipe (#87): rows, measures, aisles and the draft saved to Owned. */
object RecipeIdeaText {
    /** TheMealDB doesn't say how many a recipe serves; a guess the user can change. */
    const val DEFAULT_PORTIONS = 4

    /** "Chicken · Japanese · 9 ingredients" - parts that are blank are left out. */
    fun subtitle(idea: RecipeIdea): String = listOfNotNull(
        idea.category.takeIf { it.isNotBlank() },
        idea.area.takeIf { it.isNotBlank() && !it.equals("Unknown", ignoreCase = true) },
        idea.ingredients.size.takeIf { it > 0 }?.let { if (it == 1) "1 ingredient" else "$it ingredients" },
        idea.portions.takeIf { it > 0 }?.let { "serves $it" }
    ).joinToString(" · ")

    private val FRACTIONS = mapOf('½' to 0.5, '¼' to 0.25, '¾' to 0.75, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3, '⅛' to 0.125)

    // Mixed "1 1/2", fraction "1/2", number with an optional symbol "1½" / "200", or a symbol alone "½".
    private val LEADING_AMOUNT = Regex("""^(?:(\d+)\s+(\d+)/(\d+)|(\d+)/(\d+)|(\d+(?:[.,]\d+)?)\s*([½¼¾⅓⅔⅛])?|([½¼¾⅓⅔⅛]))""")

    /**
     * Splits a free-text measure into a quantity and the rest as the unit: "200g" -> 200 / "g",
     * "1 1/2 cups" -> 1.5 / "cups", "½ tsp" -> 0.5 / "tsp". No leading number -> 0 and the whole text ("pinch").
     */
    fun parseMeasure(measure: String): Pair<Double, String> {
        val text = measure.trim()
        val match = LEADING_AMOUNT.find(text) ?: return 0.0 to text
        val g = match.groupValues
        val qty = when {
            g[1].isNotEmpty() -> g[1].toDouble() + fraction(g[2], g[3])
            g[4].isNotEmpty() -> fraction(g[4], g[5])
            g[6].isNotEmpty() -> (g[6].replace(',', '.').toDoubleOrNull() ?: 0.0) + (FRACTIONS[g[7].firstOrNull()] ?: 0.0)
            else -> FRACTIONS[g[8].firstOrNull()] ?: 0.0
        }
        if (qty <= 0.0) return 0.0 to text
        return round2(qty) to text.substring(match.range.last + 1).trim()
    }

    private fun fraction(numerator: String, denominator: String): Double {
        val d = denominator.toDouble()
        return if (d == 0.0) 0.0 else numerator.toDouble() / d
    }

    private fun round2(value: Double) = Math.round(value * 100) / 100.0

    // Checked in this order: processed cupboard words win over the food they're made of ("chicken stock").
    private val AISLE_WORDS: List<Pair<String, List<String>>> = listOf(
        "Frozen" to listOf("frozen"),
        "Fruit & veg" to listOf("eggplant", "butternut"),
        "Cupboard" to listOf(
            "stock", "sauce", "powder", "paste", "oil", "vinegar", "flour", "sugar", "rice", "pasta", "spaghetti",
            "noodle", "tinned", "canned", "dried", "coconut milk", "peanut butter", "black pepper", "peppercorn", "chickpea",
            "starch", "cornflour", "breadcrumb"
        ),
        "Meat & fish" to listOf(
            "chicken", "beef", "pork", "lamb", "bacon", "sausage", "fish", "salmon", "tuna", "prawn", "shrimp",
            "cod", "turkey", "ham", "mince", "chorizo", "duck", "haddock", "mackerel"
        ),
        "Dairy & eggs" to listOf("milk", "cheese", "butter", "cream", "yogurt", "yoghurt", "egg", "parmesan", "mozzarella", "feta"),
        "Bakery" to listOf("bread", "bun", "tortilla", "pitta", "pita", "baguette", "naan", "wrap"),
        "Fruit & veg" to listOf(
            "onion", "garlic", "tomato", "potato", "carrot", "pepper", "lemon", "lime", "apple", "banana", "spinach",
            "lettuce", "mushroom", "ginger", "celery", "courgette", "zucchini", "broccoli", "cabbage", "leek", "chilli",
            "chili", "coriander", "cilantro", "parsley", "basil", "avocado", "cucumber", "peas", "aubergine",
            "eggplant", "orange", "berries", "spring onion", "shallot", "kale", "beans", "thyme", "rosemary", "mint"
        ),
        "Cupboard" to listOf("salt", "honey", "lentils", "chickpeas", "cumin", "paprika", "cinnamon", "oats", "nuts", "yeast")
    )

    /** A first guess at the shopping-list aisle from the ingredient's name; the editor can change it. */
    fun guessAisle(name: String): String {
        val lower = name.lowercase()
        return AISLE_WORDS.firstOrNull { (_, words) -> words.any { it in lower } }?.first ?: OTHER_AISLE
    }

    /**
     * The recipe the editor opens with on "Save to my recipes": name, ingredients and photo filled. TheMealDB has no
     * portions or nutrition: its recipes start at [DEFAULT_PORTIONS], and the editor estimates calories / macros ([IngredientNutrition]).
     */
    fun toRecipeDraft(idea: RecipeIdea): Recipe = Recipe(
        id = "",
        name = idea.name.trim(),
        portions = idea.portions.takeIf { it > 0 } ?: DEFAULT_PORTIONS,
        ingredients = idea.ingredients.map { ingredient ->
            val (qty, unit) = parseMeasure(ingredient.measure)
            RecipeIngredient(name = ingredient.name.trim(), qty = qty, unit = unit, aisle = guessAisle(ingredient.name))
        },
        imageUrl = idea.imageUrl
    )
}
