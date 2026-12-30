package app.theone.android.backend.database.diary

import kotlinx.coroutines.flow.Flow

/** The habits ticked on a day (#137). Dates are "yyyy-MM-dd" keys. */
interface HabitCheckRepository {
    /** The keys ticked on [date]; empty when there are none or nobody is signed in. */
    fun observeChecks(date: String): Flow<Set<String>>

    suspend fun setChecked(date: String, key: String, checked: Boolean)
}
