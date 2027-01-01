package app.theone.android.frontend.meals

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.backend.meals.RecipesViewModel
import app.theone.android.backend.meals.foods.FoodsViewModel
import app.theone.android.backend.meals.search.IngredientNutrition
import app.theone.android.backend.meals.search.IngredientNutritionLoader
import app.theone.android.backend.meals.search.RecipeIdeaText
import app.theone.android.backend.meals.search.RecipeSearchViewModel
import app.theone.android.frontend.meals.foods.FoodsPane
import app.theone.android.frontend.meals.foods.PickableFood
import app.theone.android.frontend.meals.search.RecipeIdeaDialog
import app.theone.android.frontend.meals.search.RecipeSearchContent
import app.theone.android.frontend.meals.search.recipeSearchViewModel
import app.theone.android.frontend.shared.ErrorBanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A [MealsViewModel] reading meal settings from the device's DataStore. */
@Composable
fun mealsViewModel(): MealsViewModel = viewModel(
    factory = viewModelFactory {
        initializer { MealsViewModel(DataStoreSettingsRepository(checkNotNull(this[APPLICATION_KEY]))) }
    }
)

/** The recipe editor's target: a new recipe, or the id of the one being edited. */
private const val NEW_RECIPE = "new"

/**
 * Meals: tabs **Food Diary** (the weekly view, 1b) | **Recipes** (Owned / Search Recipe) - #60.
 * The 1a checklist (MealsTodayContent) is parked since #56.
 */
