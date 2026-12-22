package tv.lumen.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Real in-app file downloader backed by OkHttp with live progress %,
 * transfer speed, persistence, cancel/retry, and FileProvider opening.
 */
class DownloadEngine(
    private val context: Context,
    private val onUpdate: () -> Unit
) {
    private val prefs = context.getSharedPreferences("prism_downloads", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val exec = Executors.newFixedThreadPool(2)
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val client get() = Http.client

    val items = ArrayList<DownloadItem>()

    init {
        load()
    }

    fun downloadDir(): File {
        val ext = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val dir = ext ?: File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun activeCount(): Int = synchronized(items) { items.count { it.status == DownloadStatus.DOWNLOADING } }

    fun enqueue(url: String, userAgent: String, contentDisposition: String?, mimeType: String?): DownloadItem {
        val lowUrl = url.trim().lowercase()
        require(lowUrl.startsWith("http://") || lowUrl.startsWith("https://")) { "Only http/https downloads allowed" }
        val rawName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .replace("..", "_")
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trimStart('.', ' ')
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val uniqueFile = uniqueFileIn(downloadDir(), rawName)
        val item = DownloadItem(
            id = UUID.randomUUID().toString(),
            url = url,
            fileName = uniqueFile.name,
            filePath = uniqueFile.absolutePath,
            mimeType = mimeType?.takeIf { it.isNotBlank() } ?: guessMime(uniqueFile.name),
            status = DownloadStatus.DOWNLOADING
        )
        synchronized(items) { items.add(0, item) }
        save()
        notifyUi()
        startCall(item, userAgent)
        return item
    }

    fun retry(item: DownloadItem, userAgent: String) {
        item.bytesRead = 0L
        item.totalBytes = -1L
        item.speedBps = 0L
        item.error = ""
        item.status = DownloadStatus.DOWNLOADING
        save()
        notifyUi()
        startCall(item, userAgent)
    }

    fun cancel(item: DownloadItem) {
        activeCalls.remove(item.id)?.cancel()
        item.status = DownloadStatus.CANCELLED
        item.speedBps = 0L
        save()
        notifyUi()
    }

    fun delete(item: DownloadItem) {
        activeCalls.remove(item.id)?.cancel()
        try {
            File(item.filePath).delete()
        } catch (_: Exception) {
        }
        synchronized(items) { items.removeAll { it.id == item.id } }
        save()
        notifyUi()
    }

    fun clearCompleted() {
        synchronized(items) {
            items.removeAll { it.status != DownloadStatus.DOWNLOADING }
        }
        save()
        notifyUi()
    }

    fun openFile(item: DownloadItem): String? {
        val f = File(item.filePath)
        if (!f.exists() || f.length() == 0L) return "File no longer exists on storage"
        return try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, item.mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            null
        } catch (e: Exception) {
            "No app found to open ${item.fileName}"
        }
    }

    private fun startCall(item: DownloadItem, userAgent: String) {
        exec.execute {
            val file = File(item.filePath)
            try {
                val reqBuilder = Request.Builder()
                    .url(item.url)
                    .header("User-Agent", userAgent)
                CookieManager.getInstance().getCookie(item.url)?.let {
                    if (it.isNotBlank()) reqBuilder.header("Cookie", it)
                }
                val call = client.newCall(reqBuilder.build())
                activeCalls[item.id] = call
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty response")
                    item.totalBytes = body.contentLength()
                    body.byteStream().use { inp ->
                        FileOutputStream(file).use { out ->
                            val buf = ByteArray(16 * 1024)
                            var total = 0L
                            var lastNotify = System.currentTimeMillis()
                            var lastBytes = 0L
                            while (true) {
                                val read = inp.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                                total += read
                                item.bytesRead = total
                                val now = System.currentTimeMillis()
                                val dt = now - lastNotify
                                if (dt >= 350L) {
                                    item.speedBps = ((total - lastBytes) * 1000L) / dt.coerceAtLeast(1L)
                                    lastNotify = now
                                    lastBytes = total
                                    notifyUi()
                                }
                            }
                            out.flush()
                        }
                    }
                    item.status = DownloadStatus.COMPLETED
                    item.speedBps = 0L
                    if (item.totalBytes <= 0L) item.totalBytes = item.bytesRead
                }
            } catch (e: Exception) {
                if (item.status != DownloadStatus.CANCELLED) {
                    item.status = DownloadStatus.FAILED
                    item.error = e.message ?: "Download failed"
                    item.speedBps = 0L
                }
            } finally {
                activeCalls.remove(item.id)
                save()
                notifyUi()
            }
        }
    }

    private fun uniqueFileIn(dir: File, name: String): File {
        var f = File(dir, name)
        if (!f.exists()) return f
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (f.exists() && n < 200) {
            f = File(dir, "$base ($n)$ext")
            n++
        }
        return f
    }

    private fun guessMime(name: String): String {
        val low = name.lowercase()
        return when {
            low.endsWith(".apk") -> "application/vnd.android.package-archive"
            low.endsWith(".mp4") || low.endsWith(".mkv") || low.endsWith(".webm") -> "video/*"
            low.endsWith(".mp3") || low.endsWith(".m4a") || low.endsWith(".ogg") -> "audio/*"
            low.endsWith(".pdf") -> "application/pdf"
            low.endsWith(".zip") -> "application/zip"
            low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg") || low.endsWith(".webp") -> "image/*"
            else -> "*/*"
        }
    }

    private fun notifyUi() {
        main.post { onUpdate() }
    }

    private fun save() {
        val arr = JSONArray()
        synchronized(items) {
            items.take(60).forEach { it ->
                arr.put(
                    JSONObject()
                        .put("id", it.id)
                        .put("url", it.url)
                        .put("name", it.fileName)
                        .put("path", it.filePath)
                        .put("mime", it.mimeType)
                        .put("read", it.bytesRead)
                        .put("total", it.totalBytes)
                        .put("status", it.status.name)
                        .put("err", it.error)
                        .put("ts", it.createdAt)
                )
            }
        }
        prefs.edit().putString("items", arr.toString()).apply()
    }

    private fun load() {
        val raw = prefs.getString("items", null) ?: return
        try {
            val arr = JSONArray(raw)
            synchronized(items) {
                items.clear()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val st = try {
                        val parsed = DownloadStatus.valueOf(o.optString("status", "FAILED"))
                        if (parsed == DownloadStatus.DOWNLOADING) DownloadStatus.FAILED else parsed
                    } catch (_: Exception) {
                        DownloadStatus.FAILED
                    }
                    items.add(
                        DownloadItem(
                            id = o.getString("id"),
                            url = o.getString("url"),
                            fileName = o.getString("name"),
                            filePath = o.getString("path"),
                            mimeType = o.optString("mime", "*/*"),
                            bytesRead = o.optLong("read", 0L),
                            totalBytes = o.optLong("total", -1L),
                            status = st,
                            error = o.optString("err", ""),
                            createdAt = o.optLong("ts", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        activeCalls.values.forEach { it.cancel() }
        exec.shutdownNow()
    }
}
