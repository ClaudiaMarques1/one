package app.theone.android.frontend.meals.foods

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.GRAMS
import app.theone.android.backend.database.meals.dto.MILLILITRES
import app.theone.android.backend.database.meals.dto.formatAmount
import app.theone.android.backend.database.meals.dto.parseDecimal
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.meals.foods.FoodBasis
import app.theone.android.backend.meals.foods.FoodForm
import app.theone.android.backend.meals.foods.FoodNumber
import app.theone.android.backend.meals.foods.canSwitchBasis
import app.theone.android.frontend.meals.DropdownChoice
import app.theone.android.frontend.meals.EditorField
import app.theone.android.frontend.meals.MealsDropdown
import app.theone.android.frontend.meals.NewMeal
import app.theone.android.frontend.meals.parseAmount
import app.theone.android.frontend.shared.theme.CardSurface
import app.theone.android.frontend.shared.theme.MealsColors
import app.theone.android.frontend.shared.theme.WarmDivider
import app.theone.android.frontend.shared.theme.WarmOnSurface
import app.theone.android.frontend.shared.theme.WarmSecondaryText
import app.theone.android.frontend.shared.theme.WarmSurface
import app.theone.android.frontend.utils.LocalUnits

private val FoodNumberSaver = listSaver<FoodNumber, Any?>(
    save = { listOf(it.text, it.exact) },
    restore = { FoodNumber(it[0] as String, it[1] as Double?) }
)

/**
 * Add or edit a food (#89). The values are typed for 1 g, 100 g or the whole pack, and switching converts them. With [onAddMeal]
 * a new one can also be a whole meal: its totals are added to the slot ([addMealLabel]) and no food is saved.
 */
