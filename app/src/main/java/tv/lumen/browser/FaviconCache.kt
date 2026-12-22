package tv.lumen.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Lightweight OkHttp + memory/disk LRU favicon loader so Home, Tabs,
 * and History cards display real website logos smoothly on Android TV.
 */
class FaviconCache(context: Context) {
    private val cacheDir = File(context.cacheDir, "favicons").apply { mkdirs() }
    private val mem = LruCache<String, Bitmap>(64)
    private val inFlight = HashSet<String>()
    private val main = Handler(Looper.getMainLooper())
    private val exec = Executors.newFixedThreadPool(2)
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun load(url: String?, target: ImageView) {
        val host = try {
            Uri.parse(url ?: "").host?.lowercase()?.removePrefix("www.") ?: ""
        } catch (_: Exception) {
            ""
        }
        target.tag = host
        if (host.isEmpty()) {
            target.setImageResource(R.drawable.ic_globe)
            return
        }
        mem.get(host)?.let {
            target.setImageBitmap(it)
            return
        }
        target.setImageResource(R.drawable.ic_globe)

        synchronized(inFlight) {
            if (!inFlight.add(host)) return
        }

        exec.execute {
            var bmp: Bitmap? = null
            try {
                val disk = File(cacheDir, "${host.hashCode()}.png")
                if (disk.exists() && disk.length() > 0L) {
                    bmp = BitmapFactory.decodeFile(disk.absolutePath)
                } else {
                    val req = Request.Builder()
                        .url("https://www.google.com/s2/favicons?domain=$host&sz=128")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val bytes = resp.body?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                if (decoded != null) {
                                    disk.writeBytes(bytes)
                                    bmp = decoded
                                }
                            }
                        }
                    }
                }
                if (bmp != null) {
                    mem.put(host, bmp)
                }
            } catch (_: Exception) {
            } finally {
                synchronized(inFlight) { inFlight.remove(host) }
            }
            val result = bmp ?: return@execute
            main.post {
                if (target.tag == host) {
                    target.setImageBitmap(result)
                }
            }
        }
    }

    fun clear() {
        mem.evictAll()
        exec.execute {
            try {
                cacheDir.listFiles()?.forEach { it.delete() }
            } catch (_: Exception) {
            }
        }
    }

    fun shutdown() {
        exec.shutdownNow()
    }
}
