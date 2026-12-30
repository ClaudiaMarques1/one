package app.theone.android.backend.database.diary.dto

/** One day's body check-in (#90), stored in metric; null = not measured. [id] is the date, so a day has one. */
data class BodyCheckIn(
    val id: String = "",
    /** ISO `yyyy-MM-dd`. */
    val date: String = "",
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val chestCm: Double? = null,
    val hipsCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)
