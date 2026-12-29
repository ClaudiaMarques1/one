package app.theone.android.dashboard.guides.backend

import app.theone.android.backend.database.dashboard.dto.Guide
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.backend.database.dashboard.dto.Tip
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.dashboard.backend.DashboardText
import java.time.LocalDate

/** What the tip card shows (#94, handover 3a "Tip card"). */
data class TipCardUi(
    val id: String,
    /** `Tip · Protein`. */
    val label: String,
    val text: String,
    /** `1 of 5`. */
    val position: String,
    val saved: Boolean
)

/** A card in the Nutrition guides row. */
data class GuideCardUi(val id: String, val title: String, val readTime: String, val accent: GuideAccent, val icon: String)

// Pure: the ViewModel keeps only the tip index and saved ids; these turn them into what the cards say.
object NutritionText {
    /** Tags that lead on a training day (handover: "put tips tagged Training day or Recovery first"). */
    val TRAINING_TAGS = setOf("Training day", "Recovery")

    /**
     * Today's tip order: the list rotated by the date, so the first tip changes daily; on a training day the
     * Training day / Recovery tips move to the front, keeping that rotated order within each group.
     */
    fun tipOrder(tips: List<Tip>, date: LocalDate, trainingDay: Boolean): List<Tip> {
        if (tips.isEmpty()) return tips
        val start = Math.floorMod(date.toEpochDay(), tips.size.toLong()).toInt()
        val rotated = tips.drop(start) + tips.take(start)
        if (!trainingDay) return rotated
        val (training, rest) = rotated.partition { it.tag in TRAINING_TAGS }
        return training + rest
    }

    /** The card for [index] (Next tip just counts up; it loops here). Null when there are no tips. */
    fun tipCard(tips: List<Tip>, date: LocalDate, trainingDay: Boolean, index: Int, savedIds: Set<String>): TipCardUi? {
        val ordered = tipOrder(tips, date, trainingDay)
        if (ordered.isEmpty()) return null
        val at = Math.floorMod(index, ordered.size)
        val tip = ordered[at]
        return TipCardUi(
            id = tip.id,
            label = "Tip · ${tip.tag}",
            text = tip.text,
            position = "${at + 1} of ${ordered.size}",
            saved = tip.id in savedIds
        )
    }

    fun guideCards(guides: List<Guide>): List<GuideCardUi> =
        guides.map { GuideCardUi(it.id, it.title, readTime(it.minutes), it.accent, it.icon) }

    fun readTime(minutes: Int): String = "$minutes min read"

    /** The guide page's tag pill: `Guide · 5 min read`. */
    fun tagLine(minutes: Int): String = "Guide · ${readTime(minutes)}"

    /** The guide page's Today card line, from today's Meals targets (training targets on a training day). */
    fun todayLine(isTrainingDay: Boolean, kcal: Int, proteinG: Int, energy: EnergyUnit = EnergyUnit.KCAL): String {
        val target = "${DashboardText.kcal(kcal, energy)}\u00A0${energy.label}"
        return if (isTrainingDay) {
            "Today is a training day, so your targets are raised to $target and $proteinG\u00A0g protein."
        } else {
            "Today is a rest day. Your targets are $target and $proteinG\u00A0g protein."
        }
    }

    /** Adds or removes [id] - the Save / Saved and bookmark toggles. */
    fun toggle(ids: Set<String>, id: String): Set<String> = if (id in ids) ids - id else ids + id
}
