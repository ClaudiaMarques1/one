package app.theone.android.backend.database.meals.dao

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** GET for the public recipe and food databases: plain `HttpURLConnection`, no HTTP library. Call it off the main thread. */
internal object MealsHttp {
    private const val USER_AGENT = "One/1.0 (+https://github.com/ClaudiaMarques1/one)"
    private const val TIMEOUT_MS = 15_000

    /** The body, or null for "not found" (404); any other answer throws. */
    fun get(url: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            return when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().use { it.readText() }
                HttpURLConnection.HTTP_NOT_FOUND -> null
                else -> throw IOException("${connection.url.host} answered $code")
            }
        } finally {
            connection.disconnect()
        }
    }
}
