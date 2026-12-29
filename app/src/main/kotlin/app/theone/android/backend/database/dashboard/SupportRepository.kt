package app.theone.android.backend.database.dashboard

import app.theone.android.backend.database.dashboard.dto.SupportMessage

interface SupportRepository {
    /** Saves [message]. Returns once it's stored or queued to send when back online; throws on failure. */
    suspend fun send(message: SupportMessage)
}
