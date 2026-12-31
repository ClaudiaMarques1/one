package app.theone.android.backend.database.diary

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** In-memory [HabitCheckRepository]. Set [failNext] to make the next write fail, [failReads] to make reading fail. */
class FakeHabitCheckRepository : HabitCheckRepository {
    val stored = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    var failNext: Throwable? = null
    var failReads: Throwable? = null

    override fun observeChecks(date: String): Flow<Set<String>> =
        failReads?.let { error -> flow { throw error } } ?: stored.map { it[date].orEmpty() }

    override suspend fun setChecked(date: String, key: String, checked: Boolean) {
        failNext?.let {
            failNext = null
            throw it
        }
        val keys = stored.value[date].orEmpty()
        stored.value = stored.value + (date to if (checked) keys + key else keys - key)
    }
}
