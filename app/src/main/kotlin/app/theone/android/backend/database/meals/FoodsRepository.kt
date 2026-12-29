package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.SavedFood
import kotlinx.coroutines.flow.Flow

/** The user's saved foods (#89); tests use an in-memory fake. */
interface FoodsRepository {
    /** By name; empty when signed out. */
    fun observeFoods(): Flow<List<SavedFood>>

    /** Adds or replaces the food with this id. */
    suspend fun saveFood(food: SavedFood)

    suspend fun deleteFood(id: String)
}

/** Looks products up in a public database. Both throw when it can't be reached. */
interface FoodLookupRepository {
    suspend fun search(query: String): List<FoodDraft>

    /** The product with this barcode, or null when it isn't known. */
    suspend fun findByBarcode(barcode: String): FoodDraft?
}
