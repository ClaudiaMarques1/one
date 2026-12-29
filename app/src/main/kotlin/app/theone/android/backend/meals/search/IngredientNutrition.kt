package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.dto.RecipeIngredient
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.meals.foods.toIngredientFood
import kotlin.math.min
import kotlin.math.roundToInt

/** One row of `ingredient_nutrition.tsv`: values per 100 g, and typical weights in grams (null = unknown). */
data class IngredientFood(
    val names: List<String>,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val cupG: Double? = null,
    val pieceG: Double? = null,
    val bunchG: Double? = null,
    val packG: Double? = null,
    val sliceG: Double? = null,
    /** Herbs, spices, water: too little to matter, so an unreadable amount isn't reported. */
    val trace: Boolean = false,
    val cookingOil: Boolean = false
)

/** Estimated values per portion, and the ingredients that couldn't be counted. */
data class NutritionEstimate(val kcal: Int, val proteinG: Int, val carbsG: Int, val fatG: Int, val notCounted: List<String>)

/**
 * Estimates a recipe's calories and macros from its ingredients (#87) - TheMealDB has none. Names are matched
 * to [foods] by the longest known name they contain; amounts are turned into grams with typical weights.
 */
class IngredientNutrition(foods: List<IngredientFood>) {
    private val byName: List<Pair<String, IngredientFood>> = foods.flatMap { food -> food.names.map { normalize(it) to food } }

    /** The food [name] means, or null: "Chopped Red Onions" -> onion, "Chicken Stock" -> stock (not chicken). */
    fun find(name: String): IngredientFood? {
        val text = " ${normalize(name)} "
        var best: Triple<Int, Int, IngredientFood>? = null
        byName.forEach { (known, food) ->
            val at = text.lastIndexOf(" $known ")
            val current = best
            // Same length: the later word wins, as the noun comes last.
            if (at >= 0 && (current == null || known.length > current.first || (known.length == current.first && at > current.second))) {
                best = Triple(known.length, at, food)
            }
        }
        return best?.third
    }

    /**
     * Values per portion, rounded; null when there are no portions or nothing could be counted. An ingredient linked to
     * one of the user's [savedFoods] uses that food's values (#89).
     */
    fun estimate(ingredients: List<RecipeIngredient>, portions: Int, savedFoods: List<SavedFood> = emptyList()): NutritionEstimate? {
        if (portions < 1) return null
        var kcal = 0.0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0
        var counted = false
        val notCounted = mutableListOf<String>()
        ingredients.filter { it.name.isNotBlank() }.forEach { ingredient ->
            val generic = find(ingredient.name)
            val saved = savedFoods.firstOrNull { it.id == ingredient.foodId && ingredient.foodId.isNotEmpty() }
            val food = saved?.toIngredientFood(generic) ?: generic
            val grams = food?.let { grams(ingredient.qty, ingredient.unit, it) }
            if (food == null || grams == null) {
                if (food?.trace != true) notCounted += ingredient.name.trim()
            } else {
                counted = counted || !food.trace
                kcal += grams * food.kcal / 100
                protein += grams * food.proteinG / 100
                carbs += grams * food.carbsG / 100
                fat += grams * food.fatG / 100
            }
        }
        if (!counted) return null

        fun perPortion(total: Double) = (total / portions).roundToInt()
        return NutritionEstimate(perPortion(kcal), perPortion(protein), perPortion(carbs), perPortion(fat), notCounted.distinct())
    }

