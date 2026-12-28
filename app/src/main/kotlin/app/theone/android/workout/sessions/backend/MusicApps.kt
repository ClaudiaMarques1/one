package app.theone.android.workout.sessions.backend

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** An app that can be connected in Settings -> Workout -> Connect music app (#124). */
data class MusicApp(val packageName: String, val label: String, val installed: Boolean = true)

/** Stored when no app is connected: the phone's default music app. */
const val DEFAULT_MUSIC_APP = ""

/** The services offered even when not installed. Also in the manifest's <queries>, or Android hides them. */
val KnownMusicApps = listOf(
    "com.spotify.music" to "Spotify",
    "com.google.android.apps.youtube.music" to "YouTube Music",
    "com.apple.android.music" to "Apple Music",
    "com.amazon.mp3" to "Amazon Music",
    "com.soundcloud.android" to "SoundCloud",
    "deezer.android.app" to "Deezer",
    "com.aspiro.tidal" to "TIDAL",
    "com.sec.android.app.music" to "Samsung Music",
    "com.pandora.android" to "Pandora",
    "com.audiomack" to "Audiomack",
    "com.qobuz.music" to "Qobuz",
    "com.bandcamp.android" to "Bandcamp",
    "tunein.player" to "TuneIn Radio",
    "com.bbc.sounds" to "BBC Sounds",
    "au.com.shiftyjelly.pocketcasts" to "Pocket Casts",
    "com.audible.application" to "Audible"
)

/** The known services plus any other player on the phone, installed ones first. */
fun musicApps(context: Context): List<MusicApp> {
    val packages = context.packageManager
    val others = packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC), 0)
        .associate { it.activityInfo.packageName to it.activityInfo.applicationInfo.loadLabel(packages).toString() }
    return mergeMusicApps(others) { packages.getLaunchIntentForPackage(it) != null }
}

/** [others] (package to name) are players found on the phone; the known services keep their own name and order. */
fun mergeMusicApps(others: Map<String, String>, isInstalled: (String) -> Boolean): List<MusicApp> {
    val known = KnownMusicApps.map { (name, label) -> MusicApp(name, label, isInstalled(name)) }
    val extra = (others - KnownMusicApps.map { it.first }.toSet())
        .filterKeys(isInstalled)
        .map { (name, label) -> MusicApp(name, label) }
    return (known + extra).sortedByDescending { it.installed }
}

/** The connected app, or null for the phone's default - also when the connected one was uninstalled. */
fun connectedMusicApp(stored: String, apps: List<MusicApp>): MusicApp? = apps.firstOrNull { it.packageName == stored && it.installed }

/** Opens the app's Google Play page, in the browser on a phone without Google Play. */
fun openMusicAppInStore(context: Context, packageName: String) {
    fun view(uri: String) = context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    try {
        view("market://details?id=$packageName")
    } catch (_: ActivityNotFoundException) {
        runCatching { view("https://play.google.com/store/apps/details?id=$packageName") }
    }
}
