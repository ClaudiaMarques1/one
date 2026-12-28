package app.theone.android.meals.foods.frontend

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import app.theone.android.meals.foods.backend.DEFAULT_FOOD_AMOUNT
import app.theone.android.meals.foods.backend.FoodsViewModel
import app.theone.android.meals.foods.backend.SavedFood
import app.theone.android.meals.foods.backend.formatAmount
import app.theone.android.meals.foods.backend.matching
import app.theone.android.meals.foods.backend.parsePortion
import app.theone.android.meals.foods.backend.sameBarcode
import app.theone.android.meals.frontend.EditorField
import app.theone.android.meals.frontend.MealsSearchField
import app.theone.android.meals.frontend.PickToggle
import app.theone.android.ui.LocalUnits
import app.theone.android.ui.theme.MealsColors
import app.theone.android.ui.theme.WarmButtonOutline
import app.theone.android.ui.theme.WarmDivider
import app.theone.android.ui.theme.WarmMutedIcon
import app.theone.android.ui.theme.WarmOnSurface
import app.theone.android.ui.theme.WarmSecondaryText

/**
 * The user's foods (#89), with Scan barcode, Add by hand and a word search on Open Food Facts. In the Add sheet a food is
 * picked with an amount: [amounts] holds the typed text by food id. With null (Meals -> Recipes -> Foods) a tap opens the food.
 */
@Composable
internal fun FoodsPane(
    viewModel: FoodsViewModel,
    modifier: Modifier = Modifier,
    amounts: Map<String, String>? = null,
    onAmountsChange: (Map<String, String>) -> Unit = {}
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
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PaneButton(Icons.Filled.QrCodeScanner, "Scan barcode", Modifier.weight(1f)) {
                scanBarcode(context, viewModel::onBarcode, viewModel::onScannerFailed)
            }
            PaneButton(Icons.Filled.Add, "Add by hand", Modifier.weight(1f), viewModel::addByHand)
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 8.dp)) {
            items(shown, key = { it.id }) { food ->
                if (amounts == null) {
                    FoodRow(food.name, foodLine(food, energy)) { viewModel.edit(food) }
                } else {
                    PickableFood(
                        food = food,
                        amount = amounts[food.id],
                        onAmount = { text -> onAmountsChange(if (text == null) amounts - food.id else amounts + (food.id to text)) },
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
                    PaneNote("No foods yet. Scan a barcode, search for a product, or add one from its label.")
                }
            }
            if (query.isNotEmpty() && query == state.searchedFor && !state.loading && error == null) {
                item { PaneNote(if (state.results.isEmpty()) "Open Food Facts has nothing for \"$query\"." else "From Open Food Facts") }
                itemsIndexed(results) { index, result ->
                    if (index > 0) HorizontalDivider(color = WarmDivider)
                    FoodRow(result.name, resultLine(result, energy)) { viewModel.openResult(result) }
                }
            }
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
            onDismiss = viewModel::closeForm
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
private fun FoodRow(name: String, line: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Open food", onClick = onClick)
            .padding(start = 24.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodText(name, line, Modifier.weight(1f))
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

/** A food to pick; once picked it asks how much, and shows what that comes to. */
@Composable
private fun PickableFood(food: SavedFood, amount: String?, onAmount: (String?) -> Unit, onEdit: () -> Unit) {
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FoodText(food.name, foodLine(food, energy), Modifier.weight(1f))
        PickToggle(picked)
    }
    if (amount != null) {
        val portion = parsePortion(amount)
        Column(modifier = Modifier.padding(start = 24.dp, end = 16.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditorField(
                    "Amount",
                    amount,
                    { onAmount(it) },
                    Modifier.width(128.dp),
                    decimal = true,
                    suffix = food.unit,
                    invalid = portion == null
                )
                if (food.packSize > 0) {
                    LinkButton("Whole pack", { onAmount(formatAmount(food.packSize)) }, Modifier.padding(start = 12.dp))
                }
                Box(modifier = Modifier.weight(1f))
                LinkButton("Edit", onEdit)
            }
            Text(
                portion?.let { foodValuesLine(food, it, energy) } ?: "Type how much, in ${food.unit}",
                fontSize = 13.sp,
                color = WarmOnSurface,
                modifier = Modifier.padding(top = 6.dp)
            )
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
