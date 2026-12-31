package app.theone.android.backend.workout.mobility

import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MobilityViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val routines = listOf(
        MobilityRoutine(id = "y", category = MobilityCategory.YOGA, name = "Morning flow"),
        MobilityRoutine(id = "p", category = MobilityCategory.PILATES, name = "Core basics")
    )

    private fun TestScope.watch(viewModel: MobilityViewModel) = viewModel.also {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { it.list.collect {} }
    }

    @Test
    fun `starts on yoga and picking a category ends a search`() = runTest {
        val viewModel = watch(MobilityViewModel(flowOf(routines)))
        assertEquals("YOGA · 1", viewModel.list.value.heading)

        viewModel.setQuery("core")
        assertEquals("1 RESULT", viewModel.list.value.heading)

        viewModel.selectCategory(MobilityCategory.PILATES)
        assertEquals("", viewModel.list.value.query)
        assertEquals("PILATES · 1", viewModel.list.value.heading)
    }

    @Test
    fun `routines that can't be read leave the list empty`() = runTest {
        val viewModel = watch(MobilityViewModel(flow { throw IllegalStateException("broken file") }))

        assertTrue(viewModel.list.value.groups.isEmpty())
    }
}
