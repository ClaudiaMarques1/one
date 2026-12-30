package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.SavedFood
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeFoodsRepository(vararg foods: SavedFood) : FoodsRepository {
    val stored = MutableStateFlow(foods.associateBy { it.id })

    override fun observeFoods(): Flow<List<SavedFood>> = stored.map { all -> all.values.sortedBy { it.name } }

    override suspend fun saveFood(food: SavedFood) {
        stored.value += food.id to food
    }

    override suspend fun deleteFood(id: String) {
        stored.value -= id
    }
}

class FakeFoodLookupRepository(private val products: List<FoodDraft> = emptyList()) : FoodLookupRepository {
    var failNext = false
    val calls = mutableListOf<String>()

    override suspend fun search(query: String): List<FoodDraft> {
        answer(query)
        return products.filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun findByBarcode(barcode: String): FoodDraft? {
        answer(barcode)
        return products.firstOrNull { it.barcode == barcode }
    }

    private fun answer(call: String) {
        calls += call
        if (failNext) {
            failNext = false
            error("503")
        }
    }
}
