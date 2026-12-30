package app.theone.android.backend.database.settings.dto

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.roundToInt

// Units of measure (#83). Data is always stored in metric (kg, km, glasses of 250 ml, kcal, cm); these only
// convert what is shown and typed.

enum class WeightUnit(val label: String, private val kg: Double) {
    KG("kg", 1.0),
    LB("lb", 0.45359237);

    fun fromKg(value: Double): Double = value / kg

    fun toKg(value: Double): Double = value * kg

    /**
     * [weightKg] as a number in this unit: "60", "62.5". Pounds show one decimal, or the exact quarter pound when it is
     * one, so what was typed in lb reads back the same after being stored in kg.
     */
    fun format(weightKg: Double): String {
        val value = fromKg(weightKg)
        if (this == KG) return plain(value, 2)
        val quarter = (value * 4).roundToInt() / 4.0
        return if (abs(value - quarter) < 0.005) plain(quarter, 2) else plain(value, 1)
    }
}

enum class DistanceUnit(val label: String, val paceLabel: String, val speedLabel: String, private val km: Double) {
    KM("km", "/km", "km/h", 1.0),
    MILES("mi", "/mi", "mph", 1.609344);

    fun fromKm(value: Double): Double = value / km

    fun toKm(value: Double): Double = value * km
}

enum class WaterUnit(val label: String) {
    LITRES("L"),

    /** UK / Irish fluid ounces (28.41 ml), not US ones. */
    FL_OZ("fl oz");

    /** A number of 250 ml glasses in this unit, without trailing zeros: 5 -> "1.25" / "44". */
    fun ofGlasses(glasses: Int): String = when (this) {
        LITRES -> plain(glasses * 0.25, 2)
        FL_OZ -> (glasses * ML_PER_GLASS / ML_PER_FL_OZ).roundToInt().toString()
    }

    /** "0.25 L" / "8.8 fl oz". */
    val perGlass: String
        get() = when (this) {
            LITRES -> "0.25 L"
            FL_OZ -> "${plain(ML_PER_GLASS / ML_PER_FL_OZ, 1)} fl oz"
        }
}

enum class EnergyUnit(val label: String, private val perKcal: Double) {
    KCAL("kcal", 1.0),
    KJ("kJ", 4.184);

    fun fromKcal(kcal: Int): Int = (kcal * perKcal).roundToInt()

    /** Unrounded, for small amounts of food. */
    fun fromKcal(kcal: Double): Double = kcal * perKcal

    fun toKcal(value: Int): Int = (value / perKcal).roundToInt()

    fun toKcal(value: Double): Double = value / perKcal
}

/** For body measurements (#90). */
enum class LengthUnit(val label: String, private val cm: Double) {
    CM("cm", 1.0),
    INCHES("in", 2.54);

    fun fromCm(value: Double): Double = value / cm

    fun toCm(value: Double): Double = value * cm

    /** [valueCm] as a number in this unit, to one decimal: "80", "31.5". */
    fun format(valueCm: Double): String = plain(fromCm(valueCm), 1)
}

/** The units chosen in Settings -> Workout, Meals and Diary. */
data class Units(
    val weight: WeightUnit = WeightUnit.KG,
    val distance: DistanceUnit = DistanceUnit.KM,
    val water: WaterUnit = WaterUnit.LITRES,
    val energy: EnergyUnit = EnergyUnit.KCAL,
    val length: LengthUnit = LengthUnit.CM
)

private const val ML_PER_GLASS = 250.0
private const val ML_PER_FL_OZ = 28.4130625

private fun plain(value: Double, decimals: Int): String =
    BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
