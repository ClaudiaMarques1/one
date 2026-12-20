package app.theone.android.ui

import androidx.annotation.StringRes
import app.theone.android.R

// Section guides (#102, design_handoff_section_guides): one list, so the ⓘ sheets and Support always show
// the same text. The copy lives in strings.xml.

enum class GuideSection { CALENDAR, WORKOUT, MEALS, DIARY, GOALS }

data class SectionGuide(
    val section: GuideSection,
    @StringRes val title: Int,
    /** The Support row's one-liner. */
    @StringRes val short: Int,
    @StringRes val intro: Int,
    val steps: List<Int>,
    /** Added last, only while cycle tracking is on (Calendar). */
    @StringRes val cycleStep: Int? = null
) {
    fun visibleSteps(cycleTrackingOn: Boolean): List<Int> =
        if (cycleTrackingOn && cycleStep != null) steps + cycleStep else steps
}

/** Support's order: Calendar, Workout, Meals, Diary, Goals. */
val sectionGuides: List<SectionGuide> = listOf(
    SectionGuide(
        GuideSection.CALENDAR,
        R.string.guide_calendar_title,
        R.string.guide_calendar_short,
        R.string.guide_calendar_intro,
        listOf(
            R.string.guide_calendar_step_1,
            R.string.guide_calendar_step_2,
            R.string.guide_calendar_step_3,
            R.string.guide_calendar_step_4
        ),
        cycleStep = R.string.guide_calendar_step_cycle
    ),
    SectionGuide(
        GuideSection.WORKOUT,
        R.string.guide_workout_title,
        R.string.guide_workout_short,
        R.string.guide_workout_intro,
        listOf(
            R.string.guide_workout_step_1,
            R.string.guide_workout_step_2,
            R.string.guide_workout_step_3,
            R.string.guide_workout_step_4
        )
    ),
    SectionGuide(
        GuideSection.MEALS,
        R.string.guide_meals_title,
        R.string.guide_meals_short,
        R.string.guide_meals_intro,
        listOf(
            R.string.guide_meals_step_1,
            R.string.guide_meals_step_2,
            R.string.guide_meals_step_3,
            R.string.guide_meals_step_4
        )
    ),
    SectionGuide(
        GuideSection.DIARY,
        R.string.guide_diary_title,
        R.string.guide_diary_short,
        R.string.guide_diary_intro,
        listOf(
            R.string.guide_diary_step_1,
            R.string.guide_diary_step_2,
            R.string.guide_diary_step_3,
            R.string.guide_diary_step_4,
            R.string.guide_diary_step_5
        )
    ),
    SectionGuide(
        GuideSection.GOALS,
        R.string.guide_goals_title,
        R.string.guide_goals_short,
        R.string.guide_goals_intro,
        listOf(
            R.string.guide_goals_step_1,
            R.string.guide_goals_step_2,
            R.string.guide_goals_step_3,
            R.string.guide_goals_step_4
        )
    )
)

fun sectionGuide(section: GuideSection): SectionGuide = sectionGuides.first { it.section == section }
