package app.theone.android.backend.meals.foods

import app.theone.android.backend.database.meals.FakeFoodLookupRepository
import app.theone.android.backend.database.meals.FakeFoodsRepository
import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.MILLILITRES
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.database.meals.dto.toDraft
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FoodsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val rice = FoodDraft(name = "Basmati rice", barcode = "5000358218312", kcal = 350.0, proteinG = 8.9, carbsG = 75.0, fatG = 1.1)
    private val mine = SavedFood(id = "mine", name = "My rice", barcode = "0012345678905", kcal = 340.0)
    private val foods = FakeFoodsRepository(mine)
    private val lookup = FakeFoodLookupRepository(listOf(rice))

    private fun TestScope.viewModel() = FoodsViewModel(foods, lookup).also { vm ->
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { vm.foods.collect {} }
    }

    @Test
    fun `typing looks nothing up, submitting does`() = runTest {
        val vm = viewModel()
        vm.setQuery("rice")
        assertTrue(lookup.calls.isEmpty())
        vm.search()
        assertEquals(listOf("rice"), lookup.calls)
        assertEquals(listOf(rice), vm.state.value.results)
        assertEquals("rice", vm.state.value.searchedFor)
        vm.setQuery("  ")
        vm.search()
        assertEquals(1, lookup.calls.size)
    }

    @Test
    fun `a scanned product opens in the form, and nothing is saved until Save`() = runTest {
        val vm = viewModel()
        vm.onBarcode(rice.barcode)
        assertEquals(FoodForm(rice, FoodsViewModel.CHECK_LABEL), vm.state.value.form)
        assertEquals(1, foods.stored.value.size)

        vm.save(rice)
        val saved = foods.stored.value.values.single { it.name == "Basmati rice" }
        assertTrue(saved.id.isNotEmpty())
        assertEquals(saved, vm.state.value.arrived)
        assertNull(vm.state.value.form)
    }

    @Test
    fun `an unknown barcode opens the empty form with the code kept`() = runTest {
        val vm = viewModel()
        vm.onBarcode("999")
        assertEquals("999", vm.state.value.form?.draft?.barcode)
        assertEquals(FoodsViewModel.NOT_FOUND, vm.state.value.form?.note)
    }

    @Test
    fun `scanning one of my foods finds it without a lookup`() = runTest {
        val vm = viewModel()
        vm.onBarcode("12345678905")
        assertEquals(mine, vm.state.value.arrived)
        assertTrue(vm.state.value.arrivedByScan)
        assertTrue(lookup.calls.isEmpty())
    }

    @Test
    fun `a failed lookup can be tried again`() = runTest {
        val vm = viewModel()
        lookup.failNext = true
        vm.onBarcode(rice.barcode)
        assertEquals(FoodsViewModel.LOOKUP_FAILED, vm.lookupError.value)
        assertFalse(vm.state.value.loading)
        vm.retryLookup()
        assertNull(vm.lookupError.value)
        assertEquals(rice, vm.state.value.form?.draft)
    }

    @Test
    fun `a result saved earlier opens with my own values`() = runTest {
        val vm = viewModel()
        vm.openResult(rice.copy(barcode = mine.barcode))
        assertEquals(mine.toDraft(), vm.state.value.form?.draft)
    }

    @Test
    fun `a heart and a unit change are saved, nothing else`() = runTest {
        val vm = viewModel()
        vm.setFavourite(mine, true)
        assertEquals(mine.copy(favourite = true), foods.stored.value.getValue("mine"))
        vm.setUnit(mine, MILLILITRES)
        assertEquals(mine.copy(unit = MILLILITRES), foods.stored.value.getValue("mine"))
        assertNull(vm.state.value.arrived)
    }

    @Test
    fun `editing keeps the id, deleting removes it`() = runTest {
        val vm = viewModel()
        vm.save(mine.toDraft().copy(kcal = 360.0))
        assertEquals(360.0, foods.stored.value.getValue("mine").kcal, 0.0)
        vm.delete("mine")
        assertTrue(foods.stored.value.isEmpty())
    }
}
