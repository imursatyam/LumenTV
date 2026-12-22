package tv.lumen.browser

data class Bookmark(val name: String, val url: String)

data class TabItem(
    var title: String,
    var url: String,
    val incognito: Boolean = false,
    var preview: android.graphics.Bitmap? = null
)

data class HistoryEntry(
    val title: String,
    val url: String,
    val time: String
)

enum class DownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadItem(
    val id: String,
    val url: String,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    @Volatile var bytesRead: Long = 0L,
    @Volatile var totalBytes: Long = -1L,
    @Volatile var speedBps: Long = 0L,
    @Volatile var status: DownloadStatus = DownloadStatus.DOWNLOADING,
    @Volatile var error: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class SearchEnginePreset(
    val name: String,
    val queryPrefix: String
)
