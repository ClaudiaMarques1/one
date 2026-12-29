package app.theone.android.backend.database.dashboard

import app.theone.android.backend.database.dashboard.dto.SupportMessage

/** In-memory [SupportRepository] for tests: records what was sent. Set [failNext] to make the next send throw. */
class FakeSupportRepository : SupportRepository {
    val sent = mutableListOf<SupportMessage>()
    var failNext: Throwable? = null

    override suspend fun send(message: SupportMessage) {
        failNext?.let {
            failNext = null
            throw it
        }
        sent += message
    }
}