@Composable
fun MealsScreen(
    onOpenWeekPlan: () -> Unit = {},
    onOpenShoppingList: (dayInWeek: String) -> Unit = {},
    viewModel: MealsViewModel = mealsViewModel(),
    recipesViewModel: RecipesViewModel = viewModel(),
    searchViewModel: RecipeSearchViewModel = recipeSearchViewModel(),
    foodsViewModel: FoodsViewModel = viewModel(),
    // Opened from Calendar on a day (#69): show that date in the Food Diary once, then hand it back.
    openDate: String? = null,
    onOpenDateHandled: () -> Unit = {}
) {
    val day by viewModel.day.collectAsState()
    val favourites by viewModel.favourites.collectAsState()
    val mealsError by viewModel.mealsError.collectAsState()
    val settings by viewModel.mealSettings.collectAsState()
    val week by viewModel.week.collectAsState()
    val recipes by recipesViewModel.recipes.collectAsState()
    val recipesError by recipesViewModel.recipesError.collectAsState()
    val foods by foodsViewModel.foods.collectAsState()
    val foodsError by foodsViewModel.foodsError.collectAsState()
    val search by searchViewModel.state.collectAsState()
    val searchError by searchViewModel.searchError.collectAsState()
    val suggestions by searchViewModel.suggestions.collectAsState()
    val suggestionsError by searchViewModel.suggestionsError.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // The slot the Add sheet is open for, or null when closed.
    var addingTo by rememberSaveable { mutableStateOf<MealSlot?>(null) }
    // A recipe opens read-only first (its menu has Edit / Delete); the editor sits on top of it.
    var viewing by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    // Search Recipe (#87): the result open in its detail, and a result being saved (the editor opens prefilled).
    var viewingIdea by remember { mutableStateOf<RecipeIdea?>(null) }
    var savingIdea by remember { mutableStateOf<Recipe?>(null) }
    val context = LocalContext.current
    // The bundled nutrition table behind the editor's estimate, read off the main thread.
    val nutrition by produceState<IngredientNutrition?>(null) {
        value = withContext(Dispatchers.IO) { IngredientNutritionLoader.load(context) }
    }
    LaunchedEffect(openDate) {
        if (openDate != null) {
            viewModel.selectDate(openDate)
            tab = 0
            onOpenDateHandled()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            MealsTabRow(labels = listOf("Food Diary", "Recipes"), selected = tab, onSelect = { tab = it })
            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> MealsTimelineContent(
                        day = day,
                        week = week,
                        settings = settings,
                        onSelectDate = viewModel::selectDate,
                        onPreviousWeek = viewModel::showPreviousWeek,
                        onNextWeek = viewModel::showNextWeek,
                        onAddToSlot = { addingTo = it },
                        onToggleEaten = viewModel::setEaten,
                        onRemoveMeal = viewModel::removeMeal,
                        onTapGlass = viewModel::tapWaterGlass,
                        onRestDayChange = viewModel::setRestDay,
                        onOpenWeekPlan = onOpenWeekPlan,
                        onOpenShoppingList = { onOpenShoppingList(day.date) },
                        todayKey = viewModel.todayKey
                    )
                    else -> RecipesContent(
                        recipes = recipes,
                        onNewRecipe = { editing = NEW_RECIPE },
                        onOpenRecipe = { viewing = it.id },
                        searchContent = { modifier ->
                            RecipeSearchContent(
                                state = search,
                                error = searchError,
                                onQueryChange = searchViewModel::setQuery,
                                onSearch = searchViewModel::search,
                                onOpenIdea = { viewingIdea = it },
                                suggestions = suggestions,
                                suggestionsError = suggestionsError,
                                onShowSuggestions = searchViewModel::showSuggestions,
                                onSelectCuisine = searchViewModel::selectCuisine,
                                onOpenSuggestion = searchViewModel::openSuggestion,
                                modifier = modifier
                            )
                        },
                        foodsContent = { modifier -> FoodsPane(foodsViewModel, modifier) }
                    )
                }
            }
        }
        ErrorBanner(
            message = mealsError ?: recipesError ?: foodsError,
            onDismiss = {
                viewModel.clearMealsError()
                recipesViewModel.clearRecipesError()
                foodsViewModel.clearFoodsError()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    addingTo?.let { slot ->
        AddMealSheet(
            slot = slot,
            favourites = favourites,
            recipes = recipes,
            foods = foods,
            foodRow = { food, amount, onAmount ->
                PickableFood(
                    food = food,
                    amount = amount,
                    onAmount = onAmount,
                    onUnit = { foodsViewModel.setUnit(food, it) },
                    onFavourite = foodsViewModel::setFavourite
                )
            },
            foodsContent = { amounts, onAmountsChange ->
                FoodsPane(
                    foodsViewModel,
                    amounts = amounts,
                    onAmountsChange = onAmountsChange,
                    addMealLabel = "Add to ${slot.label}",
                    onAddMeal = { meal ->
                        viewModel.addNewMeal(slot, meal.name, meal.kcal, meal.proteinG, meal.carbsG, meal.fatG, meal.saveToFavourites)
                        addingTo = null
                    }
                )
            },
            onAddPicks = { pickedFavourites, pickedRecipes, servings, portions ->
                viewModel.addPicks(slot, pickedFavourites, pickedRecipes, servings, portions)
                addingTo = null
            },
            onDismiss = { addingTo = null }
        )
    }

    viewing?.let { id ->
        val recipe = recipes.firstOrNull { it.id == id }
        // An id that no longer exists (deleted elsewhere) just closes the view.
        if (recipe == null) {
            viewing = null
        } else {
            RecipeDetailDialog(
                recipe = recipe,
                onEdit = { editing = recipe.id },
                onDelete = {
                    recipesViewModel.deleteRecipe(recipe.id)
                    viewing = null
                },
                onDismiss = { viewing = null }
            )
        }
    }

    editing?.let { target ->
        val recipe = recipes.firstOrNull { it.id == target }
        if (target != NEW_RECIPE && recipe == null) {
            editing = null
        } else {
            RecipeEditorDialog(
                recipe = recipe,
                nutrition = nutrition,
                foods = foods,
                onSave = {
                    recipesViewModel.saveRecipe(it)
                    editing = null
                },
                onDismiss = { editing = null }
            )
        }
    }

    // A search result, or a suggestion once it is fetched (#126).
    (viewingIdea ?: suggestions.opened)?.let { idea ->
        val close = {
            viewingIdea = null
            searchViewModel.closeSuggestion()
        }
        RecipeIdeaDialog(
            idea = idea,
            onSave = {
                savingIdea = RecipeIdeaText.toRecipeDraft(idea)
                close()
            },
            onDismiss = close
        )
    }

    savingIdea?.let { draft ->
        RecipeEditorDialog(
            recipe = draft,
            nutrition = nutrition,
            foods = foods,
            onSave = {
                recipesViewModel.saveRecipe(it)
                savingIdea = null
            },
            onDismiss = { savingIdea = null }
        )
    }
}
