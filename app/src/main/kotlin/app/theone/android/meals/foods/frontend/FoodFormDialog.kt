package app.theone.android.meals.foods.frontend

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.theone.android.meals.foods.backend.FoodDraft
import app.theone.android.meals.foods.backend.FoodForm
import app.theone.android.meals.foods.backend.GRAMS
import app.theone.android.meals.foods.backend.MILLILITRES
import app.theone.android.meals.foods.backend.formatAmount
import app.theone.android.meals.foods.backend.parseDecimal
import app.theone.android.meals.frontend.EditorField
import app.theone.android.meals.frontend.MealsSegmentedControl
import app.theone.android.ui.LocalUnits
import app.theone.android.ui.theme.CardSurface
import app.theone.android.ui.theme.MealsColors
import app.theone.android.ui.theme.WarmDivider
import app.theone.android.ui.theme.WarmOnSurface
import app.theone.android.ui.theme.WarmSecondaryText
import app.theone.android.ui.theme.WarmSurface
import kotlin.math.roundToInt

/** Add or edit a food (#89): the label's values per 100 g or ml; per 1 g and per pack are worked out below. */
@Composable
internal fun FoodFormDialog(form: FoodForm, onSave: (FoodDraft) -> Unit, onDelete: (String) -> Unit, onDismiss: () -> Unit) {
    val start = form.draft
    val energy = LocalUnits.current.energy
    val startKcal = start.kcal?.let { energy.fromKcal(it).toString() }.orEmpty()

    fun text(value: Double?) = value?.let { formatAmount(it) }.orEmpty()
    var name by rememberSaveable { mutableStateOf(start.name) }
    var brand by rememberSaveable { mutableStateOf(start.brand) }
    var unit by rememberSaveable { mutableStateOf(start.unit) }
    var kcal by rememberSaveable { mutableStateOf(startKcal) }
    var protein by rememberSaveable { mutableStateOf(text(start.proteinG)) }
    var carbs by rememberSaveable { mutableStateOf(text(start.carbsG)) }
    var fat by rememberSaveable { mutableStateOf(text(start.fatG)) }
    var pack by rememberSaveable { mutableStateOf(text(start.packSize)) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val draft = start.copy(
        name = name,
        brand = brand,
        unit = unit,
        kcal = if (kcal == startKcal) start.kcal else parseDecimal(kcal)?.let { energy.toKcal(it.roundToInt()) },
        proteinG = parseDecimal(protein),
        carbsG = parseDecimal(carbs),
        fatG = parseDecimal(fat),
        packSize = parseDecimal(pack)
    )
    val packInvalid = pack.isNotBlank() && draft.packSize == null
    val saved = draft.toSaved().takeUnless { packInvalid }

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
                    if (start.id.isEmpty()) "New food" else "Edit food",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmOnSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onSave(draft) }, enabled = saved != null) {
                    Text(
                        "Save",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (saved != null) MealsColors.Accent else WarmSecondaryText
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
                EditorField("Food name", name, { name = it }, Modifier.fillMaxWidth(), numeric = false)
                EditorField("Brand (optional)", brand, { brand = it }, Modifier.fillMaxWidth(), numeric = false)
                MealsSegmentedControl(
                    labels = listOf("Per 100 g", "Per 100 ml"),
                    selected = if (unit == GRAMS) 0 else 1,
                    onSelect = { unit = if (it == 0) GRAMS else MILLILITRES }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ValueField("Calories", kcal, { kcal = it }, energy.label, Modifier.weight(1f))
                    ValueField("Protein", protein, { protein = it }, "g", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ValueField("Carbs", carbs, { carbs = it }, "g", Modifier.weight(1f))
                    ValueField("Fat", fat, { fat = it }, "g", Modifier.weight(1f))
                }
                if (draft.tooManyGrams()) {
                    Text(
                        "Protein, carbs and fat add up to more than 100 g. Check the label.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                ValueField("Pack size (optional)", pack, { pack = it }, unit, Modifier.fillMaxWidth())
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

@Composable
private fun ValueField(label: String, value: String, onValue: (String) -> Unit, suffix: String, modifier: Modifier) {
    val invalid = value.isNotBlank() && parseDecimal(value) == null
    EditorField(label, value, onValue, modifier, decimal = true, suffix = suffix, invalid = invalid)
}
