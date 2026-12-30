package app.theone.android.frontend.meals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.theone.android.backend.database.meals.dto.AISLES
import app.theone.android.backend.database.meals.dto.OTHER_AISLE
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.RecipeIngredient
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.meals.foods.suggestFoods
import app.theone.android.backend.meals.recipeFromDraft
import app.theone.android.backend.meals.search.IngredientNutrition
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmButtonOutline
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmIcon
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.LocalUnits
import java.math.BigDecimal

/** One editable ingredient row; quantity stays text until saving. */
private data class IngredientDraft(
    val name: String = "",
    val qty: String = "",
    val unit: String = "",
    val aisle: String = OTHER_AISLE,
    val foodId: String = ""
)

private fun RecipeIngredient.toDraft() = IngredientDraft(
    name = name,
    qty = if (qty == 0.0) "" else BigDecimal(qty).stripTrailingZeros().toPlainString(),
    unit = unit,
    aisle = aisle,
    foodId = foodId
)

/**
 * Meals -> Recipes -> Owned: create or edit a recipe (not in the handoff - #60; Delete is in the
 * read-only view's menu). Calories and macros
 * are per portion; ingredient quantities are for the whole recipe, and feed the shopping list.
 * With [nutrition] a new recipe's are estimated from the ingredients (#87) and follow the portions and quantities until
 * the user types one of them; a saved recipe keeps its own until the user asks for an estimate. An ingredient can be linked
 * to one of the user's [foods] (#89), whose values the estimate then uses.
 */
@Composable
fun RecipeEditorDialog(
    recipe: Recipe?,
    onSave: (Recipe) -> Unit,
    onDismiss: () -> Unit,
    nutrition: IngredientNutrition? = null,
    foods: List<SavedFood> = emptyList()
) {
    // A recipe with no id is a new one prefilled from Search Recipe (#87): its 0 calories / macros start blank.
    val isNew = recipe == null || recipe.id.isEmpty()

    fun numberText(value: Int?) = value?.takeUnless { isNew && it == 0 }?.toString().orEmpty()
    var name by rememberSaveable { mutableStateOf(recipe?.name.orEmpty()) }
    var portions by rememberSaveable { mutableStateOf(recipe?.portions?.toString() ?: "1") }
    var cookMinutes by rememberSaveable { mutableStateOf(recipe?.cookMinutes?.takeIf { it > 0 }?.toString().orEmpty()) }
    // Typed and shown in the chosen energy unit; saved in kcal.
    val energy = LocalUnits.current.energy
    var kcal by rememberSaveable { mutableStateOf(numberText(recipe?.kcal?.let(energy::fromKcal))) }
    var protein by rememberSaveable { mutableStateOf(numberText(recipe?.proteinG)) }
    var carbs by rememberSaveable { mutableStateOf(numberText(recipe?.carbsG)) }
    var fat by rememberSaveable { mutableStateOf(numberText(recipe?.fatG)) }
    val ingredients = remember {
        mutableStateListOf<IngredientDraft>().apply {
            addAll(recipe?.ingredients?.map { it.toDraft() }.orEmpty())
            if (isEmpty()) add(IngredientDraft())
        }
    }

    val qtyOk = ingredients.all { it.qty.isBlank() || it.qty.trim().toDoubleOrNull()?.let { q -> q >= 0 } == true }
    val recipeIngredients = ingredients.map {
        RecipeIngredient(it.name, it.qty.trim().toDoubleOrNull() ?: 0.0, it.unit, it.aisle, it.foodId)
    }
    var macrosTyped by rememberSaveable { mutableStateOf(!isNew) }
    val available = remember(nutrition, recipeIngredients, portions, foods) {
        nutrition?.estimate(recipeIngredients, portions.trim().toIntOrNull() ?: 0, foods)
    }
    val estimate = available.takeUnless { macrosTyped }
    val shownKcal = estimate?.kcal?.let(energy::fromKcal)?.toString() ?: kcal
    val shownProtein = estimate?.proteinG?.toString() ?: protein
    val shownCarbs = estimate?.carbsG?.toString() ?: carbs
    val shownFat = estimate?.fatG?.toString() ?: fat

    // Typing one value keeps the other three as they were estimated.
    fun typeMacro(set: () -> Unit) {
        kcal = shownKcal
        protein = shownProtein
        carbs = shownCarbs
        fat = shownFat
        macrosTyped = true
        set()
    }
    val draft = if (!qtyOk) {
        null
    } else {
        recipeFromDraft(
            id = recipe?.id.orEmpty(),
            name = name,
            portions = portions,
            cookMinutes = cookMinutes,
            kcal = shownKcal.trim().toIntOrNull()?.let(energy::toKcal)?.toString() ?: shownKcal,
            protein = shownProtein,
            carbs = shownCarbs,
            fat = shownFat,
            ingredients = recipeIngredients,
            createdAt = recipe?.createdAt ?: System.currentTimeMillis()
        )?.copy(imageUrl = recipe?.imageUrl.orEmpty())
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(WarmSurface).imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = WarmOnSurface)
                }
                Text(
                    if (isNew) "New recipe" else "Edit recipe",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmOnSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { draft?.let(onSave) }, enabled = draft != null) {
                    Text(
                        "Save",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (draft != null) MealsColors.Accent else WarmSecondaryText
                    )
                }
            }
            HorizontalDivider(color = WarmDivider)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditorField("Recipe name", name, { name = it }, Modifier.fillMaxWidth(), numeric = false)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorField(
                        "Portions",
                        portions,
                        { portions = it },
                        Modifier.weight(1f),
                        invalid = portions.trim().toIntOrNull()?.let { it < 1 } ?: true
                    )
                    EditorField("Cook time", cookMinutes, { cookMinutes = it }, Modifier.weight(1f), suffix = "min")
                }
                Text(
                    "Per portion",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmSecondaryText,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorField("Calories", shownKcal, { typeMacro { kcal = it } }, Modifier.weight(1f), suffix = energy.label)
                    EditorField("Protein", shownProtein, { typeMacro { protein = it } }, Modifier.weight(1f), suffix = "g")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorField("Carbs", shownCarbs, { typeMacro { carbs = it } }, Modifier.weight(1f), suffix = "g")
                    EditorField("Fat", shownFat, { typeMacro { fat = it } }, Modifier.weight(1f), suffix = "g")
                }
                if (estimate != null) {
                    Text("Estimated from the ingredients. Check the portions.", fontSize = 13.sp, color = WarmSecondaryText)
                    if (estimate.notCounted.isNotEmpty()) {
                        Text("Not counted: ${estimate.notCounted.joinToString(", ")}", fontSize = 13.sp, color = WarmSecondaryText)
                    }
                }
                if (macrosTyped && available != null) {
                    TextButton(onClick = { macrosTyped = false }, contentPadding = PaddingValues(0.dp)) {
                        Text(
                            "Estimate from the ingredients",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MealsColors.Accent
                        )
                    }
                }
                Text(
                    "Ingredients (for the whole recipe)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmSecondaryText,
                    modifier = Modifier.padding(top = 4.dp)
                )
                ingredients.forEachIndexed { index, ingredient ->
                    IngredientRow(
                        ingredient = ingredient,
                        foods = foods,
                        onChange = { ingredients[index] = it },
                        onRemove = { ingredients.removeAt(index) }
                    )
                }
                TextButton(onClick = { ingredients.add(IngredientDraft()) }) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = MealsColors.Accent, modifier = Modifier.size(20.dp))
                    Text("  Add ingredient", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
                }
            }
        }
    }
}

