package app.theone.android.frontend.meals

import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.WaterUnit
import app.theone.android.backend.meals.DayState
import app.theone.android.backend.meals.ShoppingGroup
import app.theone.android.backend.meals.servingsLabel
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Display text for the Meals screens (meals handoff "Shared patterns"). Numbers use en-GB grouping
// ("2,500") whatever the device locale, as the handoff specifies.

private val Grouping: NumberFormat = NumberFormat.getIntegerInstance(Locale.UK)

/** The header title for [date]: "Today", "Tomorrow", "Yesterday", or the weekday ("Friday"). */
internal fun dayTitle(date: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when (date) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(DateTimeFormatter.ofPattern("EEEE", locale))
}

/**
 * The line under [dayTitle]: "Thursday, 19 Nov" under Today / Tomorrow / Yesterday, but just "24 Nov"
 * further out, where the title is already the weekday.
 */
internal fun dayDateLabel(date: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String {
    val nearby = date in today.minusDays(1)..today.plusDays(1)
    return date.format(DateTimeFormatter.ofPattern(if (nearby) "EEEE, d MMM" else "d MMM", locale))
}

/** "2,500", in [energy]'s unit. */
internal fun formatKcal(kcal: Int, energy: EnergyUnit = EnergyUnit.KCAL): String = Grouping.format(energy.fromKcal(kcal))

/** "640 kcal · P 48 · C 70 · F 16". */
internal fun macroLine(kcal: Int, proteinG: Int, carbsG: Int, fatG: Int, energy: EnergyUnit = EnergyUnit.KCAL): String =
    "${formatKcal(kcal, energy)} ${energy.label} · P $proteinG · C $carbsG · F $fatG"

/** A meal row's line: macros, plus `· 2 servings` for a recipe eaten at other than one serving (#88). */
internal fun mealLine(meal: PlannedMeal, energy: EnergyUnit = EnergyUnit.KCAL): String =
    macroLine(meal.kcal, meal.proteinG, meal.carbsG, meal.fatG, energy) +
        if (meal.recipeId.isNotEmpty() && meal.servings != 1.0) " · ${servingsLabel(meal.servings)}" else ""

/** "1.25 of 2.5 L", "44 of 88 fl oz". */
internal fun waterLabel(glasses: Int, targetGlasses: Int, unit: WaterUnit = WaterUnit.LITRES): String =
    "${unit.ofGlasses(glasses)} of ${unit.ofGlasses(targetGlasses)} ${unit.label}"

/** Footer of the Add sheet: "Pick a meal", or "Add 2 to Snacks". */
internal fun addButtonLabel(slotLabel: String, picks: Int): String =
    if (picks == 0) "Pick a meal" else "Add $picks to $slotLabel"

/** A kcal/gram field of a whole meal (Add as new): blank counts as 0, anything else must be a whole number >= 0. */
internal fun parseAmount(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.toIntOrNull()?.takeIf { it >= 0 }
}

/** A slot or workout time: "08:00" in 24-hour locales, "8:00 AM" in 12-hour ones (pass DateFormat.is24HourFormat). */
internal fun formatMinutes(minutes: Int, is24Hour: Boolean, locale: Locale = Locale.getDefault()): String =
    LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", locale))

/** Under the big "kcal left" number: "1,060 eaten of 2,500 · 900 more planned". */
internal fun timelineSummary(eatenKcal: Int, targetKcal: Int, morePlannedKcal: Int, energy: EnergyUnit = EnergyUnit.KCAL): String =
    "${formatKcal(eatenKcal, energy)} eaten of ${formatKcal(targetKcal, energy)} · ${formatKcal(morePlannedKcal, energy)} more planned"

/** Next to the big number: "kcal left today", or "kcal over today" when [kcalLeft] is below zero (#133). */
internal fun kcalLeftLabel(kcalLeft: Int, isToday: Boolean, energy: EnergyUnit = EnergyUnit.KCAL): String =
    "${energy.label} ${if (kcalLeft < 0) "over" else "left"}" + if (isToday) " today" else ""

/** A macro tile: "108 g left", or "-12 g over" past the target (#133). */
internal fun gramsLeft(eaten: Int, target: Int): String {
    val left = target - eaten
    return "$left g ${if (left < 0) "over" else "left"}"
}

/** The timeline header: "November". */
internal fun monthLabel(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofPattern("LLLL", locale))

/** Week strip weekday: "Sun". */
internal fun shortWeekday(date: LocalDate, locale: Locale = Locale.getDefault()): String =
    date.format(DateTimeFormatter.ofPattern("EEE", locale))

/** An empty slot on the timeline: "Plan post-workout". */
internal fun planSlotLabel(slotLabel: String): String = "Plan ${slotLabel.lowercase()}"

/** Under the Rest day switch: "Workout logged · training-day targets · 2,500 kcal" when locked. */
internal fun restDaySubtitle(rest: Boolean, workoutLogged: Boolean, kcal: String, unit: String = "kcal"): String = when {
    workoutLogged -> "Workout logged · training-day targets · $kcal $unit"
    rest -> "Rest-day targets · $kcal $unit"
    else -> "Training-day targets · $kcal $unit"
}

/** Week plan range: "15 - 21 Nov", or "29 Nov - 5 Dec" across months (plain hyphen, repo style). */
internal fun weekRangeLabel(first: LocalDate, last: LocalDate, locale: Locale = Locale.getDefault()): String {
    val month = DateTimeFormatter.ofPattern("MMM", locale)
    return if (first.month == last.month) {
        "${first.dayOfMonth} - ${last.dayOfMonth} ${last.format(month)}"
    } else {
        "${first.dayOfMonth} ${first.format(month)} - ${last.dayOfMonth} ${last.format(month)}"
    }
}

/** Week plan row summary: past = what was eaten, today = both, future = what's planned. */
internal fun weekDaySummary(
    state: DayState,
    eatenKcal: Int,
    plannedKcal: Int,
    targetKcal: Int,
    energy: EnergyUnit = EnergyUnit.KCAL
): String = when (state) {
    DayState.PAST -> "${formatKcal(eatenKcal, energy)} of ${formatKcal(targetKcal, energy)} ${energy.label}"
    DayState.TODAY -> "${formatKcal(eatenKcal, energy)} eaten · ${formatKcal(plannedKcal, energy)} planned"
    DayState.FUTURE -> if (plannedKcal > 0) "${formatKcal(plannedKcal, energy)} ${energy.label} planned" else "Nothing planned"
}

/** A recipe row: "520 kcal · P 42 · C 38 · F 20 · 50 min" (no time when it's 0). */
internal fun recipeLine(
    kcal: Int,
    proteinG: Int,
    carbsG: Int,
    fatG: Int,
    cookMinutes: Int,
    energy: EnergyUnit = EnergyUnit.KCAL
): String = macroLine(kcal, proteinG, carbsG, fatG, energy) + if (cookMinutes > 0) " · $cookMinutes min" else ""

/** A shopping quantity: "250 g", "1.5 tins", "4" - up to 2 decimals, no trailing zeros. */
internal fun formatQty(qty: Double, unit: String): String {
    if (qty <= 0.0) return ""
    val number = BigDecimal(qty).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return if (unit.isBlank()) number else "$number $unit"
}

/** 1e subtitle: "From your plan for 19 - 22 Nov · 12 to buy". */
internal fun shoppingSubtitle(from: LocalDate, to: LocalDate, toBuy: Int, locale: Locale = Locale.getDefault()): String {
    val range = if (from == to) {
        "${from.dayOfMonth} ${from.format(DateTimeFormatter.ofPattern("MMM", locale))}"
    } else {
        weekRangeLabel(from, to, locale)
    }
    return "From your plan for $range · $toBuy to buy"
}

/** Share: the unticked items as plain text, by aisle. */
internal fun shoppingShareText(groups: List<ShoppingGroup>): String = buildString {
    append("Shopping list")
    groups.forEach { group ->
        val open = group.items.filter { !it.checked }
        if (open.isEmpty()) return@forEach
        append("\n\n").append(group.aisle)
        open.forEach { item ->
            append("\n- ").append(item.name)
            formatQty(item.qty, item.unit).takeIf { it.isNotEmpty() }?.let { append(" ").append(it) }
        }
    }
}

/** Under a recipe in Owned: "4 portions · 2 ingredients". */
internal fun recipeServingLine(portions: Int, ingredients: Int): String =
    "${if (portions == 1) "1 portion" else "$portions portions"} · ${if (ingredients == 1) "1 ingredient" else "$ingredients ingredients"}"

/** Under a recipe's name when reading it: "4 portions · 50 min" (no time when it's 0). */
internal fun recipeDetailLine(portions: Int, cookMinutes: Int): String =
    (if (portions == 1) "1 portion" else "$portions portions") + if (cookMinutes > 0) " · $cookMinutes min" else ""
