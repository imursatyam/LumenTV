package tv.lumen.browser

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale

private fun applyFocusScale(v: View) {
    v.onFocusChangeListener = View.OnFocusChangeListener { view, focused ->
        view.animate()
            .scaleX(if (focused) 1.045f else 1f)
            .scaleY(if (focused) 1.045f else 1f)
            .setDuration(130)
            .start()
        view.elevation = if (focused) 10f else 0f
    }
}

class BookmarksAdapter(
    private val items: List<Bookmark>,
    private val favicons: FaviconCache,
    private val onClick: (Bookmark) -> Unit,
    private val onLongClick: (Int) -> Unit
) : RecyclerView.Adapter<BookmarksAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.bmIcon)
        val title: TextView = v.findViewById(R.id.bmTitle)
        val host: TextView = v.findViewById(R.id.bmHost)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_bookmark, parent, false)
        applyFocusScale(v)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.title.text = item.name
        h.host.text = Uri.parse(item.url).host?.removePrefix("www.") ?: item.url
        favicons.load(item.url, h.icon)
        h.itemView.setOnClickListener { onClick(item) }
        h.itemView.setOnLongClickListener {
            onLongClick(h.bindingAdapterPosition.takeIf { it >= 0 } ?: pos)
            true
        }
    }

    override fun getItemCount(): Int = items.size
}

class TabsAdapter(
    private val entriesProvider: () -> List<Pair<Int, TabItem>>,
    private val activeIndexProvider: () -> Int,
    private val totalTabCountProvider: () -> Int,
    private val favicons: FaviconCache,
    private val onOpen: (Int) -> Unit,
    private val onClose: (Int) -> Unit
) : RecyclerView.Adapter<TabsAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.tabIcon)
        val badge: TextView = v.findViewById(R.id.tabBadge)
        val preview: ImageView = v.findViewById(R.id.tabPreview)
        val previewEmpty: TextView = v.findViewById(R.id.tabPreviewEmpty)
        val title: TextView = v.findViewById(R.id.tabTitle)
        val url: TextView = v.findViewById(R.id.tabUrl)
        val openArea: View = v.findViewById(R.id.tabOpenArea)
        val closeBtn: Button = v.findViewById(R.id.tabClose)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_tab, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val list = entriesProvider()
        if (pos !in list.indices) return
        val (realIndex, item) = list[pos]
        val isActive = realIndex == activeIndexProvider()
        val ctx = h.itemView.context
        h.title.text = item.title.ifBlank { if (item.incognito) "Private Tab" else "Home" }
        h.url.text = if (item.url.isBlank()) "New Tab" else (Uri.parse(item.url).host?.removePrefix("www.") ?: item.url)
        val bmp = item.preview
        if (bmp != null && !bmp.isRecycled) {
            h.preview.setImageBitmap(bmp)
            h.preview.visibility = View.VISIBLE
            h.previewEmpty.visibility = View.GONE
        } else {
            h.preview.setImageDrawable(null)
            h.preview.visibility = View.GONE
            h.previewEmpty.visibility = View.VISIBLE
            h.previewEmpty.text = when {
                item.incognito -> "PRIVATE TAB"
                item.url.isBlank() -> "NEW TAB"
                else -> (Uri.parse(item.url).host?.removePrefix("www.") ?: "PAGE").uppercase(Locale.US)
            }
        }
        h.badge.text = when {
            item.incognito && isActive -> "PRIVATE • ACTIVE"
            item.incognito -> "PRIVATE"
            isActive -> "ACTIVE"
            else -> "TAB ${pos + 1}"
        }
        h.badge.setTextColor(
            androidx.core.content.ContextCompat.getColor(
                ctx,
                when {
                    item.incognito -> R.color.incognito
                    isActive -> R.color.accent
                    else -> R.color.mute
                }
            )
        )
        if (item.incognito) h.icon.setImageResource(R.drawable.ic_incognito)
        else favicons.load(item.url, h.icon)
        h.openArea.setOnClickListener {
            onOpen(realIndex)
        }
        val canClose = totalTabCountProvider() > 1
        h.closeBtn.visibility = if (canClose) View.VISIBLE else View.INVISIBLE
        h.closeBtn.isFocusable = canClose
        h.closeBtn.setOnClickListener {
            onClose(realIndex)
        }
    }

    override fun getItemCount(): Int = entriesProvider().size
}

class DownloadsAdapter(
    private val items: () -> List<DownloadItem>,
    private val onOpen: (DownloadItem) -> Unit,
    private val onCancel: (DownloadItem) -> Unit,
    private val onRetry: (DownloadItem) -> Unit,
    private val onDelete: (DownloadItem) -> Unit
) : RecyclerView.Adapter<DownloadsAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.dlName)
        val meta: TextView = v.findViewById(R.id.dlMeta)
        val progress: ProgressBar = v.findViewById(R.id.dlProgress)
        val primary: Button = v.findViewById(R.id.dlPrimary)
        val delete: Button = v.findViewById(R.id.dlDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_download, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items()[pos]
        h.name.text = item.fileName
        val readMb = formatBytes(item.bytesRead)
        val totalMb = if (item.totalBytes > 0L) formatBytes(item.totalBytes) else "?"
        val pct = if (item.totalBytes > 0L) ((item.bytesRead * 100L) / item.totalBytes).toInt().coerceIn(0, 100) else 0
        when (item.status) {
            DownloadStatus.DOWNLOADING -> {
                val speed = if (item.speedBps > 0L) " • ${formatBytes(item.speedBps)}/s" else ""
                h.meta.text = "Downloading $readMb / $totalMb$speed"
                h.progress.visibility = View.VISIBLE
                h.progress.isIndeterminate = item.totalBytes <= 0L
                h.progress.progress = pct
                h.primary.text = "Cancel"
                h.primary.setOnClickListener { onCancel(item) }
            }
            DownloadStatus.COMPLETED -> {
                h.meta.text = "Completed • $readMb • ${Uri.parse(item.url).host ?: ""}"
                h.progress.visibility = View.GONE
                h.primary.text = "Open"
                h.primary.setOnClickListener { onOpen(item) }
            }
            DownloadStatus.FAILED -> {
                h.meta.text = "Failed: ${item.error.ifBlank { "error" }}"
                h.progress.visibility = View.GONE
                h.primary.text = "Retry"
                h.primary.setOnClickListener { onRetry(item) }
            }
            DownloadStatus.CANCELLED -> {
                h.meta.text = "Cancelled • $readMb"
                h.progress.visibility = View.GONE
                h.primary.text = "Retry"
                h.primary.setOnClickListener { onRetry(item) }
            }
        }
        h.delete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items().size

    private fun formatBytes(b: Long): String {
        return when {
            b >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", b / (1024f * 1024f))
            b >= 1024L -> String.format(Locale.US, "%.0f KB", b / 1024f)
            else -> "$b B"
        }
    }
}

class HistoryAdapter(
    private val items: List<HistoryEntry>,
    private val favicons: FaviconCache,
    private val onOpen: (HistoryEntry) -> Unit,
    private val onDelete: (HistoryEntry) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.histIcon)
        val title: TextView = v.findViewById(R.id.histTitle)
        val meta: TextView = v.findViewById(R.id.histMeta)
        val openArea: View = v.findViewById(R.id.histOpen)
        val delBtn: Button = v.findViewById(R.id.histDel)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.title.text = item.title
        h.meta.text = "${item.time}  •  ${Uri.parse(item.url).host?.removePrefix("www.") ?: item.url}"
        favicons.load(item.url, h.icon)
        h.openArea.setOnClickListener { onOpen(item) }
        h.delBtn.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size
}