@Composable
private fun IngredientRow(
    ingredient: IngredientDraft,
    foods: List<SavedFood>,
    onChange: (IngredientDraft) -> Unit,
    onRemove: () -> Unit
) {
    var aisleMenu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            EditorField(
                "Ingredient",
                ingredient.name,
                { onChange(ingredient.copy(name = it, foodId = "")) },
                Modifier.weight(1f),
                numeric = false
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Remove ingredient", tint = WarmIcon)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            EditorField(
                "Qty",
                ingredient.qty,
                { onChange(ingredient.copy(qty = it)) },
                Modifier.width(88.dp),
                decimal = true,
                invalid = ingredient.qty.isNotBlank() && ingredient.qty.trim().toDoubleOrNull()?.let { it < 0 } != false
            )
            EditorField("Unit", ingredient.unit, { onChange(ingredient.copy(unit = it)) }, Modifier.width(88.dp), numeric = false)
            Box(modifier = Modifier.weight(1f)) {
                TextButton(onClick = { aisleMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(ingredient.aisle, fontSize = 14.sp, color = WarmOnSurface, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Aisle", tint = WarmIcon)
                }
                DropdownMenu(expanded = aisleMenu, onDismissRequest = { aisleMenu = false }) {
                    AISLES.forEach { aisle ->
                        DropdownMenuItem(
                            text = { Text(aisle) },
                            onClick = {
                                aisleMenu = false
                                onChange(ingredient.copy(aisle = aisle))
                            }
                        )
                    }
                }
            }
        }
        FoodLink(ingredient.name, ingredient.foodId, foods) { onChange(ingredient.copy(foodId = it)) }
    }
}

/** Under an ingredient (#89): the saved food it uses, or the ones that could be it. */
@Composable
private fun FoodLink(name: String, foodId: String, foods: List<SavedFood>, onLink: (String) -> Unit) {
    val linked = foods.firstOrNull { it.id == foodId }
    val padding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
    if (linked != null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Using ${foodTitle(linked)}", fontSize = 13.sp, color = WarmSecondaryText, modifier = Modifier.weight(1f))
            TextButton(onClick = { onLink("") }, contentPadding = padding) {
                Text("Undo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
            }
        }
        return
    }
    val suggestions = remember(name, foods) { suggestFoods(name, foods) }
    suggestions.forEach { food ->
        TextButton(onClick = { onLink(food.id) }, contentPadding = padding) {
            Text("Use your ${foodTitle(food)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MealsColors.Accent)
        }
    }
}

private fun foodTitle(food: SavedFood): String = listOf(food.name, food.brand).filter { it.isNotEmpty() }.joinToString(" · ")

@Composable
internal fun EditorField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    numeric: Boolean = true,
    decimal: Boolean = false,
    suffix: String? = null,
    invalid: Boolean = numeric && !decimal && value.isNotBlank() && value.trim().toIntOrNull()?.let { it < 0 } != false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        singleLine = true,
        isError = invalid,
        keyboardOptions = when {
            decimal -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
            numeric -> KeyboardOptions(keyboardType = KeyboardType.Number)
            else -> KeyboardOptions.Default
        },
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = WarmButtonOutline,
            focusedBorderColor = MealsColors.Accent,
            focusedLabelColor = MealsColors.Accent,
            cursorColor = MealsColors.Accent
        ),
        modifier = modifier
    )
}
