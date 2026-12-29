package app.theone.android.backend.workout.sessions

import app.theone.android.backend.database.settings.dao.DEFAULT_MUSIC_APP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicAppsTest {
    private val youTubeMusic = "com.google.android.apps.youtube.music"

    @Test
    fun `installed apps come first and the rest are still offered`() {
        val apps = mergeMusicApps(emptyMap()) { it == youTubeMusic }

        assertEquals(MusicApp(youTubeMusic, "YouTube Music", installed = true), apps.first())
        assertEquals(MusicApp("com.spotify.music", "Spotify", installed = false), apps[1])
        assertEquals(KnownMusicApps.size, apps.size)
    }

    @Test
    fun `another player on the phone is added once, a known one is not repeated`() {
        val apps = mergeMusicApps(mapOf("org.example.player" to "My Player", youTubeMusic to "YT Music")) { it != "com.spotify.music" }

        assertEquals(KnownMusicApps.size + 1, apps.size)
        assertEquals("My Player", apps.single { it.packageName == "org.example.player" }.label)
        assertEquals("YouTube Music", apps.single { it.packageName == youTubeMusic }.label)
    }

    @Test
    fun `nothing connected or an uninstalled app means the phone's default`() {
        val apps = mergeMusicApps(emptyMap()) { it == youTubeMusic }

        assertEquals("YouTube Music", connectedMusicApp(youTubeMusic, apps)?.label)
        assertNull(connectedMusicApp(DEFAULT_MUSIC_APP, apps))
        assertNull(connectedMusicApp("com.spotify.music", apps))
    }
}
