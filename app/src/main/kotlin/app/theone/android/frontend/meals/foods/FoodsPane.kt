package app.theone.android.frontend.meals.foods

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.theone.android.backend.database.meals.dto.DEFAULT_FOOD_AMOUNT
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.database.meals.dto.formatAmount
import app.theone.android.backend.database.meals.dto.matching
import app.theone.android.backend.database.meals.dto.parsePortion
import app.theone.android.backend.database.meals.dto.sameBarcode
import app.theone.android.backend.meals.foods.FoodBasis
import app.theone.android.backend.meals.foods.FoodsViewModel
import app.theone.android.backend.meals.foods.basisOf
import app.theone.android.frontend.meals.DropdownChoice
import app.theone.android.frontend.meals.EditorField
import app.theone.android.frontend.meals.MealsDropdown
import app.theone.android.frontend.meals.MealsSearchField
import app.theone.android.frontend.meals.NewMeal
import app.theone.android.frontend.meals.PickToggle
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmMutedIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.utils.LocalUnits

/**
 * The user's foods (#89), with a word search on Open Food Facts, Scan barcode, and Add as new when neither finds it. In the
 * Add sheet a food is picked with an amount: [amounts] holds the typed text by food id, and Add as new also takes a whole meal
 * ([onAddMeal]). With null (Meals -> Recipes -> Foods) a tap opens the food.
 */
@Composable
internal fun FoodsPane(
    viewModel: FoodsViewModel,
    modifier: Modifier = Modifier,
    amounts: Map<String, String>? = null,
    onAmountsChange: (Map<String, String>) -> Unit = {},
    addMealLabel: String = "",
    onAddMeal: ((NewMeal) -> Unit)? = null
) {
    val foods by viewModel.foods.collectAsState()
    val state by viewModel.state.collectAsState()
    val error by viewModel.lookupError.collectAsState()
    val energy = LocalUnits.current.energy
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val query = state.query.trim()
    // One of the user's own is listed above already.
    val results = state.results.filter { result -> foods.none { sameBarcode(it.barcode, result.barcode) } }
    val shown = foods.matching(query).let { matches -> matches + foods.filter { it.id in amounts.orEmpty() && it !in matches } }

    fun search() {
        focusManager.clearFocus()
        viewModel.search()
    }

    // A food just saved is picked; so is one of the user's own that was scanned (without picking, it opens).
    LaunchedEffect(state.arrived) {
        val food = state.arrived ?: return@LaunchedEffect
        if (amounts != null) {
            if (food.id !in amounts) onAmountsChange(amounts + (food.id to formatAmount(DEFAULT_FOOD_AMOUNT)))
        } else if (state.arrivedByScan) {
            viewModel.edit(food)
        }
        viewModel.arrivalHandled()
    }

    Column(modifier = modifier) {
        MealsSearchField(
            query = state.query,
            onQueryChange = viewModel::setQuery,
            placeholder = "Search foods, e.g. rice",
            onSearch = ::search
        )
        PaneButton(Icons.Filled.QrCodeScanner, "Scan barcode", Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp)) {
            scanBarcode(context, viewModel::onBarcode, viewModel::onScannerFailed)
        }
        LazyColumn(modifier = Modifier.weight(1f, fill = false), contentPadding = PaddingValues(vertical = 4.dp)) {
            items(shown, key = { it.id }) { food ->
                if (amounts == null) {
                    FoodRow(food.name, foodLine(food, energy), { FavouriteButton(food, viewModel::setFavourite) }) { viewModel.edit(food) }
                } else {
                    PickableFood(
                        food = food,
                        amount = amounts[food.id],
                        onAmount = { text -> onAmountsChange(if (text == null) amounts - food.id else amounts + (food.id to text)) },
                        onUnit = { viewModel.setUnit(food, it) },
                        onFavourite = viewModel::setFavourite,
                        onEdit = { viewModel.edit(food) }
                    )
                }
            }
            when {
                state.loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MealsColors.Accent)
                    }
                }
                error != null -> item {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                        Text(error.orEmpty(), fontSize = 14.sp, color = WarmOnSurface)
                        LinkButton("Try again", viewModel::retryLookup)
                    }
                }
                query.isNotEmpty() && query != state.searchedFor -> item {
                    LinkButton("Search Open Food Facts for \"$query\"", ::search, Modifier.padding(horizontal = 24.dp))
                }
                query.isEmpty() && foods.isEmpty() -> item {
                    PaneNote("No foods yet. Scan a barcode, search for a product, or add it as new.")
                }
            }
            if (query.isNotEmpty() && query == state.searchedFor && !state.loading && error == null) {
                item { PaneNote(if (state.results.isEmpty()) "Open Food Facts has nothing for \"$query\"." else "From Open Food Facts") }
                itemsIndexed(results) { index, result ->
                    if (index > 0) HorizontalDivider(color = WarmDivider)
                    FoodRow(result.name, resultLine(result, energy), {}) { viewModel.openResult(result) }
                }
            }
        }
        Row(modifier = Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Can't find it?", fontSize = 14.sp, color = WarmSecondaryText)
            LinkButton("Add as new", viewModel::addByHand, Modifier.padding(start = 8.dp))
        }
    }

    state.form?.let { form ->
        FoodFormDialog(
            form = form,
            onSave = viewModel::save,
            onDelete = { id ->
                amounts?.let { onAmountsChange(it - id) }
                viewModel.delete(id)
            },
            onDismiss = viewModel::closeForm,
            addMealLabel = addMealLabel,
            onAddMeal = onAddMeal?.let { add ->
                { meal ->
                    viewModel.closeForm()
                    add(meal)
                }
            }
        )
    }
}

