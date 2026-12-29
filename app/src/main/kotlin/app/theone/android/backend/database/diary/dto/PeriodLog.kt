package app.theone.android.backend.database.diary.dto

/**
 * A logged period (#91): it started on [start] (ISO `yyyy-MM-dd`, also the document id, so one start per
 * day) and lasts [lengthDays]. Starts logged in the Calendar and starts made by a journal entry's flow are
 * the same records.
 */
data class PeriodLog(
    val id: String = "",
    val start: String = "",
    val lengthDays: Int = DEFAULT_PERIOD_LENGTH,
    val createdAt: Long = 0L
)
