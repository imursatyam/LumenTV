package tv.lumen.browser

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttpClient singleton so favicons, downloads, filter updates,
 * and release checks share one connection pool and thread dispatcher.
 */
object Http {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun shutdown() {
        try {
            client.dispatcher.cancelAll()
            client.connectionPool.evictAll()
        } catch (_: Exception) {
        }
    }
}