@Composable
private fun PaneButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(shape)
            .border(1.dp, WarmButtonOutline, shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MealsColors.Accent, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = WarmOnSurface)
    }
}

@Composable
private fun FoodRow(name: String, line: String, action: @Composable () -> Unit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Open food", onClick = onClick)
            .padding(start = 24.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodText(name, line, Modifier.weight(1f))
        action()
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = WarmMutedIcon)
    }
}

@Composable
private fun FoodText(name: String, line: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(name, fontSize = 15.sp, color = WarmOnSurface)
        Text(line, fontSize = 12.sp, color = WarmSecondaryText)
    }
}

@Composable
private fun FavouriteButton(food: SavedFood, onFavourite: (SavedFood, Boolean) -> Unit) {
    IconButton(onClick = { onFavourite(food, !food.favourite) }) {
        Icon(
            if (food.favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = if (food.favourite) "Remove ${food.name} from favourites" else "Add ${food.name} to favourites",
            tint = if (food.favourite) MealsColors.Accent else WarmMutedIcon,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * A food to pick; once picked it asks how much, and shows what that comes to. [onUnit] changes the saved food. Without [onEdit]
 * (the Favourites tab) there is no Edit.
 */
@Composable
internal fun PickableFood(
    food: SavedFood,
    amount: String?,
    onAmount: (String?) -> Unit,
    onUnit: (String) -> Unit,
    onFavourite: (SavedFood, Boolean) -> Unit,
    onEdit: (() -> Unit)? = null
) {
    val energy = LocalUnits.current.energy
    val picked = amount != null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = picked,
                role = Role.Checkbox,
                onValueChange = { onAmount(if (picked) null else formatAmount(DEFAULT_FOOD_AMOUNT)) }
            )
            .padding(start = 24.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodText(food.name, foodLine(food, energy), Modifier.weight(1f))
        FavouriteButton(food, onFavourite)
        PickToggle(picked)
    }
    if (amount != null) {
        val portion = parsePortion(amount)
        Column(modifier = Modifier.padding(start = 24.dp, end = 16.dp, bottom = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                EditorField("Amount", amount, { onAmount(it) }, Modifier.width(96.dp), decimal = true, invalid = portion == null)
                val sizes = listOf(FoodBasis.ONE, FoodBasis.HUNDRED, FoodBasis.PACK).filter { it.amount(food.packSize) != null }
                MealsDropdown(
                    text = basisOf(portion, food.packSize)?.label(food.unit) ?: "Other",
                    choices = sizes.map { DropdownChoice(it.label(food.unit)) },
                    onSelect = { index -> sizes[index].amount(food.packSize)?.let { onAmount(formatAmount(it)) } },
                    onClickLabel = "Choose an amount",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(food.unit, onUnit, Modifier.width(80.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                Text(
                    portion?.let { foodValuesLine(food, it, energy) } ?: "Type how much, in ${food.unit}",
                    fontSize = 13.sp,
                    color = WarmOnSurface,
                    modifier = Modifier.weight(1f)
                )
                onEdit?.let { LinkButton("Edit", it) }
            }
        }
    }
}

@Composable
private fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp), modifier = modifier) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
    }
}

@Composable
private fun PaneNote(text: String) {
    Text(text, fontSize = 13.sp, color = WarmSecondaryText, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
}
