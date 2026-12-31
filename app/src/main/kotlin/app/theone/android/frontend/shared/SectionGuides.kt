package app.theone.android.frontend.shared

import androidx.annotation.StringRes
import app.theone.android.R

// Section guides (#102, design_handoff_section_guides): one list, so the ⓘ sheets and Support always show
// the same text. The copy lives in strings.xml.

// One guide per tab: Workout has three (Strength / Cardio / Mobility), Meals two (Food Diary / Recipes), like Diary / Goals.
enum class GuideSection { CALENDAR, STRENGTH, CARDIO, MOBILITY, FOOD_DIARY, RECIPES, DIARY, GOALS }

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

/** Support's order follows the bottom bar: Calendar, Strength, Cardio, Mobility, Food Diary, Recipes, Diary, Goals. */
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
        GuideSection.STRENGTH,
        R.string.guide_strength_title,
        R.string.guide_strength_short,
        R.string.guide_strength_intro,
        listOf(
            R.string.guide_strength_step_1,
            R.string.guide_strength_step_2,
            R.string.guide_strength_step_3,
            R.string.guide_strength_step_4
        )
    ),
    SectionGuide(
        GuideSection.CARDIO,
        R.string.guide_cardio_title,
        R.string.guide_cardio_short,
        R.string.guide_cardio_intro,
        listOf(
            R.string.guide_cardio_step_1,
            R.string.guide_cardio_step_2,
            R.string.guide_cardio_step_3,
            R.string.guide_cardio_step_4,
            R.string.guide_cardio_step_5
        )
    ),
    SectionGuide(
        GuideSection.MOBILITY,
        R.string.guide_mobility_title,
        R.string.guide_mobility_short,
        R.string.guide_mobility_intro,
        listOf(
            R.string.guide_mobility_step_1,
            R.string.guide_mobility_step_2,
            R.string.guide_mobility_step_3
        )
    ),
    SectionGuide(
        GuideSection.FOOD_DIARY,
        R.string.guide_food_title,
        R.string.guide_food_short,
        R.string.guide_food_intro,
        listOf(
            R.string.guide_food_step_1,
            R.string.guide_food_step_2,
            R.string.guide_food_step_3,
            R.string.guide_food_step_4
        )
    ),
    SectionGuide(
        GuideSection.RECIPES,
        R.string.guide_recipes_title,
        R.string.guide_recipes_short,
        R.string.guide_recipes_intro,
        listOf(
            R.string.guide_recipes_step_1,
            R.string.guide_recipes_step_2,
            R.string.guide_recipes_step_3,
            R.string.guide_recipes_step_4,
            R.string.guide_recipes_step_5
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
