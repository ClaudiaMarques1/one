package app.theone.android.frontend.shared

import app.theone.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionGuidesTest {
    @Test
    fun `support lists one guide per tab, in bottom-bar order`() {
        assertEquals(
            listOf(
                GuideSection.CALENDAR,
                GuideSection.STRENGTH,
                GuideSection.CARDIO,
                GuideSection.MOBILITY,
                GuideSection.FOOD_DIARY,
                GuideSection.RECIPES,
                GuideSection.DIARY,
                GuideSection.GOALS
            ),
            sectionGuides.map { it.section }
        )
    }

    @Test
    fun `every guide has 3 to 5 steps`() {
        sectionGuides.forEach { guide ->
            assertTrue("${guide.section}", guide.visibleSteps(cycleTrackingOn = true).size in 3..5)
        }
    }

    @Test
    fun `calendar adds the period step only with cycle tracking on`() {
        val calendar = sectionGuide(GuideSection.CALENDAR)
        assertEquals(4, calendar.visibleSteps(cycleTrackingOn = false).size)
        assertEquals(R.string.guide_calendar_step_cycle, calendar.visibleSteps(cycleTrackingOn = true).last())
    }

    @Test
    fun `cycle tracking changes nothing for a guide without a cycle step`() {
        val strength = sectionGuide(GuideSection.STRENGTH)
        assertEquals(strength.visibleSteps(cycleTrackingOn = false), strength.visibleSteps(cycleTrackingOn = true))
    }

    @Test
    fun `the diary and goals guides are separate`() {
        assertEquals(R.string.guide_diary_title, sectionGuide(GuideSection.DIARY).title)
        assertEquals(R.string.guide_goals_title, sectionGuide(GuideSection.GOALS).title)
    }

    @Test
    fun `workout and meals have a guide for each tab`() {
        assertEquals(R.string.guide_strength_title, sectionGuide(GuideSection.STRENGTH).title)
        assertEquals(R.string.guide_cardio_title, sectionGuide(GuideSection.CARDIO).title)
        assertEquals(R.string.guide_food_title, sectionGuide(GuideSection.FOOD_DIARY).title)
        assertEquals(R.string.guide_recipes_title, sectionGuide(GuideSection.RECIPES).title)
    }
}
