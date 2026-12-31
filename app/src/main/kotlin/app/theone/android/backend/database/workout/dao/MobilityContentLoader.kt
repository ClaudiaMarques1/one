package app.theone.android.backend.database.workout.dao

import android.content.Context
import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityMove
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.backend.database.workout.dto.StretchGroup
import org.json.JSONArray
import org.json.JSONObject

/** Reads the bundled Mobility routines (#111), like `NutritionContentLoader`: `org.json`, no new dependency. */
object MobilityContentLoader {
    fun load(context: Context): List<MobilityRoutine> {
        val routines = JSONArray(context.assets.open("mobility.json").bufferedReader().use { it.readText() })
        return List(routines.length()) { toRoutine(routines.getJSONObject(it)) }
    }

    private fun toRoutine(json: JSONObject): MobilityRoutine {
        val moves = json.getJSONArray("moves")
        return MobilityRoutine(
            id = json.getString("id"),
            category = MobilityCategory.valueOf(json.getString("category")),
            group = StretchGroup.entries.firstOrNull { it.name == json.optString("group") },
            name = json.getString("name"),
            minutes = json.getInt("minutes"),
            level = json.getString("level"),
            description = json.getString("description"),
            moves = List(moves.length()) { i ->
                val move = moves.getJSONObject(i)
                MobilityMove(move.getString("name"), move.getString("hold"), move.getString("cue"))
            }
        )
    }
}
