package app.theone.android.backend.database.dashboard.dao

import android.content.Context
import app.theone.android.backend.database.dashboard.dto.Guide
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.backend.database.dashboard.dto.GuideSection
import app.theone.android.backend.database.dashboard.dto.NutritionContent
import app.theone.android.backend.database.dashboard.dto.Tip
import org.json.JSONArray

/**
 * Reads the bundled tips and guides (#94), like `ExerciseCatalogLoader`: `org.json`, no new dependency.
 * Thin on purpose - the logic that uses the content (tip order, Today line) is pure and unit-tested;
 * JVM tests only see Android's stub `org.json`, so this file is checked on the device.
 */
object NutritionContentLoader {
    fun load(context: Context): NutritionContent = NutritionContent(
        tips = readArray(context, "tips.json").map { obj ->
            Tip(id = obj.getString("id"), tag = obj.getString("tag"), text = obj.getString("text"))
        },
        guides = readArray(context, "guides.json").map { obj ->
            val sections = obj.getJSONArray("sections")
            Guide(
                id = obj.getString("id"),
                title = obj.getString("title"),
                minutes = obj.getInt("minutes"),
                accent = GuideAccent.entries.firstOrNull { it.name.equals(obj.getString("section"), ignoreCase = true) }
                    ?: GuideAccent.MEALS,
                icon = obj.getString("icon"),
                intro = obj.getString("intro"),
                sections = List(sections.length()) { i ->
                    val section = sections.getJSONObject(i)
                    val foods = section.optJSONArray("foods") ?: JSONArray()
                    GuideSection(
                        heading = section.getString("heading"),
                        body = section.getString("body"),
                        foods = List(foods.length()) { foods.getString(it) }
                    )
                }
            )
        }
    )

    private fun readArray(context: Context, file: String) =
        JSONArray(context.assets.open(file).bufferedReader().use { it.readText() }).let { array ->
            List(array.length()) { array.getJSONObject(it) }
        }
}
