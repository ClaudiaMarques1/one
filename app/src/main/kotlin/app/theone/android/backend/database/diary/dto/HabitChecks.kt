package app.theone.android.backend.database.diary.dto

/** The habit ticks of one day (`users/{uid}/habitChecks/{date}`): a key per ticked time, see `CheckItem.key`. */
data class HabitChecks(val done: List<String> = emptyList())
