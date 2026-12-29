package app.theone.android.frontend.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.meals.dto.FavouriteMeal
import app.theone.android.backend.database.meals.dto.FoodPortion
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.database.meals.dto.matching
import app.theone.android.backend.database.meals.dto.parsePortion
import app.theone.android.backend.meals.DEFAULT_SERVINGS
import app.theone.android.backend.meals.MAX_SERVINGS
import app.theone.android.backend.meals.MIN_SERVINGS
import app.theone.android.backend.meals.formatServings
import app.theone.android.backend.meals.nextServings
import app.theone.android.backend.meals.previousServings
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmDisabledFill
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmField
import app.theone.android.frontend.shared.theme.WarmHandle
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.LocalUnits

// 1c in the meals handoff: Favourites, Recipes (your owned recipes, #60) and Foods, which took over the New tab in #89.

private enum class AddTab(val label: String) { FAVOURITES("Favourites"), RECIPES("Recipes"), FOODS("Foods") }

/** A whole meal typed in Add as new: a meal to add, and whether to save it as a favourite too. */
data class NewMeal(
    val name: String,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val saveToFavourites: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMealSheet(
    slot: MealSlot,
    favourites: List<FavouriteMeal>,
    recipes: List<Recipe>,
    foods: List<SavedFood>,
    // A favourite food to pick, with its amount.
    foodRow: @Composable (food: SavedFood, amount: String?, onAmount: (String?) -> Unit) -> Unit,
    foodsContent: @Composable (amounts: Map<String, String>, onAmountsChange: (Map<String, String>) -> Unit) -> Unit,
    // Picked favourites, picked recipes with each one's servings (#88; missing = 1), and foods with their amount (#89).
    onAddPicks: (List<FavouriteMeal>, List<Recipe>, Map<String, Double>, List<FoodPortion>) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(AddTab.FAVOURITES) }
    // Picks survive tab switches (handoff 1c); ids, so they're saveable.
    var picks by rememberSaveable { mutableStateOf(listOf<String>()) }
    var recipePicks by rememberSaveable { mutableStateOf(listOf<String>()) }
    var recipeServings by rememberSaveable { mutableStateOf(mapOf<String, Double>()) }
    var foodAmounts by rememberSaveable { mutableStateOf(mapOf<String, String>()) }
    var query by rememberSaveable { mutableStateOf("") }
    var recipeQuery by rememberSaveable { mutableStateOf("") }

    val pickedFoods = foods.filter { it.id in foodAmounts }
    val portions = pickedFoods.mapNotNull { food -> parsePortion(foodAmounts[food.id].orEmpty())?.let { FoodPortion(food, it) } }
    val pickCount = picks.size + recipePicks.size + pickedFoods.size
    // A picked food without a readable amount has to be fixed first, not dropped.
    val enabled = pickCount > 0 && portions.size == pickedFoods.size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A long list makes the sheet full height: keep its title below the status bar.
        modifier = Modifier.statusBarsPadding(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = WarmSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(32.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(WarmHandle))
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            Text(
                "Add to ${slot.label}",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmOnSurface,
                modifier = Modifier.padding(start = 24.dp, top = 8.dp, end = 24.dp, bottom = 12.dp)
            )
            TabControl(selected = tab, onSelect = { tab = it })
            Box(modifier = Modifier.weight(1f, fill = false).heightIn(min = 320.dp)) {
                when (tab) {
                    AddTab.FAVOURITES -> FavouritesTab(
                        favourites = favourites,
                        query = query,
                        onQueryChange = { query = it },
                        picks = picks,
                        onTogglePick = { id -> picks = if (id in picks) picks - id else picks + id },
                        foods = foods.filter { it.favourite },
                        foodRow = { food ->
                            foodRow(food, foodAmounts[food.id]) { text ->
                                foodAmounts = if (text == null) foodAmounts - food.id else foodAmounts + (food.id to text)
                            }
                        }
                    )
                    AddTab.RECIPES -> RecipesTab(
                        recipes = recipes,
                        query = recipeQuery,
                        onQueryChange = { recipeQuery = it },
                        picks = recipePicks,
                        onTogglePick = { id ->
                            recipePicks = if (id in recipePicks) recipePicks - id else recipePicks + id
                            recipeServings = recipeServings - id
                        },
                        servings = recipeServings,
                        onServingsChange = { id, value -> recipeServings = recipeServings + (id to value) }
                    )
                    AddTab.FOODS -> foodsContent(foodAmounts) { foodAmounts = it }
                }
            }
            HorizontalDivider(color = WarmDivider)
            Button(
                onClick = {
                    onAddPicks(favourites.filter { it.id in picks }, recipes.filter { it.id in recipePicks }, recipeServings, portions)
                },
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp)
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = WarmDisabledFill,
                    disabledContentColor = WarmMutedIcon
                )
            ) {
                Text(addButtonLabel(slot.label, pickCount), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TabControl(selected: AddTab, onSelect: (AddTab) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .border(1.dp, WarmButtonOutline, shape)
            .selectableGroup()
    ) {
        AddTab.entries.forEachIndexed { index, tab ->
            if (index > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(WarmButtonOutline))
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isSelected) MealsColors.Container else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    tab.label,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) MealsColors.Deep else WarmOnSurface
                )
            }
        }
    }
}

