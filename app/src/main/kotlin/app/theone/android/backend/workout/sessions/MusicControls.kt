package app.theone.android.backend.workout.sessions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent

/**
 * Controls the phone's music from the workout bar (#124) with media keys, like a headset's buttons: they
 * reach whichever player was used last (Spotify, YouTube Music, ...). No permission or login needed, but
 * no track name either - reading that would need notification access.
 */
class MusicControls(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    val isPlaying: Boolean get() = audio.isMusicActive

    fun playPause() = press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun next() = press(KeyEvent.KEYCODE_MEDIA_NEXT)

    fun previous() = press(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    /** Opens [app], or the phone's default music app when null; false when there is none. */
    fun openMusicApp(app: MusicApp?): Boolean = try {
        val intent = app?.let { context.packageManager.getLaunchIntentForPackage(it.packageName) }
            ?: Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private fun press(keyCode: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }
}