@Composable
internal fun FoodFormDialog(
    form: FoodForm,
    onSave: (FoodDraft) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
    addMealLabel: String = "",
    onAddMeal: ((NewMeal) -> Unit)? = null
) {
    val start = form.draft
    val energy = LocalUnits.current.energy

    var name by rememberSaveable { mutableStateOf(start.name) }
    var brand by rememberSaveable { mutableStateOf(start.brand) }
    var unit by rememberSaveable { mutableStateOf(start.unit) }
    var basis by rememberSaveable { mutableStateOf(FoodBasis.HUNDRED) }
    var kcal by rememberSaveable(stateSaver = FoodNumberSaver) { mutableStateOf(FoodNumber.of(start.kcal?.let(energy::fromKcal))) }
    var protein by rememberSaveable(stateSaver = FoodNumberSaver) { mutableStateOf(FoodNumber.of(start.proteinG)) }
    var carbs by rememberSaveable(stateSaver = FoodNumberSaver) { mutableStateOf(FoodNumber.of(start.carbsG)) }
    var fat by rememberSaveable(stateSaver = FoodNumberSaver) { mutableStateOf(FoodNumber.of(start.fatG)) }
    var pack by rememberSaveable { mutableStateOf(start.packSize?.let { formatAmount(it) }.orEmpty()) }
    var favourite by rememberSaveable { mutableStateOf(start.favourite) }
    var mealFavourite by rememberSaveable { mutableStateOf(true) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val isMeal = basis == FoodBasis.MEAL
    val packSize = parseDecimal(pack)
    val draft = start.copy(
        name = name,
        brand = brand,
        unit = unit,
        kcal = kcal.per100(basis, packSize)?.let(energy::toKcal),
        proteinG = protein.per100(basis, packSize),
        carbsG = carbs.per100(basis, packSize),
        fatG = fat.per100(basis, packSize),
        packSize = packSize,
        favourite = favourite
    )
    val packInvalid = pack.isNotBlank() && draft.packSize == null
    val saved = draft.toSaved().takeUnless { packInvalid }
    val meal = if (isMeal) wholeMeal(name, kcal.text, protein.text, carbs.text, fat.text, energy, mealFavourite) else null
    val ready = if (isMeal) meal != null else saved != null
    val bases = FoodBasis.entries.filter { it != FoodBasis.MEAL || (onAddMeal != null && start.id.isEmpty() && start.barcode.isEmpty()) }

    fun switchTo(next: FoodBasis) {
        kcal = kcal.converted(basis, next, packSize)
        protein = protein.converted(basis, next, packSize)
        carbs = carbs.converted(basis, next, packSize)
        fat = fat.converted(basis, next, packSize)
        basis = next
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
                    when {
                        isMeal -> "New meal"
                        start.id.isEmpty() -> "New food"
                        else -> "Edit food"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmOnSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { if (meal != null) onAddMeal?.invoke(meal) else onSave(draft) }, enabled = ready) {
                    Text(
                        if (isMeal) addMealLabel else "Save",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ready) MealsColors.Accent else WarmSecondaryText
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
                form.note?.let { Text(it, fontSize = 13.sp, lineHeight = 18.sp, color = WarmSecondaryText) }
                EditorField(if (isMeal) "Meal name" else "Food name", name, { name = it }, Modifier.fillMaxWidth(), numeric = false)
                if (!isMeal) EditorField("Brand (optional)", brand, { brand = it }, Modifier.fillMaxWidth(), numeric = false)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Captioned("Values for", Modifier.weight(1f)) {
                        val hasValues = listOf(kcal, protein, carbs, fat).any { it.text.isNotBlank() }
                        MealsDropdown(
                            text = basis.label(unit),
                            choices = bases.map { option ->
                                val allowed = canSwitchBasis(basis, option, packSize, hasValues)
                                DropdownChoice(option.label(unit), allowed, if (allowed) null else "Type the pack size first")
                            },
                            onSelect = { switchTo(bases[it]) },
                            onClickLabel = "Choose what the values are for"
                        )
                    }
                    if (!isMeal) {
                        Captioned("Unit", Modifier.weight(1f)) { UnitDropdown(unit, { unit = it }) }
                    }
                }
                if (!isMeal) {
                    val label = if (basis == FoodBasis.PACK) "Pack size" else "Pack size (optional)"
                    EditorField(label, pack, { pack = it }, Modifier.fillMaxWidth(), decimal = true, suffix = unit, invalid = packInvalid)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ValueField("Calories", kcal, { kcal = it }, energy.label, isMeal, Modifier.weight(1f))
                    ValueField("Protein", protein, { protein = it }, "g", isMeal, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ValueField("Carbs", carbs, { carbs = it }, "g", isMeal, Modifier.weight(1f))
                    ValueField("Fat", fat, { fat = it }, "g", isMeal, Modifier.weight(1f))
                }
                if (draft.tooManyGrams()) {
                    Text(
                        "Protein, carbs and fat add up to more than the food weighs. Check the label.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                FavouriteSwitch(
                    checked = if (isMeal) mealFavourite else favourite,
                    onChange = { if (isMeal) mealFavourite = it else favourite = it }
                )
                if (start.barcode.isNotEmpty()) Text("Barcode ${start.barcode}", fontSize = 13.sp, color = WarmSecondaryText)
                saved?.let { food ->
                    foodTable(food, energy).forEach { (label, values) ->
                        Column {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WarmSecondaryText)
                            Text(values, fontSize = 15.sp, color = WarmOnSurface)
                        }
                    }
                }
                if (start.id.isNotEmpty()) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete food", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete food?") },
            text = { Text("${start.name} leaves your foods. Meals you already logged stay as they are.") },
            confirmButton = {
                TextButton(onClick = { onDelete(start.id) }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel", color = WarmOnSurface) } },
            containerColor = CardSurface
        )
    }
}

/** A whole meal's totals, by the Add sheet's rules: calories are needed, a blank macro counts as 0. */
private fun wholeMeal(
    name: String,
    kcal: String,
    protein: String,
    carbs: String,
    fat: String,
    energy: EnergyUnit,
    favourite: Boolean
): NewMeal? {
    if (name.isBlank() || kcal.isBlank()) return null
    return NewMeal(
        name = name.trim(),
        kcal = energy.toKcal(parseAmount(kcal) ?: return null),
        proteinG = parseAmount(protein) ?: return null,
        carbsG = parseAmount(carbs) ?: return null,
        fatG = parseAmount(fat) ?: return null,
        saveToFavourites = favourite
    )
}

@Composable
private fun Captioned(caption: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(caption, fontSize = 13.sp, color = WarmSecondaryText)
        content()
    }
}

/** g or ml. */
@Composable
internal fun UnitDropdown(unit: String, onUnit: (String) -> Unit, modifier: Modifier = Modifier) {
    val units = listOf(GRAMS, MILLILITRES)
    MealsDropdown(unit, units.map { DropdownChoice(it) }, { onUnit(units[it]) }, "Choose g or ml", modifier)
}

@Composable
private fun FavouriteSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Save to favourites", fontSize = 15.sp, color = WarmOnSurface, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = MealsColors.Accent, checkedBorderColor = MealsColors.Accent)
        )
    }
}

/** A food takes decimals; a whole meal only whole numbers. */
@Composable
private fun ValueField(
    label: String,
    value: FoodNumber,
    onValue: (FoodNumber) -> Unit,
    suffix: String,
    whole: Boolean,
    modifier: Modifier
) {
    val invalid = value.text.isNotBlank() && if (whole) parseAmount(value.text) == null else value.exact == null
    EditorField(label, value.text, { onValue(FoodNumber(it)) }, modifier, decimal = !whole, suffix = suffix, invalid = invalid)
}
