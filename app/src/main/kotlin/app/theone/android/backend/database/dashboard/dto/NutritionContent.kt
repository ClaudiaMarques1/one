package app.theone.android.backend.database.dashboard.dto

/** A daily tip on Home (#94). [tag] is shown as `Tip · <tag>`; `Training day` / `Recovery` lead on training days. */
data class Tip(val id: String, val tag: String, val text: String)

/** Which section's accent a guide's tile and tag pill use. */
enum class GuideAccent { WORKOUT, MEALS, CALENDAR, DIARY }

data class GuideSection(val heading: String, val body: String, val foods: List<String> = emptyList())

/** A nutrition guide (#94, handover 3c). [icon] is a key the frontend maps to an icon. */
data class Guide(
    val id: String,
    val title: String,
    val minutes: Int,
    val accent: GuideAccent,
    val icon: String,
    val intro: String,
    val sections: List<GuideSection>
)

/** The bundled tips and guides (`assets/tips.json`, `assets/guides.json`) - app content, not user data. */
data class NutritionContent(val tips: List<Tip> = emptyList(), val guides: List<Guide> = emptyList()) {
    fun guide(id: String?): Guide? = guides.firstOrNull { it.id == id }
}
