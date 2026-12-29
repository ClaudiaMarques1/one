package app.theone.android.backend.database

/**
 * E2E runs (#80): Maestro starts a debug build with the `e2e=true` extra, and the app then talks to the
 * local Firebase emulators instead of the real project. A release build (not debuggable) never does.
 */
object E2eMode {
    const val EXTRA = "e2e"

    fun useEmulators(debuggable: Boolean, extra: String?): Boolean = debuggable && extra == "true"
}
