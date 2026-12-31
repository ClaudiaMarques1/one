package app.theone.android.backend.workout.mobility

import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.backend.database.workout.dto.StretchGroup

/** What a category's moves are called: poses, moves or stretches. */
val MobilityCategory.noun: String
    get() = when (this) {
        MobilityCategory.YOGA -> "poses"
        MobilityCategory.PILATES -> "moves"
        MobilityCategory.STRETCHING -> "stretches"
    }

fun MobilityRoutine.countLabel(): String = "${moves.size} ${category.noun}"

/** "8 min · 6 stretches · Cool-down" */
fun MobilityRoutine.meta(): String = "$minutes min · ${countLabel()} · $level"

/** A heading ([title] is null for none) and its routines. */
data class MobilityGroup(val title: String?, val routines: List<MobilityRoutine>)

data class MobilityListState(
    /** The category picked in the rail; none is shown as selected while searching. */
    val category: MobilityCategory = MobilityCategory.YOGA,
    val query: String = "",
    val heading: String = "",
    val groups: List<MobilityGroup> = emptyList()
) {
    val searching: Boolean get() = query.isNotBlank()
}

/** The Mobility tab: one category, or a search of names across all three. Stretching is grouped, except in a search. */
fun mobilityList(routines: List<MobilityRoutine>, category: MobilityCategory, query: String): MobilityListState {
    val wanted = query.trim()
    val shown = if (wanted.isEmpty()) {
        routines.filter { it.category == category }
    } else {
        routines.filter { it.name.contains(wanted, ignoreCase = true) }
    }
    val heading = when {
        wanted.isEmpty() -> "${category.label.uppercase()} · ${shown.size}"
        shown.size == 1 -> "1 RESULT"
        else -> "${shown.size} RESULTS"
    }
    val groups = when {
        shown.isEmpty() -> emptyList()
        wanted.isEmpty() && category == MobilityCategory.STRETCHING -> StretchGroup.entries.mapNotNull { group ->
            shown.filter { it.group == group }.takeIf { it.isNotEmpty() }?.let { MobilityGroup(group.label, it) }
        }
        else -> listOf(MobilityGroup(null, shown))
    }
    return MobilityListState(category, query, heading, groups)
}
