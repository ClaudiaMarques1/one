package app.theone.android.backend.database.dashboard.dto

// A Contact us or Report a problem message (#104, handover design_handoff_help_feedback "Payload"), saved
// to users/{uid}/supportMessages. Emailing it to the team inbox happens server-side later - the app never
// holds the inbox address.

data class SupportMessage(
    val id: String = "",
    /** [TYPE_FEEDBACK] or [TYPE_BUG]. */
    val type: String = "",
    /** Feedback only: the chip picked under "About" (Idea, Question ...). */
    val topic: String? = null,
    /** Bug only: where it happened (Home, Workout ...). */
    val section: String? = null,
    val message: String = "",
    /** Feedback only, with "I'd like a reply" on: the user's email, for the reply. */
    val replyTo: String? = null,
    /** Bug only, with "Include device info" on. */
    val device: DeviceInfo? = null,
    /** Filled in by the repository from the signed-in user. */
    val userId: String = "",
    val appVersion: String = "",
    /** ISO-8601 instant. */
    val sentAt: String = ""
) {
    companion object {
        const val TYPE_FEEDBACK = "feedback"
        const val TYPE_BUG = "bug"
    }
}

data class DeviceInfo(
    val model: String = "",
    val os: String = "",
    val appVersion: String = ""
)

/** "Pixel 8 · Android 15 · App 1.4.0 (212)" - the line shown under "Include device info". */
fun DeviceInfo.label(): String = "$model · $os · App $appVersion"

/** Longest message the forms accept (handover "Limits"). */
const val SUPPORT_MESSAGE_MAX_LENGTH = 2000
