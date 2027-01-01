package app.theone.android.frontend.meals.search

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.meals.dao.BundledRecipeContent
import app.theone.android.backend.database.meals.dao.BundledRecipeRepository
import app.theone.android.backend.meals.search.RecipeSearchViewModel

/** Search Recipe's [RecipeSearchViewModel], over TheMealDB and the app's own recipes (#178). */
@Composable
fun recipeSearchViewModel(): RecipeSearchViewModel = viewModel(
    factory = viewModelFactory {
        initializer {
            val app = checkNotNull(this[APPLICATION_KEY])
            RecipeSearchViewModel(BundledRecipeRepository(content = { BundledRecipeContent.load(app) }))
        }
    }
)