@Composable
private fun FavouritesTab(
    favourites: List<FavouriteMeal>,
    query: String,
    onQueryChange: (String) -> Unit,
    picks: List<String>,
    onTogglePick: (String) -> Unit,
    foods: List<SavedFood>,
    foodRow: @Composable (SavedFood) -> Unit
) {
    val energy = LocalUnits.current.energy
    PickList(
        rows = favourites.map { PickRow(it.id, it.name, macroLine(it.kcal, it.proteinG, it.carbsG, it.fatG, energy)) },
        query = query,
        onQueryChange = onQueryChange,
        placeholder = "Search favourites",
        emptyNote = "No favourites yet. On the Foods tab, tap a food's heart, or add a meal as new with \"Save to favourites\" on.",
        picks = picks,
        onTogglePick = onTogglePick,
        foods = foods,
        foodRow = foodRow
    )
}

/**
 * Recipes tab (1c): the owned recipes, macros per portion plus cook time. A picked recipe shows a Servings
 * stepper (#88: 0.5 steps, default 1).
 */
@Composable
private fun RecipesTab(
    recipes: List<Recipe>,
    query: String,
    onQueryChange: (String) -> Unit,
    picks: List<String>,
    onTogglePick: (String) -> Unit,
    servings: Map<String, Double> = emptyMap(),
    onServingsChange: (String, Double) -> Unit = { _, _ -> }
) {
    val energy = LocalUnits.current.energy
    PickList(
        rows = recipes.map { PickRow(it.id, it.name, recipeLine(it.kcal, it.proteinG, it.carbsG, it.fatG, it.cookMinutes, energy)) },
        query = query,
        onQueryChange = onQueryChange,
        placeholder = "Search recipes",
        emptyNote = "No recipes yet. Write one in Meals -> Recipes -> Owned.",
        picks = picks,
        onTogglePick = onTogglePick,
        pickedExtra = { id ->
            val value = servings[id] ?: DEFAULT_SERVINGS
            ServingsStepper(value, onChange = { onServingsChange(id, it) })
        }
    )
}

private data class PickRow(val id: String, val name: String, val line: String)

/** Search + a multi-pick list, shared by the Favourites and Recipes tabs. */
@Composable
private fun PickList(
    rows: List<PickRow>,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    emptyNote: String,
    picks: List<String>,
    onTogglePick: (String) -> Unit,
    // Shown under a picked row (the Recipes tab's Servings stepper).
    pickedExtra: @Composable (id: String) -> Unit = {},
    // Favourite foods, listed after the rows (#89).
    foods: List<SavedFood> = emptyList(),
    foodRow: @Composable (SavedFood) -> Unit = {}
) {
    val shown = rows.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
    val shownFoods = foods.matching(query)
    Column {
        MealsSearchField(query = query, onQueryChange = onQueryChange, placeholder = placeholder)
        when {
            rows.isEmpty() && foods.isEmpty() -> EmptyNote(emptyNote)
            shown.isEmpty() && shownFoods.isEmpty() -> EmptyNote("Nothing matches \"${query.trim()}\".")
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 8.dp)) {
                items(shown, key = { it.id }) { row ->
                    val picked = row.id in picks
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(value = picked, role = Role.Checkbox, onValueChange = { onTogglePick(row.id) })
                            .padding(start = 24.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(row.name, fontSize = 15.sp, color = WarmOnSurface)
                            Text(row.line, fontSize = 12.sp, color = WarmSecondaryText)
                        }
                        PickToggle(picked)
                    }
                    if (picked) pickedExtra(row.id)
                }
                items(shownFoods, key = { "food-${it.id}" }) { foodRow(it) }
            }
        }
    }
}

@Composable
internal fun PickToggle(picked: Boolean) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (picked) MealsColors.Accent else CardSurface)
            .border(1.dp, if (picked) MealsColors.Accent else WarmButtonOutline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (picked) Icons.Filled.Check else Icons.Filled.Add,
            contentDescription = null,
            tint = if (picked) MaterialTheme.colorScheme.onPrimary else MealsColors.Accent,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** The Meals search pill; with [onSearch] the keyboard shows a Search key that runs it (#87). */
@Composable
internal fun MealsSearchField(query: String, onQueryChange: (String) -> Unit, placeholder: String, onSearch: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp)
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(WarmField)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = WarmIcon, modifier = Modifier.size(22.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) Text(placeholder, fontSize = 15.sp, color = WarmSecondaryText)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 15.sp, color = WarmOnSurface),
                cursorBrush = SolidColor(MealsColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = if (onSearch != null) ImeAction.Search else ImeAction.Default),
                keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(
        text,
        fontSize = 14.sp,
        color = WarmSecondaryText,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp)
    )
}

/** Under a picked recipe (#88): `Servings  − 1.5 +`, 0.5 - 20 in steps of 0.5. */
@Composable
private fun ServingsStepper(servings: Double, onChange: (Double) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Servings", fontSize = 14.sp, color = WarmSecondaryText, modifier = Modifier.weight(1f))
        ServingsButton(Icons.Filled.Remove, "Fewer servings", enabled = servings > MIN_SERVINGS) { onChange(previousServings(servings)) }
        Text(
            formatServings(servings),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = WarmOnSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 48.dp)
        )
        ServingsButton(Icons.Filled.Add, "More servings", enabled = servings < MAX_SERVINGS) { onChange(nextServings(servings)) }
    }
}

@Composable
private fun ServingsButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(40.dp).border(1.dp, WarmButtonOutline, CircleShape)
    ) {
        Icon(icon, contentDescription = description, tint = if (enabled) MealsColors.Accent else WarmButtonOutline)
    }
}
