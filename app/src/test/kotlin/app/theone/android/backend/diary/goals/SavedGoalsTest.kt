package app.theone.android.backend.diary.goals

import app.theone.android.backend.database.diary.GoalRepository
import app.theone.android.backend.database.diary.dto.Goal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Reading the goals to schedule reminders again after a sign-in (#155). */
@OptIn(ExperimentalCoroutinesApi::class)
class SavedGoalsTest {
    private fun repository(goals: Flow<List<Goal>>) = object : GoalRepository {
        override fun observeGoals() = goals

        override suspend fun addGoal(goal: Goal) = error("not used")

        override suspend fun updateGoal(goal: Goal) = error("not used")

        override suspend fun deleteGoal(id: String) = error("not used")
    }

    @Test
    fun `waits for goals that arrive after the sign-in`() = runTest {
        val goals = flow {
            emit(emptyList())
            delay(2_000)
            emit(listOf(Goal(name = "Sleep better")))
        }

        assertEquals(listOf("Sleep better"), savedGoals(repository(goals), timeoutMillis = 30_000).map { it.name })
        assertEquals(2_000, currentTime)
    }

    @Test
    fun `gives up when there are no goals`() = runTest {
        val goals = flow<List<Goal>> {
            emit(emptyList())
            delay(60_000)
        }

        assertEquals(emptyList<Goal>(), savedGoals(repository(goals), timeoutMillis = 30_000))
        assertEquals(30_000, currentTime)
    }

    @Test
    fun `a read that fails gives no goals`() = runTest {
        val goals = flow<List<Goal>> { error("permission denied") }

        assertEquals(emptyList<Goal>(), savedGoals(repository(goals), timeoutMillis = 30_000))
    }
}
