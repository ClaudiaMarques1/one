package app.theone.android.dashboard.support.backend

interface SupportRepository {
    /** Saves [message]. Returns once it's stored or queued to send when back online; throws on failure. */
    suspend fun send(message: SupportMessage)
}