    companion object {
        /** Oil from this much up is for deep-frying: most stays in the pan, so it isn't counted. */
        private const val DEEP_FRY_G = 500.0
        private const val ML_PER_CUP = 240.0
        private const val DEFAULT_G_PER_ML = 0.6
        private const val JUICE_SHARE = 0.45

        private val GRAMS = mapOf(
            "g" to 1.0, "gr" to 1.0, "gm" to 1.0, "gram" to 1.0, "kg" to 1000.0, "kilo" to 1000.0, "kilogram" to 1000.0,
            "oz" to 28.35, "ounce" to 28.35, "lb" to 453.6, "pound" to 453.6
        )
        private val MILLILITRES = mapOf(
            "ml" to 1.0, "cl" to 10.0, "dl" to 100.0, "l" to 1000.0, "litre" to 1000.0, "liter" to 1000.0,
            "tsp" to 5.0, "teaspoon" to 5.0, "tb" to 15.0, "tbl" to 15.0, "tbsp" to 15.0, "tblsp" to 15.0,
            "tablespoon" to 15.0, "tblspoon" to 15.0, "cup" to 240.0, "pint" to 568.0, "quart" to 946.0
        )

        // Loose amounts, in grams; they count once when there's no number ("handful").
        private val LOOSE = mapOf(
            "pinch" to 0.5, "dash" to 1.0, "sprinkling" to 0.5, "sprinkle" to 0.5, "splash" to 10.0, "drizzle" to 10.0,
            "knob" to 15.0, "dusting" to 5.0, "handful" to 30.0, "handfull" to 30.0, "sprig" to 1.0, "leave" to 0.5, "leaf" to 0.5
        )
        private val CANS = setOf("can", "tin", "jar", "carton")
        private val PACKS = setOf("packet", "pack", "bag", "tub", "pot")
        private val WHOLES = setOf("bunch", "head", "bulb", "whole")

        private val NOT_LETTERS = Regex("""[^\p{L}\p{N}]+""")
        private val WORD = Regex("""\p{L}+""")
        private val RANGE = Regex("""^(?:[-–]|to )\s*(.+)$""")
        private val TIMES = Regex("""^[x×]\s*(.+)$""")
        private val INNER_WEIGHT = Regex("""(\(?)\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|oz|lb)\b""")
        private val CAN_WORD = Regex("can|tin|pack")
        private val NO_AMOUNT = Regex("fry|taste|serve|garnish|required|needed|topping|greas|glaze|brushing")

        /** Lowercase words with plurals cut, so "Tomatoes" and "tomato" match. */
        internal fun normalize(name: String): String =
            name.lowercase().split(NOT_LETTERS).filter { it.isNotEmpty() }.joinToString(" ") { singular(it) }

        private fun singular(word: String): String = when {
            word.length > 3 && word.endsWith("oes") -> word.dropLast(2)
            word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y"
            word.length > 2 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
            else -> word
        }

        /**
         * Grams of [food] for a quantity and the free text after it, or null when that can't be told:
         * 2 "tbs", 4 "(650g)", 2 "x 400g tins", 3 "-4 tbsp", 1 "large", 0 "handful"; not 0 "to taste".
         */
        internal fun grams(qty: Double, unit: String, food: IngredientFood): Double? {
            val grams = readGrams(qty, unit.lowercase().trim(), food) ?: return null
            val frying = food.cookingOil && (grams >= DEEP_FRY_G || "fry" in unit.lowercase())
            return grams.takeUnless { frying }
        }

        private fun readGrams(quantity: Double, unit: String, food: IngredientFood): Double? {
            var qty = quantity
            var text = unit
            RANGE.find(text)?.takeIf { qty > 0 }?.let { match ->
                val (upper, rest) = RecipeIdeaText.parseMeasure(match.groupValues[1])
                if (upper > 0) {
                    qty = (qty + upper) / 2
                    text = rest
                }
            }
            TIMES.find(text)?.takeIf { qty > 0 }?.let { match ->
                val (each, rest) = RecipeIdeaText.parseMeasure(match.groupValues[1])
                if (each > 0) {
                    qty *= each
                    text = rest
                }
            }
            val words = WORD.findAll(text).map { singular(it.value) }.toList()
            if ("juice" in text) return juiceGrams(qty, text, food)
            if ("zest" in text || "rind" in text) return 0.0
            if (qty <= 0) return if (NO_AMOUNT.containsMatchIn(text)) null else looseGrams(1.0, words, food)
            return measuredGrams(qty, text, words, food)
                ?: looseGrams(qty, words, food)
                ?: food.pieceG?.let { it * qty * sizeFactor(words) }
        }

        private fun measuredGrams(qty: Double, text: String, words: List<String>, food: IngredientFood): Double? {
            // Only a unit right after the quantity: in "4 (650g)" the g belongs to the 650.
            val first = words.firstOrNull().takeIf { text.firstOrNull()?.isLetter() == true }
            unitGrams(qty, first, food)?.let { return it }
            INNER_WEIGHT.find(text)?.let { match ->
                val weight = match.groupValues[2].replace(',', '.').toDouble() * (GRAMS[match.groupValues[3]] ?: 1.0)
                // "4 (650g)" is 650 g in all; "2 (400g) tins" and "2 400g" are per piece.
                val total = match.groupValues[1].isNotEmpty() && !CAN_WORD.containsMatchIn(text)
                return if (total) weight else qty * weight
            }
            return words.firstNotNullOfOrNull { unitGrams(qty, it, food) }
        }

        private fun unitGrams(qty: Double, word: String?, food: IngredientFood): Double? = GRAMS[word]?.let { qty * it }
            ?: MILLILITRES[word]?.let { qty * it * (food.cupG?.div(ML_PER_CUP) ?: DEFAULT_G_PER_ML) }

        private fun looseGrams(qty: Double, words: List<String>, food: IngredientFood): Double? = words.firstNotNullOfOrNull { word ->
            when (word) {
                in WHOLES -> food.bunchG ?: food.pieceG ?: if (word == "bunch") 30.0 else null
                "clove" -> food.pieceG
                in CANS -> food.packG ?: 400.0
                in PACKS -> food.packG ?: 200.0
                "stick" -> if ("butter" in food.names) 113.0 else null
                "slice", "strip" -> food.sliceG ?: min(20.0, food.pieceG?.div(5) ?: 20.0)
                else -> LOOSE[word]
            }?.let { it * qty }
        }

        private fun juiceGrams(qty: Double, text: String, food: IngredientFood): Double? {
            // "Juice of 2": the number comes after the word.
            val inText = RecipeIdeaText.parseMeasure(text.dropWhile { !it.isDigit() }).first
            val count = listOf(qty, inText).firstOrNull { it > 0 } ?: 1.0
            return food.pieceG?.let { it * count * JUICE_SHARE }
        }

        private fun sizeFactor(words: List<String>): Double = when {
            "large" in words -> 1.25
            "small" in words -> 0.7
            else -> 1.0
        }

        /** Reads the bundled table (tab-separated, `#` lines are comments; the last column names the USDA food). */
        fun parse(tsv: String): IngredientNutrition = IngredientNutrition(
            tsv.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.map { line ->
                val cells = line.split('\t')
                IngredientFood(
                    names = cells[0].split(','),
                    kcal = cells[2].toDouble(),
                    proteinG = cells[3].toDouble(),
                    carbsG = cells[4].toDouble(),
                    fatG = cells[5].toDouble(),
                    cupG = cells[6].toDoubleOrNull(),
                    pieceG = cells[7].toDoubleOrNull(),
                    bunchG = cells[8].toDoubleOrNull(),
                    packG = cells[9].toDoubleOrNull(),
                    sliceG = cells[10].toDoubleOrNull(),
                    trace = cells[11] == "t",
                    cookingOil = cells[11] == "o"
                )
            }.toList()
        )
    }
}
