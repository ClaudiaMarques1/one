package app.theone.android.meals.backend

import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.StrengthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A workout logged on [date] - what makes it a training day in Meals. */
data class LoggedWorkout(val date: String, val name: String, val createdAt: Long)

/**
 * Strength workouts (newest first) then saved cardio courses (#85: cardio days count as training days),
 * so on a day with both, the strength workout is the one Meals names.
 */
fun loggedWorkouts(strength: StrengthRepository, cardio: CardioRepository): Flow<List<LoggedWorkout>> =
    combine(strength.observeSessions(), cardio.observeSessions()) { sessions, courses ->
        sessions.map { LoggedWorkout(it.date, it.templateName.ifBlank { "Workout" }, it.createdAt) } +
            courses.map { LoggedWorkout(it.date, it.courseName.ifBlank { "Cardio" }, it.createdAt) }
    }
