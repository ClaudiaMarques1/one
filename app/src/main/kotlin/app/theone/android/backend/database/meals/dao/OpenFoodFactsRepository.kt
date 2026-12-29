package app.theone.android.backend.database.meals.dao

import app.theone.android.backend.database.meals.FoodLookupRepository
import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.GRAMS
import app.theone.android.backend.database.meals.dto.MILLILITRES
import app.theone.android.backend.database.meals.dto.SOURCE_OPEN_FOOD_FACTS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.math.roundToInt

/**
 * [FoodLookupRepository] on Open Food Facts (#89; ODbL, credited in THIRD_PARTY_NOTICES.md). About 10 searches a minute are
 * allowed, so search on submit, never per keystroke. Word search tries products sold in Ireland first, then all.
 */
class OpenFoodFactsRepository(private val baseUrl: String = "https://world.openfoodfacts.org") : FoodLookupRepository {
    override suspend fun search(query: String): List<FoodDraft> = withContext(Dispatchers.IO) {
        val terms = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "$baseUrl/cgi/search.pl?search_terms=$terms&search_simple=1&action=process&json=1&page_size=20&fields=$FIELDS"
        products(MealsHttp.get("$url&tagtype_0=countries&tag_contains_0=contains&tag_0=ireland"))
            .ifEmpty { products(MealsHttp.get(url)) }
    }

    override suspend fun findByBarcode(barcode: String): FoodDraft? = withContext(Dispatchers.IO) {
        val code = barcode.filter { it.isDigit() }
        val body = MealsHttp.get("$baseUrl/api/v2/product/$code.json?fields=$FIELDS")
        body?.let { JSONObject(it).optJSONObject("product") }?.let(::toDraft)?.copy(barcode = code)
    }

    private fun products(body: String?): List<FoodDraft> {
        val products = body?.let { JSONObject(it).optJSONArray("products") } ?: return emptyList()
        return (0 until products.length())
            .mapNotNull { index -> products.optJSONObject(index)?.let(::toDraft) }
            .filter { it.name.isNotEmpty() }
    }

    private fun toDraft(product: JSONObject): FoodDraft {
        val values = product.optJSONObject("nutriments") ?: JSONObject()
        return productDraft(
            name = product.text("product_name"),
            brands = product.text("brands"),
            barcode = product.text("code"),
            quantity = product.text("quantity"),
            packSize = product.number("product_quantity"),
            packUnit = product.text("product_quantity_unit"),
            kcal = values.number("energy-kcal_100g"),
            kj = values.number("energy-kj_100g") ?: values.number("energy_100g"),
            proteinG = values.number("proteins_100g"),
            carbsG = values.number("carbohydrates_100g"),
            fatG = values.number("fat_100g")
        )
    }

    private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key).trim()

    private fun JSONObject.number(key: String): Double? = optDouble(key).takeUnless { it.isNaN() }

    private companion object {
        const val FIELDS = "code,product_name,brands,quantity,product_quantity,product_quantity_unit,nutriments"
    }
}

private const val KJ_PER_KCAL = 4.184
private val VOLUME = Regex("""\d\s*(ml|cl|dl|l|litres?|liters?)\b""", RegexOption.IGNORE_CASE)

private fun isDrink(packUnit: String, quantity: String): Boolean =
    packUnit.equals(MILLILITRES, ignoreCase = true) || (packUnit.isEmpty() && VOLUME.containsMatchIn(quantity))

/** An Open Food Facts product as a draft: kJ becomes kcal when that's all there is, and missing values stay null. */
internal fun productDraft(
    name: String,
    brands: String,
    barcode: String,
    quantity: String,
    packSize: Double?,
    packUnit: String,
    kcal: Double?,
    kj: Double?,
    proteinG: Double?,
    carbsG: Double?,
    fatG: Double?
): FoodDraft = FoodDraft(
    name = name,
    brand = brands.substringBefore(',').trim(),
    barcode = barcode,
    unit = if (isDrink(packUnit, quantity)) MILLILITRES else GRAMS,
    kcal = (kcal ?: kj?.div(KJ_PER_KCAL))?.takeIf { it >= 0 }?.roundToInt()?.toDouble(),
    proteinG = proteinG?.takeIf { it >= 0 },
    carbsG = carbsG?.takeIf { it >= 0 },
    fatG = fatG?.takeIf { it >= 0 },
    packSize = packSize?.takeIf { it > 0 },
    source = SOURCE_OPEN_FOOD_FACTS
)
