package app.theone.android.dashboard.support.backend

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
