package app.theone.android.backend.dashboard

import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.diary.goals.GoalToday
import app.theone.android.backend.meals.MealsDay
import app.theone.android.backend.workout.planner.PlanSnapshot
import app.theone.android.backend.workout.planner.TrainingWeek
import app.theone.android.backend.workout.sessions.lastDurationMinutes
import app.theone.android.backend.workout.sessions.weekPrs
import java.time.LocalDate
import java.time.LocalDateTime

// Home dashboard (#82): one screen state built from each section's own ViewModel data (Home never reads a
// repository). Pure, so the whole mapping is unit-tested; the composables only render it.

data class MacroUi(val label: String, val value: String, val progress: Float)

data class TodayUi(
    val ring: CalorieRing,
    val eatenLine: String,
    /** `Target +200 kcal on training days`; null on a rest day. */
    val note: String?,
    val macros: List<MacroUi>,
    val water: Int,
    val waterGoal: Int,
    val waterLine: String
)

data class UpNextUi(
    val label: String,
    val name: String,
    val detail: String,
    /** A template id or a cardio plan id (`PlanOptions`). Set only when the session is today - the card then shows Start. */
    val startTemplateId: String?
)

data class WeekUi(
    val range: String,
    val cells: List<WeekCell>,
    val workouts: String,
    val prs: String,
    val sleep: String,
    /** `Bench press 72.5 kg × 5 on Tuesday`; null hides the banner. */
    val newBest: String?
)

data class DashboardUi(
    val greeting: String,
    val dateLine: String,
    val today: TodayUi,
    /** Null hides the card (no plan, or nothing ahead). */
    val upNext: UpNextUi?,
    val week: WeekUi,
    val mealsLine: String,
    val diaryLine: String,
    val goals: GoalRows
) {
    companion object {
        fun build(
            now: LocalDateTime,
            displayName: String,
            mealsDay: MealsDay,
            mealSettings: MealSettings,
            plan: PlanSnapshot?,
            sessions: List<StrengthSession>,
            diaryEntries: List<DiaryEntry>,
            goals: List<GoalToday>,
            is24Hour: Boolean = true,
            units: Units = Units()
        ): DashboardUi {
            val today = now.toLocalDate()
            val weekStart = plan?.days?.firstOrNull()?.date ?: today
            val weekEnd = weekStart.plusDays(6)
            return DashboardUi(
                greeting = DashboardText.greeting(now.toLocalTime(), displayName),
                dateLine = DashboardText.dateLine(today, plan?.plannedToday == true),
                today = today(mealsDay, mealSettings, units.energy),
                upNext = upNext(plan, sessions, today, is24Hour),
                week = week(plan, sessions, diaryEntries, today, weekStart, weekEnd, units.weight),
                mealsLine = DashboardText.mealsLine(mealsDay.slots),
                diaryLine = DashboardText.diaryLine(diaryEntries, today),
                goals = DashboardText.goalRows(goals)
            )
        }

        private fun today(day: MealsDay, settings: MealSettings, energy: EnergyUnit): TodayUi {
            val target = day.targets
            val eaten = day.eaten

            fun macro(label: String, value: Int, goal: Int) = MacroUi(
                label = label,
                value = "$value / $goal g",
                progress = if (goal <= 0) 0f else (value.toFloat() / goal).coerceIn(0f, 1f)
            )
            return TodayUi(
                ring = DashboardText.ring(eaten.kcal, target.kcal),
                eatenLine = DashboardText.eatenLine(eaten.kcal, target.kcal, energy),
                note = DashboardText.trainingNote(
                    day.isTrainingDay,
                    settings.trainingTargets.kcal,
                    settings.restTargets.kcal,
                    energy
                ),
                macros = listOf(
                    macro("Protein", eaten.proteinG, target.proteinG),
                    macro("Carbs", eaten.carbsG, target.carbsG),
                    macro("Fat", eaten.fatG, target.fatG)
                ),
                water = day.waterGlasses,
                waterGoal = day.waterTargetGlasses,
                waterLine = DashboardText.waterLine(day.waterGlasses, day.waterTargetGlasses)
            )
        }

        private fun upNext(plan: PlanSnapshot?, sessions: List<StrengthSession>, today: LocalDate, is24Hour: Boolean): UpNextUi? {
            val next = plan?.next ?: return null
            plan.nextActivity?.let { activity ->
                return UpNextUi(
                    label = DashboardText.upNextLabel(next, today, is24Hour),
                    name = activity.label,
                    detail = "Cardio",
                    startTemplateId = next.templateId.takeIf { next.date == today }
                )
            }
            val template = plan.nextTemplate ?: return null
            return UpNextUi(
                label = DashboardText.upNextLabel(next, today, is24Hour),
                name = template.name,
                detail = DashboardText.upNextDetail(template.exercises.size, lastDurationMinutes(sessions, template.name)),
                startTemplateId = template.id.takeIf { next.date == today }
            )
        }

        private fun week(
            plan: PlanSnapshot?,
            sessions: List<StrengthSession>,
            entries: List<DiaryEntry>,
            today: LocalDate,
            from: LocalDate,
            to: LocalDate,
            weightUnit: WeightUnit
        ): WeekUi {
            val prs = weekPrs(sessions, from, to)
            return WeekUi(
                range = DashboardText.weekRange(from),
                cells = DashboardText.weekCells(plan?.days.orEmpty(), today),
                workouts = DashboardText.workoutsStat(plan?.week ?: TrainingWeek()),
                prs = prs.count.toString(),
                sleep = DashboardText.avgSleep(entries, from, to),
                newBest = prs.latest?.let { DashboardText.newBest(it, weightUnit) }
            )
        }
    }
}
