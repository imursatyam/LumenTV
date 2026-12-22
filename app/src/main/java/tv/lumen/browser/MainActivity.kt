package tv.lumen.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : Activity() {
    data class Bookmark(val name: String, val url: String, val color: String)
    data class TabItem(var title: String, var url: String)
    data class HistoryEntry(val title: String, val url: String, val time: String)

    companion object {
        const val MAX_TABS = 6
        const val MAX_HISTORY = 80
        const val AUTO_UPDATE_MS = 7L * 24 * 60 * 60 * 1000

        val DNS = listOf(
            "Automatic" to "",
            "Off" to "off",
            "AdGuard (blocks ads)" to "dns.adguard-dns.com",
            "Cloudflare" to "one.one.one.one",
            "Google" to "dns.google",
            "Quad9 (blocks malware)" to "dns.quad9.net",
            "Custom" to "custom"
        )
        val DEFAULT_SITES = listOf(
            Bookmark("YouTube", "https://www.youtube.com", "#B8253E"),
            Bookmark("Twitch", "https://www.twitch.tv", "#6344D4"),
            Bookmark("Wikipedia", "https://en.wikipedia.org", "#2E4368"),
            Bookmark("Reddit", "https://www.reddit.com", "#D45C1C"),
            Bookmark("Hacker News", "https://news.ycombinator.com", "#C97E1A"),
            Bookmark("Weather", "https://wttr.in", "#1A7FA3"),
            Bookmark("Archive", "https://archive.org", "#237C5B"),
            Bookmark("DuckDuckGo", "https://duckduckgo.com", "#C94A29")
        )
        val TILE_COLORS = listOf(
            "#B8253E", "#6344D4", "#2E4368", "#D45C1C",
            "#C97E1A", "#1A7FA3", "#237C5B", "#C94A29"
        )
        val LISTS = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt",
            "https://easylist.to/easylist/easylist.txt",
            "https://easylist.to/easylist/easyprivacy.txt",
            "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext"
        )
        val SEARCH_ENGINES = setOf(
            "duckduckgo.com", "google.com", "bing.com", "brave.com", "startpage.com",
            "ecosia.org", "yahoo.com", "yandex.com", "kagi.com", "qwant.com"
        )
        val BUILTIN = (
            "doubleclick.net googlesyndication.com googleadservices.com adservice.google.com " +
                "pagead2.googlesyndication.com google-analytics.com adnxs.com taboola.com outbrain.com criteo.com " +
                "criteo.net pubmatic.com rubiconproject.com openx.net amazon-adsystem.com moatads.com " +
                "scorecardresearch.com quantserve.com adsrvr.org casalemedia.com smartadserver.com 2mdn.net " +
                "advertising.com yieldmo.com mgid.com revcontent.com popads.net popcash.net popmyads.com " +
                "propellerads.com adsterra.com exoclick.com juicyads.com zedo.com adform.net bidswitch.net " +
                "contextweb.com lijit.com sharethrough.com teads.tv imasdk.googleapis.com ads.yahoo.com " +
                "adcolony.com applovin.com unityads.unity3d.com ads.twitter.com analytics.twitter.com " +
                "hotjar.com mixpanel.com segment.io fullstory.com hilltopads.net clickadu.com monetag.com " +
                "galaksion.com richads.com evadav.com pushground.com rollerads.com bidvertiser.com " +
                "infolinks.com yllix.com plugrush.com admaven.com ad-maven.com onclickads.net onclickalgo.com " +
                "highperformanceformat.com effectivegatecpm.com profitablegatecpm.com topcreativeformat.com " +
                "trafficjunky.com trafficjunky.net trafficfactory.biz ero-advertising.com adspyglass.com " +
                "realsrv.com magsrv.com acscdn.com clksite.com alwingulla.com a-ads.com coinzilla.com " +
                "syndication.realsrv.com syndication.exoclick.com syndication.exdynsrv.com exdynsrv.com " +
                "a.exosrv.com main.exosrv.com ads.exosrv.com go.oclasrv.com oclasrv.com " +
                "t.co-ad.com popunder.net adskeeper.com adskeeper.co.uk bidgear.com adcash.com " +
                "onclckmn.com onclckbnr.com onclckvd.com onclckinpg.com pemsrv.com tsyndicate.com " +
                "juicyads.io mybestmv.com d1v5ir2lpwr8os.cloudfront.net"
            ).split(" ").toSet()

        const val GUARD_JS =
            "(function(){if(window.__lg)return;window.__lg=1;" +
                "function unwrap(h){if(!h)return '';try{var u=new URL(h,location.href);var keys=['uddg','url','target','dest','redirect','goto','q','r'];" +
                "for(var i=0;i<keys.length;i++){var v=u.searchParams.get(keys[i]);if(v&&(v.indexOf('http://')===0||v.indexOf('https://')===0))return v;}" +
                "return u.href;}catch(e){return h;}}" +
                "function f(e){var a=null;try{a=e.target&&e.target.closest?e.target.closest('a[href]'):null;}catch(x){}" +
                "var href=a?unwrap(a.href):'';try{LumenGuard.tap(href,e.isTrusted?1:0);}catch(x){}}" +
                "document.addEventListener('click',f,true);" +
                "document.addEventListener('touchstart',f,true);" +
                "document.addEventListener('mousedown',f,true);" +
                "window.open=function(u){if(!u||u==='about:blank')return null;" +
                "try{var t=unwrap(String(u));var ok=LumenGuard.allowOpen(t);if(ok){location.href=t;}}catch(x){}return null;};" +
                "function killOverlays(){try{var vw=window.innerWidth||1280,vh=window.innerHeight||720;" +
                "var els=document.querySelectorAll('div,a,section,span,aside');" +
                "for(var i=0;i<els.length;i++){var el=els[i];" +
                "if(el.tagName==='HTML'||el.tagName==='BODY'||el.__lOk)continue;" +
                "var st=getComputedStyle(el);if(st.position!=='fixed'&&st.position!=='absolute')continue;" +
                "var z=parseInt(st.zIndex,10)||0;if(z<50)continue;" +
                "var r=el.getBoundingClientRect();if(r.width<vw*0.6||r.height<vh*0.55)continue;" +
                "var op=parseFloat(st.opacity);var bg=st.backgroundColor||'';" +
                "var trans=(bg==='transparent'||(bg.indexOf('rgba(')===0&&bg.endsWith(', 0)')));" +
                "var hasMedia=el.querySelector('video,input,textarea,form');" +
                "if(hasMedia){el.__lOk=1;continue;}" +
                "var txt=(el.innerText||'').trim();" +
                "if((!isNaN(op)&&op<0.08)||(trans&&txt.length<4)){" +
                "el.style.setProperty('pointer-events','none','important');" +
                "el.style.setProperty('display','none','important');}}}" +
                "catch(x){}}" +
                "function injectAntiSkin(){try{if(document.getElementById('lumen-ov'))return;" +
                "var s=document.createElement('style');s.id='lumen-ov';" +
                "s.textContent='[id*=\"popunder\"],[class*=\"popunder\"],a[target=\"_blank\"][style*=\"position: fixed\"],a[target=\"_blank\"][style*=\"position:fixed\"]{display:none!important;pointer-events:none!important}';" +
                "(document.head||document.documentElement).appendChild(s);}catch(x){}}" +
                "injectAntiSkin();killOverlays();" +
                "setTimeout(killOverlays,600);setTimeout(killOverlays,1800);setTimeout(killOverlays,3500);" +
                "try{var moT=0;var mo=new MutationObserver(function(){if(moT)return;moT=setTimeout(function(){moT=0;killOverlays();},400);});" +
                "if(document.documentElement)mo.observe(document.documentElement,{childList:true,subtree:true});}catch(x){}" +
                "})();"

        const val UA_DESKTOP =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        const val UA_MOBILE =
            "Mozilla/5.0 (Linux; Android 13; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val DNS_HOST_REGEX =
            Regex("^(?=.{1,253}\$)(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}\$")
    }

    private lateinit var root: FrameLayout
    private lateinit var mainContainer: LinearLayout
    private lateinit var web: WebView
    private lateinit var home: View
    private lateinit var panel: View
    private lateinit var panelScrim: View
    private lateinit var cursor: View
    private lateinit var urlBar: EditText
    private lateinit var backBtn: ImageButton
    private lateinit var forwardBtn: ImageButton
    private lateinit var reloadBtn: ImageButton
    private lateinit var tabsBtn: Button
    private lateinit var shield: Button
    private lateinit var findBar: View
    private lateinit var findInput: EditText
    private lateinit var findCount: TextView
    private lateinit var swAds: Switch
    private lateinit var swSite: Switch
    private lateinit var swCos: Switch
    private lateinit var swGuard: Switch
    private lateinit var swDesktop: Switch
    private lateinit var stats: TextView
    private lateinit var storageInfo: TextView
    private lateinit var chip: TextView
    private lateinit var clockText: TextView
    private lateinit var dateText: TextView
    private lateinit var dnsState: TextView
    private lateinit var custom: EditText
    private lateinit var grant: TextView
    private lateinit var progress: ProgressBar
    private lateinit var zoomLabel: TextView
    private lateinit var tilesGrid: GridLayout

    private val prefs by lazy { getSharedPreferences("lumen", Context.MODE_PRIVATE) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private var uiRefreshPending = false
    private var clockTicking = false
    private var isLoading = false

    @Volatile private var engine = FilterEngine()
    @Volatile private var pageHost = ""
    private val blockedPage = AtomicInteger(0)
    private val totalBlocked = AtomicInteger(0)
    @Volatile private var lastTapHref = ""
    @Volatile private var lastTapTime = 0L
    @Volatile private var userNavUntil = 0L

    private val allowedSites = HashSet<String>()
    private val pausedSites = HashSet<String>()
    private val bookmarks = ArrayList<Bookmark>()
    private val tabs = ArrayList<TabItem>()
    private val history = ArrayList<HistoryEntry>()
    private var activeTab = 0

    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var cx = 480f
    private var cy = 270f
    private var selectedDns = 0
    private var zoomPercent = 100
    private var dialogOpen = false

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClockAndGreeting()
            if (clockTicking) mainHandler.postDelayed(this, 30_000L)
        }
    }

    private val shieldRefreshRunnable = Runnable {
        uiRefreshPending = false
        updateShield()
    }

    private fun dp(i: Int) = (i * resources.displayMetrics.density).toInt()
    private fun adsOn() = prefs.getBoolean("ads", true)
    private fun desktopMode() = prefs.getBoolean("desktop", true)
    private fun activeUa() = if (desktopMode()) UA_DESKTOP else UA_MOBILE
    private fun isCurrentSitePaused(): Boolean {
        val reg = FilterEngine.regDomain(pageHost)
        return reg.isNotEmpty() && pausedSites.contains(reg)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)

        root = findViewById(R.id.root)
        mainContainer = findViewById(R.id.mainContainer)
        web = findViewById(R.id.web)
        home = findViewById(R.id.home)
        panel = findViewById(R.id.panel)
        panelScrim = findViewById(R.id.panelScrim)
        cursor = findViewById(R.id.cursor)
        urlBar = findViewById(R.id.url)
        backBtn = findViewById(R.id.back)
        forwardBtn = findViewById(R.id.forward)
        reloadBtn = findViewById(R.id.reload)
        tabsBtn = findViewById(R.id.tabsBtn)
        shield = findViewById(R.id.shield)
        findBar = findViewById(R.id.findBar)
        findInput = findViewById(R.id.findInput)
        findCount = findViewById(R.id.findCount)
        swAds = findViewById(R.id.swAds)
        swSite = findViewById(R.id.swSite)
        swCos = findViewById(R.id.swCos)
        swGuard = findViewById(R.id.swGuard)
        swDesktop = findViewById(R.id.swDesktop)
        stats = findViewById(R.id.stats)
        storageInfo = findViewById(R.id.storageInfo)
        chip = findViewById(R.id.chip)
        clockText = findViewById(R.id.clock)
        dateText = findViewById(R.id.dateText)
        dnsState = findViewById(R.id.dnsState)
        custom = findViewById(R.id.custom)
        grant = findViewById(R.id.grant)
        progress = findViewById(R.id.progress)
        zoomLabel = findViewById(R.id.zoomLabel)
        tilesGrid = findViewById(R.id.tiles)

        totalBlocked.set(prefs.getInt("total", 0))
        zoomPercent = prefs.getInt("zoom", 100).coerceIn(70, 180)
        prefs.getStringSet("pausedSites", emptySet())?.let { pausedSites.addAll(it) }
        tabs.add(TabItem("Home", ""))
        loadBookmarks()
        loadHistory()
        cleanupTempFiles()

        setupWebView()
        BUILTIN.forEach { engine.addHost(it) }
        buildHomeTiles()
        setupSettings()
        setupFindBar()
        setupBar()
        loadLists(false)
        updateClockAndGreeting()
        updateShield()
        updateNavButtons()
        updateTabsBadge()
        showHome()
    }

    private fun cleanupTempFiles() {
        Thread {
            try {
                filesDir.listFiles()?.forEach { f ->
                    if (f.name.endsWith(".tmp")) f.delete()
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = activeUa()
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = false
            allowContentAccess = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            textZoom = zoomPercent
        }
        web.addJavascriptInterface(Guard(), "LumenGuard")
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        // File download handler using Android's system DownloadManager
        web.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            confirmAndDownload(url, userAgent, contentDisposition, mimeType)
        }

        // Find-in-page match counter
        web.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            runOnUiThread {
                findCount.text = if (numberOfMatches == 0) "0/0" else "${activeMatchOrdinal + 1}/$numberOfMatches"
            }
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
                if (adsOn() && !isCurrentSitePaused() && !r.isForMainFrame) {
                    val host = r.url.host ?: ""
                    val accept = r.requestHeaders?.get("Accept") ?: r.requestHeaders?.get("accept")
                    if (engine.shouldBlock(r.url.toString(), host, pageHost, accept)) {
                        blockedPage.incrementAndGet()
                        totalBlocked.incrementAndGet()
                        scheduleShieldUpdate()
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                }
                return null
            }

            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url
                val sc = u.scheme ?: ""
                if (sc == "about" || sc == "data" || sc == "blob") return false
                if (sc != "http" && sc != "https") {
                    blockedNote(u, false)
                    return true
                }
                if (!r.isForMainFrame) return false
                return !navAllowed(u, r.hasGesture())
            }

            override fun onPageStarted(v: WebView, url: String?, f: Bitmap?) {
                isLoading = true
                pageHost = Uri.parse(url ?: "").host ?: ""
                blockedPage.set(0)
                v.evaluateJavascript(GUARD_JS, null)
                progress.visibility = View.VISIBLE
                reloadBtn.setImageResource(R.drawable.ic_stop)
                if (url != null) {
                    if (!urlBar.hasFocus()) urlBar.setText(url)
                    tabs.getOrNull(activeTab)?.url = url
                }
                updateShield()
                updateNavButtons()
            }

            override fun onPageFinished(v: WebView, url: String?) {
                isLoading = false
                progress.visibility = View.INVISIBLE
                reloadBtn.setImageResource(R.drawable.ic_reload)
                v.evaluateJavascript(GUARD_JS, null)
                if (adsOn() && !isCurrentSitePaused() && prefs.getBoolean("cos", true)) {
                    v.evaluateJavascript(engine.cosmeticJs(pageHost), null)
                }
                if (!url.isNullOrEmpty() && url.startsWith("http")) {
                    val title = (v.title ?: "").trim().ifEmpty { Uri.parse(url).host ?: url }
                    tabs.getOrNull(activeTab)?.let {
                        it.title = title.take(28)
                        it.url = url
                    }
                    recordHistory(title, url)
                }
                flushStats()
                updateShield()
                updateNavButtons()
            }

            override fun onReceivedSslError(v: WebView, handler: SslErrorHandler, error: SslError) {
                runOnUiThread {
                    if (isFinishing) {
                        handler.cancel()
                        return@runOnUiThread
                    }
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Security warning")
                        .setMessage("The certificate for ${Uri.parse(error.url ?: "").host ?: "this site"} is not trusted. Leave this page for safety?")
                        .setPositiveButton("Go back") { _, _ -> handler.cancel() }
                        .setNegativeButton("Proceed anyway") { _, _ -> handler.proceed() }
                        .setOnCancelListener { handler.cancel() }
                        .show()
                }
            }

            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                toast("Web page ran out of memory. Returning home.")
                try {
                    (v.parent as? ViewGroup)?.removeView(v)
                    v.destroy()
                } catch (_: Exception) {
                }
                showHome()
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(v: WebView, dialog: Boolean, gesture: Boolean, msg: Message): Boolean {
                val tmp = WebView(this@MainActivity)
                tmp.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(t: WebView, r: WebResourceRequest): Boolean {
                        val u = r.url
                        val sc = u.scheme ?: ""
                        if (sc == "http" || sc == "https") {
                            val host = u.host ?: ""
                            if (adsOn() && !isCurrentSitePaused() && engine.isBlockedHost(host)) {
                                blockedPage.incrementAndGet()
                                totalBlocked.incrementAndGet()
                                scheduleShieldUpdate()
                                blockedNote(u, true)
                            } else if (navAllowed(u, gesture)) {
                                web.loadUrl(u.toString())
                            }
                        } else {
                            blockedNote(u, false)
                        }
                        t.post { try { t.destroy() } catch (_: Exception) {} }
                        return true
                    }
                }
                tmp.postDelayed({ try { tmp.destroy() } catch (_: Exception) {} }, 4000)
                (msg.obj as WebView.WebViewTransport).webView = tmp
                msg.sendToTarget()
                return true
            }

            override fun onProgressChanged(v: WebView, p: Int) {
                progress.progress = p
                if (p >= 20) v.evaluateJavascript(GUARD_JS, null)
            }

            override fun onShowCustomView(v: View, cb: CustomViewCallback) {
                customView = v
                customCb = cb
                cursor.visibility = View.GONE
                root.addView(v, FrameLayout.LayoutParams(-1, -1))
            }

            override fun onHideCustomView() {
                customView?.let { root.removeView(it) }
                customView = null
                customCb?.onCustomViewHidden()
                customCb = null
                web.requestFocus()
            }
        }

        web.onFocusChangeListener = View.OnFocusChangeListener { _, f ->
            cursor.visibility = if (f && home.visibility != View.VISIBLE && customView == null && panel.visibility != View.VISIBLE) {
                View.VISIBLE
            } else {
                View.GONE
            }
        }
    }

    private fun confirmAndDownload(url: String, userAgent: String, contentDisposition: String, mimeType: String) {
        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val host = Uri.parse(url).host ?: "website"
        AlertDialog.Builder(this)
            .setTitle("Download file?")
            .setMessage("Save \"$fileName\" from $host to your Downloads folder?")
            .setPositiveButton("Download") { _, _ ->
                try {
                    val req = DownloadManager.Request(Uri.parse(url)).apply {
                        setTitle(fileName)
                        setDescription("Downloading via Prism TV")
                        setMimeType(mimeType)
                        addRequestHeader("User-Agent", userAgent)
                        CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                    }
                    val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    dm.enqueue(req)
                    toast("Downloading $fileName…")
                } catch (e: Exception) {
                    toast("Download failed: ${e.message}")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_MODERATE) {
            try {
                web.clearCache(false)
            } catch (_: Exception) {
            }
        }
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
        clockTicking = true
        mainHandler.removeCallbacks(clockRunnable)
        mainHandler.post(clockRunnable)
    }

    override fun onPause() {
        clockTicking = false
        mainHandler.removeCallbacks(clockRunnable)
        mainHandler.removeCallbacks(shieldRefreshRunnable)
        flushStats()
        web.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        try {
            web.stopLoading()
            web.destroy()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun flushStats() {
        prefs.edit().putInt("total", totalBlocked.get()).apply()
    }

    private fun scheduleShieldUpdate() {
        if (uiRefreshPending) return
        uiRefreshPending = true
        mainHandler.postDelayed(shieldRefreshRunnable, 350L)
    }

    // ---------- Filter lists ----------
    private fun loadLists(forceDownload: Boolean) {
        Thread {
            try {
                val lastTs = prefs.getLong("listsUpdatedTs", 0L)
                val stale = System.currentTimeMillis() - lastTs > AUTO_UPDATE_MS
                var ok = 0
                var downloaded = 0
                LISTS.forEachIndexed { i, u ->
                    val target = File(filesDir, "list$i.txt")
                    if (forceDownload || !target.exists() || target.length() == 0L || stale) {
                        downloaded++
                        val tmp = File(filesDir, "list$i.tmp")
                        try {
                            val c = (URL(u).openConnection() as HttpURLConnection).apply {
                                connectTimeout = 15_000
                                readTimeout = 60_000
                                instanceFollowRedirects = true
                                setRequestProperty("User-Agent", UA_DESKTOP)
                            }
                            if (c.responseCode in 200..299) {
                                c.inputStream.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                                if (tmp.length() > 0L) {
                                    if (target.exists()) target.delete()
                                    tmp.renameTo(target)
                                    ok++
                                } else {
                                    tmp.delete()
                                }
                            } else {
                                tmp.delete()
                            }
                            c.disconnect()
                        } catch (_: Exception) {
                            tmp.delete()
                        }
                    }
                }
                if (ok > 0) {
                    val nowStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
                    prefs.edit()
                        .putString("listsUpdated", nowStr)
                        .putLong("listsUpdatedTs", System.currentTimeMillis())
                        .putInt("listsOk", ok)
                        .apply()
                }
                val e = FilterEngine()
                BUILTIN.forEach { e.addHost(it) }
                LISTS.indices.forEach { i ->
                    val f = File(filesDir, "list$i.txt")
                    if (f.exists() && f.length() > 0L) {
                        f.bufferedReader().useLines { ls -> ls.forEach { e.addLine(it) } }
                    }
                }
                e.finish()
                engine = e
                runOnUiThread {
                    updateShield()
                    if (forceDownload) {
                        toast(
                            if (ok == 0) "Update failed. Check your connection."
                            else "Updated $ok of ${LISTS.size} lists (${e.count()} rules)"
                        )
                    } else if (downloaded > 0 && ok == 0) {
                        toast("Using built-in shield (filter download unavailable).")
                    }
                }
            } catch (ex: Exception) {
                runOnUiThread { if (forceDownload) toast("Update failed: ${ex.message}") }
            }
        }.start()
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var sum = 0L
        dir.listFiles()?.forEach { f ->
            sum += if (f.isDirectory) dirSize(f) else f.length()
        }
        return sum
    }

    private fun refreshStorageInfo() {
        Thread {
            val cacheBytes = dirSize(cacheDir)
            val listBytes = dirSize(filesDir)
            val fmt = { b: Long -> String.format(Locale.US, "%.1f MB", b / (1024f * 1024f)) }
            runOnUiThread {
                storageInfo.text = "Cache: ${fmt(cacheBytes)}  •  Filter lists: ${fmt(listBytes)}"
            }
        }.start()
    }

    private fun updateShield() {
        val active = adsOn() && !isCurrentSitePaused()
        val count = blockedPage.get()
        shield.text = when {
            !adsOn() -> "Shield off"
            isCurrentSitePaused() -> "Paused"
            else -> "Shield · $count"
        }
        shield.setBackgroundResource(if (active) R.drawable.shield_on_bg else R.drawable.shield_off_bg)
        shield.setTextColor(getColor(if (active) R.color.good else R.color.warn))

        val updated = prefs.getString("listsUpdated", "Built-in only")
        val redir = prefs.getInt("redir", 0)
        stats.text = "${engine.count()} rules loaded · ${totalBlocked.get()} blocked · $redir popups stopped\n" +
            "Last list update: $updated\n" +
            "Lists: uBlock, EasyList, EasyPrivacy, Peter Lowe"

        val shieldSummary = if (adsOn()) "Shield On" else "Shield Off"
        chip.text = "$shieldSummary  •  ${engine.count()} rules  •  DNS: ${currentDns()}"
    }

    private fun updateNavButtons() {
        val onWeb = home.visibility != View.VISIBLE
        backBtn.alpha = if (onWeb && web.canGoBack()) 1f else 0.45f
        forwardBtn.alpha = if (onWeb && web.canGoForward()) 1f else 0.45f
    }

    private fun updateTabsBadge() {
        tabsBtn.text = tabs.size.toString()
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    // ---------- Tabs ----------
    private fun showTabsDialog() {
        if (panel.visibility == View.VISIBLE) closePanel()
        val labels = tabs.mapIndexed { i, t ->
            val mark = if (i == activeTab) "● " else "○ "
            val label = t.title.ifEmpty { "Home" }
            "$mark$label"
        }.toMutableList()
        val canAdd = tabs.size < MAX_TABS
        if (canAdd) labels.add("+  New Tab")
        AlertDialog.Builder(this)
            .setTitle("Tabs (${tabs.size}/$MAX_TABS)")
            .setItems(labels.toTypedArray()) { _, idx ->
                if (canAdd && idx == tabs.size) {
                    tabs.add(TabItem("Home", ""))
                    activeTab = tabs.lastIndex
                    updateTabsBadge()
                    showHome()
                } else {
                    activeTab = idx
                    val target = tabs[idx]
                    updateTabsBadge()
                    if (target.url.isEmpty()) showHome() else load(target.url)
                }
            }
            .setNeutralButton(if (tabs.size > 1) "Close Current" else null) { _, _ ->
                if (tabs.size > 1) {
                    tabs.removeAt(activeTab)
                    activeTab = activeTab.coerceAtMost(tabs.lastIndex)
                    updateTabsBadge()
                    val target = tabs[activeTab]
                    if (target.url.isEmpty()) showHome() else load(target.url)
                }
            }
            .setNegativeButton("Done", null)
            .show()
    }

    // ---------- History ----------
    private fun loadHistory() {
        history.clear()
        val raw = prefs.getString("history", null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                history.add(HistoryEntry(o.getString("t"), o.getString("u"), o.optString("d", "")))
            }
        } catch (_: Exception) {
            history.clear()
        }
    }

    private fun saveHistory() {
        val arr = JSONArray()
        history.forEach { h -> arr.put(JSONObject().put("t", h.title).put("u", h.url).put("d", h.time)) }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun recordHistory(title: String, url: String) {
        if (history.firstOrNull()?.url == url) return
        val now = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
        history.add(0, HistoryEntry(title.take(40), url, now))
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        saveHistory()
    }

    private fun showHistoryDialog() {
        if (panel.visibility == View.VISIBLE) closePanel()
        if (history.isEmpty()) {
            toast("No browsing history yet")
            return
        }
        val items = history.map { "${it.title}\n${it.time}  •  ${Uri.parse(it.url).host ?: it.url}" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("History (${history.size})")
            .setItems(items) { _, idx -> load(history[idx].url) }
            .setNeutralButton("Clear History") { _, _ ->
                history.clear()
                saveHistory()
                web.clearHistory()
                toast("History cleared")
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // ---------- Find in Page ----------
    private fun setupFindBar() {
        findInput.setOnEditorActionListener { v, a, _ ->
            if (a == EditorInfo.IME_ACTION_SEARCH || a == EditorInfo.IME_NULL) {
                val q = v.text.toString()
                if (q.isNotEmpty()) web.findAllAsync(q)
                true
            } else {
                false
            }
        }
        findViewById<Button>(R.id.findPrev).setOnClickListener { web.findNext(false) }
        findViewById<Button>(R.id.findNext).setOnClickListener { web.findNext(true) }
        findViewById<Button>(R.id.findClose).setOnClickListener { closeFindBar() }
    }

    private fun openFindBar() {
        if (home.visibility == View.VISIBLE) {
            toast("Open a web page first to search text")
            return
        }
        if (panel.visibility == View.VISIBLE) closePanel()
        findBar.visibility = View.VISIBLE
        findCount.text = "0/0"
        findInput.requestFocus()
    }

    private fun closeFindBar() {
        findBar.visibility = View.GONE
        web.clearMatches()
        findInput.setText("")
        findCount.text = "0/0"
        web.requestFocus()
    }

    // ---------- Redirect / popup guard ----------
    inner class Guard {
        @JavascriptInterface
        fun tap(href: String, trusted: Int) {
            if (trusted == 1) {
                lastTapHref = href
                lastTapTime = SystemClock.uptimeMillis()
                val pageReg = FilterEngine.regDomain(pageHost)
                if (pageReg in SEARCH_ENGINES && href.isNotEmpty()) {
                    val h = Uri.parse(href).host ?: ""
                    if (h.isNotEmpty() && (!adsOn() || !engine.isBlockedHost(h))) {
                        userNavUntil = lastTapTime + 6000
                    }
                }
            }
        }

        @JavascriptInterface
        fun allowOpen(url: String): Boolean {
            return try {
                val u = Uri.parse(url)
                val sc = u.scheme ?: ""
                if (sc != "http" && sc != "https") {
                    blockedNote(u, false)
                    false
                } else {
                    navAllowed(u, true)
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun unwrapRedirect(u: Uri): Uri {
        return try {
            for (k in listOf("uddg", "url", "target", "dest", "redirect", "goto")) {
                val v = u.getQueryParameter(k)
                if (!v.isNullOrEmpty() && (v.startsWith("http://") || v.startsWith("https://"))) {
                    return Uri.parse(v)
                }
            }
            u
        } catch (_: Exception) {
            u
        }
    }

    private fun navAllowed(rawUri: Uri, gesture: Boolean): Boolean {
        val u = unwrapRedirect(rawUri)
        val host = u.host ?: return false
        val targetReg = FilterEngine.regDomain(host)
        val pageReg = FilterEngine.regDomain(pageHost)

        // 1. Always block known ad / popunder / redirect networks
        if (adsOn() && !isCurrentSitePaused() && targetReg != pageReg && engine.isBlockedHost(host)) {
            blockedPage.incrementAndGet()
            totalBlocked.incrementAndGet()
            scheduleShieldUpdate()
            blockedNote(u, true)
            return false
        }

        if (!prefs.getBoolean("guard", true)) return true

        val now = SystemClock.uptimeMillis()

        // 2. Always allow same-site navigation, explicitly allowed sites, or active user nav window
        if (now < userNavUntil || pageReg.isEmpty() || targetReg == pageReg || allowedSites.contains(targetReg)) {
            return true
        }

        val recent = now - lastTapTime < 3500

        // 3. On search engines, clicking a search result always opens the destination site
        if (pageReg in SEARCH_ENGINES && (recent || gesture)) {
            userNavUntil = now + 6000
            return true
        }

        // 4. Matching <a href> click
        val unwrappedTap = if (lastTapHref.isEmpty()) null else unwrapRedirect(Uri.parse(lastTapHref))
        val linkHost = unwrappedTap?.host ?: ""
        if (recent && linkHost.isNotEmpty() && FilterEngine.regDomain(linkHost) == targetReg) {
            userNavUntil = now + 6000
            return true
        }

        // 5. Suspicious click leading to an unrelated unknown site
        if (recent && gesture) {
            askUser(u)
            return false
        }

        // 6. Unrequested background auto-redirect
        blockedNote(u, false)
        return false
    }

    private fun blockedNote(u: Uri, isAd: Boolean) {
        prefs.edit().putInt("redir", prefs.getInt("redir", 0) + 1).apply()
        val label = if (isAd) "Blocked ad redirect to " else "Blocked redirect to "
        runOnUiThread { toast(label + (u.host ?: u.scheme)) }
    }

    private fun askUser(u: Uri) = runOnUiThread {
        if (dialogOpen || isFinishing) return@runOnUiThread
        dialogOpen = true
        val targetReg = FilterEngine.regDomain(u.host ?: "")
        AlertDialog.Builder(this)
            .setTitle("Open another site?")
            .setMessage("This click tried to open ${u.host}. Allow navigating there?")
            .setPositiveButton("Allow") { _, _ ->
                if (targetReg.isNotEmpty()) allowedSites.add(targetReg)
                userNavUntil = SystemClock.uptimeMillis() + 6000
                web.loadUrl(u.toString())
            }
            .setNegativeButton("Block") { _, _ -> blockedNote(u, false) }
            .setOnDismissListener { dialogOpen = false }
            .show()
    }

    // ---------- Bookmarks & Responsive Home ----------
    private fun loadBookmarks() {
        bookmarks.clear()
        val raw = prefs.getString("bookmarks", null)
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    bookmarks.add(Bookmark(o.getString("n"), o.getString("u"), o.optString("c", TILE_COLORS[i % TILE_COLORS.size])))
                }
            } catch (_: Exception) {
                bookmarks.clear()
            }
        }
        if (bookmarks.isEmpty()) bookmarks.addAll(DEFAULT_SITES)
    }

    private fun saveBookmarks() {
        val arr = JSONArray()
        bookmarks.forEach { b ->
            arr.put(JSONObject().put("n", b.name).put("u", b.url).put("c", b.color))
        }
        prefs.edit().putString("bookmarks", arr.toString()).apply()
    }

    private fun addCurrentBookmark() {
        if (home.visibility == View.VISIBLE) {
            toast("Open a website first to bookmark it")
            return
        }
        val url = web.url ?: return
        if (bookmarks.any { it.url == url }) {
            toast("Already on your home screen")
            return
        }
        val rawTitle = (web.title ?: "").trim()
        val name = if (rawTitle.isNotEmpty()) rawTitle.take(20) else (Uri.parse(url).host?.removePrefix("www.") ?: "Site")
        val color = TILE_COLORS[bookmarks.size % TILE_COLORS.size]
        bookmarks.add(Bookmark(name, url, color))
        saveBookmarks()
        buildHomeTiles()
        toast("Pinned \"$name\" to Home")
    }

    private fun updateClockAndGreeting() {
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        findViewById<TextView>(R.id.greet).text = when {
            h < 12 -> "Good morning"
            h < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        clockText.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
        dateText.text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
    }

    private fun buildHomeTiles() {
        tilesGrid.removeAllViews()
        val cols = 4
        val gap = dp(14)
        val horizPadding = dp(64)
        val availWidth = (resources.displayMetrics.widthPixels - horizPadding).coerceAtLeast(dp(600))
        val tileW = ((availWidth - gap * (cols - 1)) / cols).coerceAtLeast(dp(120))
        val tileH = (tileW * 0.54f).toInt().coerceIn(dp(92), dp(142))

        bookmarks.forEachIndexed { i, bm ->
            val col = i % cols
            val tile = FrameLayout(this).apply {
                isFocusable = true
                isClickable = true
                background = tileBg(bm.color)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = tileW
                    height = tileH
                    setMargins(0, 0, if (col == cols - 1) 0 else gap, gap)
                }
                setOnClickListener { load(bm.url) }
                setOnLongClickListener {
                    confirmRemoveBookmark(i)
                    true
                }
                onFocusChangeListener = View.OnFocusChangeListener { v, focused ->
                    v.animate()
                        .scaleX(if (focused) 1.05f else 1f)
                        .scaleY(if (focused) 1.05f else 1f)
                        .setDuration(140)
                        .start()
                    v.elevation = if (focused) dp(8).toFloat() else 0f
                }
            }
            tile.addView(TextView(this).apply {
                text = bm.name.take(1).uppercase(Locale.getDefault())
                textSize = 46f
                setTextColor(Color.parseColor("#44FFFFFF"))
                setTypeface(null, Typeface.BOLD)
                layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
                    setMargins(0, dp(0), dp(14), 0)
                }
            })
            val labelBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.START).apply {
                    setMargins(dp(14), 0, dp(14), dp(12))
                }
            }
            labelBox.addView(TextView(this).apply {
                text = bm.name
                textSize = 17f
                maxLines = 1
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
            })
            val host = Uri.parse(bm.url).host?.removePrefix("www.") ?: ""
            if (host.isNotEmpty()) {
                labelBox.addView(TextView(this).apply {
                    text = host
                    textSize = 11f
                    maxLines = 1
                    setTextColor(Color.parseColor("#CCFFFFFF"))
                })
            }
            tile.addView(labelBox)
            tilesGrid.addView(tile)
        }
    }

    private fun confirmRemoveBookmark(index: Int) {
        val bm = bookmarks.getOrNull(index) ?: return
        AlertDialog.Builder(this)
            .setTitle("Remove tile?")
            .setMessage("Remove \"${bm.name}\" from your home screen?")
            .setPositiveButton("Remove") { _, _ ->
                bookmarks.removeAt(index)
                saveBookmarks()
                buildHomeTiles()
                if (tilesGrid.childCount > 0) tilesGrid.getChildAt(0).requestFocus()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun tileBg(hex: String): StateListDrawable {
        val base = try { Color.parseColor(hex) } catch (_: Exception) { Color.parseColor("#2E4368") }
        val dark = Color.argb(
            255,
            (Color.red(base) * 0.60f).toInt(),
            (Color.green(base) * 0.60f).toInt(),
            (Color.blue(base) * 0.60f).toInt()
        )
        fun card(strokeColor: Int, strokeDp: Float) = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(base, dark)
        ).apply {
            cornerRadius = dp(18).toFloat()
            setStroke((strokeDp * resources.displayMetrics.density).toInt(), strokeColor)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), card(getColor(R.color.accent), 3f))
            addState(intArrayOf(), card(Color.parseColor("#33FFFFFF"), 1f))
        }
    }

    private fun showHome() {
        findBar.visibility = View.GONE
        home.visibility = View.VISIBLE
        web.visibility = View.GONE
        cursor.visibility = View.GONE
        tabs.getOrNull(activeTab)?.let {
            it.title = "Home"
            it.url = ""
        }
        updateClockAndGreeting()
        updateShield()
        updateNavButtons()
        if (tilesGrid.childCount > 0) {
            tilesGrid.getChildAt(0).requestFocus()
        } else {
            urlBar.requestFocus()
        }
    }

    private fun load(input: String) {
        val q = input.trim()
        if (q.isEmpty()) return
        val u = when {
            q.startsWith("http://") || q.startsWith("https://") -> q
            !q.contains(" ") && q.contains(".") -> "https://$q"
            else -> "https://duckduckgo.com/?q=" + URLEncoder.encode(q, "UTF-8")
        }
        findBar.visibility = View.GONE
        home.visibility = View.GONE
        web.visibility = View.VISIBLE
        userNavUntil = SystemClock.uptimeMillis() + 8000
        urlBar.setText(u)
        tabs.getOrNull(activeTab)?.let {
            it.url = u
            it.title = Uri.parse(u).host?.removePrefix("www.") ?: u
        }
        web.loadUrl(u)
        web.post {
            cx = (web.width / 2f).coerceAtLeast(10f)
            cy = (web.height / 2f).coerceAtLeast(10f)
            moveCursor()
        }
        web.requestFocus()
        updateNavButtons()
    }

    private fun setupBar() {
        backBtn.setOnClickListener { goBack() }
        forwardBtn.setOnClickListener {
            if (home.visibility != View.VISIBLE && web.canGoForward()) web.goForward()
        }
        reloadBtn.setOnClickListener {
            if (home.visibility != View.VISIBLE) {
                if (isLoading) web.stopLoading() else web.reload()
            }
        }
        findViewById<ImageButton>(R.id.homeBtn).setOnClickListener { showHome() }
        tabsBtn.setOnClickListener { showTabsDialog() }
        findViewById<ImageButton>(R.id.bookmarkBtn).setOnClickListener { addCurrentBookmark() }
        findViewById<ImageButton>(R.id.gear).setOnClickListener { openPanel() }
        shield.setOnClickListener { setAds(!adsOn()) }
        urlBar.setOnEditorActionListener { v, a, _ ->
            if (a == EditorInfo.IME_ACTION_GO || a == EditorInfo.IME_NULL) {
                load(v.text.toString())
                true
            } else {
                false
            }
        }
    }

    private fun goBack() {
        if (home.visibility != View.VISIBLE && web.canGoBack()) {
            web.goBack()
        } else {
            showHome()
        }
    }

    private fun setAds(on: Boolean) {
        prefs.edit().putBoolean("ads", on).apply()
        swAds.isChecked = on
        updateShield()
        toast(if (on) "Ad blocking on" else "Ad blocking off")
    }

    // ---------- Settings Drawer ----------
    private fun setupSettings() {
        val rg = findViewById<RadioGroup>(R.id.rg)
        selectedDns = prefs.getInt("dnsIdx", 0).coerceIn(0, DNS.lastIndex)
        DNS.forEachIndexed { i, (name, _) ->
            rg.addView(RadioButton(this).apply {
                id = 1000 + i
                text = name
                textSize = 14f
                setTextColor(getColor(R.color.ink))
                background = resources.getDrawable(R.drawable.key_bg, theme)
                setPadding(dp(16), 0, dp(16), 0)
                layoutParams = RadioGroup.LayoutParams(-1, dp(46)).apply { bottomMargin = dp(6) }
                isChecked = i == selectedDns
            })
        }
        custom.setText(prefs.getString("custom", ""))
        custom.visibility = if (DNS[selectedDns].second == "custom") View.VISIBLE else View.GONE
        rg.setOnCheckedChangeListener { _, id ->
            selectedDns = (id - 1000).coerceIn(0, DNS.lastIndex)
            custom.visibility = if (DNS[selectedDns].second == "custom") View.VISIBLE else View.GONE
        }

        findViewById<Button>(R.id.openTabs).setOnClickListener { showTabsDialog() }
        findViewById<Button>(R.id.openHistory).setOnClickListener { showHistoryDialog() }
        findViewById<Button>(R.id.openFind).setOnClickListener { openFindBar() }

        swAds.isChecked = adsOn()
        swCos.isChecked = prefs.getBoolean("cos", true)
        swGuard.isChecked = prefs.getBoolean("guard", true)
        swDesktop.isChecked = desktopMode()

        swAds.setOnCheckedChangeListener { _, on -> if (on != adsOn()) setAds(on) }
        swSite.setOnCheckedChangeListener { _, paused ->
            val reg = FilterEngine.regDomain(pageHost)
            if (reg.isNotEmpty()) {
                if (paused) pausedSites.add(reg) else pausedSites.remove(reg)
                prefs.edit().putStringSet("pausedSites", HashSet(pausedSites)).apply()
                updateShield()
            }
        }
        swCos.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("cos", on).apply() }
        swGuard.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("guard", on).apply() }
        swDesktop.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("desktop", on).apply()
            web.settings.userAgentString = activeUa()
            if (home.visibility != View.VISIBLE) web.reload()
            toast(if (on) "Desktop site mode on" else "Mobile site mode on")
        }

        updateZoomUi()
        findViewById<Button>(R.id.zoomOut).setOnClickListener { changeZoom(-10) }
        findViewById<Button>(R.id.zoomIn).setOnClickListener { changeZoom(10) }

        findViewById<Button>(R.id.update).setOnClickListener {
            toast("Downloading filter lists…")
            loadLists(true)
        }
        findViewById<Button>(R.id.apply).setOnClickListener { applyDns() }
        findViewById<Button>(R.id.clearCacheBtn).setOnClickListener {
            web.clearCache(true)
            cacheDir.deleteRecursively()
            cacheDir.mkdirs()
            refreshStorageInfo()
            toast("Cache cleared")
        }
        findViewById<Button>(R.id.clearData).setOnClickListener { clearBrowsingData() }
        findViewById<Button>(R.id.resetBookmarks).setOnClickListener {
            bookmarks.clear()
            bookmarks.addAll(DEFAULT_SITES)
            saveBookmarks()
            buildHomeTiles()
            toast("Default home tiles restored")
        }
        findViewById<Button>(R.id.close).setOnClickListener { closePanel() }
        panelScrim.setOnClickListener { closePanel() }

        grant.text = "To let Prism TV change system Private DNS, run once via ADB:\n" +
            "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
    }

    private fun changeZoom(delta: Int) {
        zoomPercent = (zoomPercent + delta).coerceIn(70, 180)
        web.settings.textZoom = zoomPercent
        prefs.edit().putInt("zoom", zoomPercent).apply()
        updateZoomUi()
    }

    private fun updateZoomUi() {
        zoomLabel.text = "$zoomPercent%"
    }

    private fun clearBrowsingData() {
        AlertDialog.Builder(this)
            .setTitle("Clear browsing data?")
            .setMessage("This will clear cookies, cache, site storage, history, and blocked counters.")
            .setPositiveButton("Clear") { _, _ ->
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                web.clearCache(true)
                web.clearHistory()
                cacheDir.deleteRecursively()
                cacheDir.mkdirs()
                history.clear()
                saveHistory()
                totalBlocked.set(0)
                blockedPage.set(0)
                prefs.edit().putInt("total", 0).putInt("redir", 0).apply()
                refreshStorageInfo()
                updateShield()
                updateNavButtons()
                toast("Browsing data cleared")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun currentDns(): String = try {
        val m = Settings.Global.getString(contentResolver, "private_dns_mode") ?: "opportunistic"
        when (m) {
            "hostname" -> Settings.Global.getString(contentResolver, "private_dns_specifier") ?: "custom"
            "off" -> "off"
            else -> "automatic"
        }
    } catch (_: Exception) {
        "unknown"
    }

    private fun sanitizeDnsHost(raw: String): String {
        return raw.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .trim()
            .lowercase(Locale.ROOT)
    }

    private fun applyDns() {
        val modeVal = DNS[selectedDns].second
        var hostname = modeVal
        if (modeVal == "custom") {
            hostname = sanitizeDnsHost(custom.text.toString())
            custom.setText(hostname)
            if (!DNS_HOST_REGEX.matches(hostname)) {
                toast("Enter a valid DNS hostname (e.g. dns.adguard-dns.com)")
                return
            }
            prefs.edit().putString("custom", hostname).apply()
        }
        prefs.edit().putInt("dnsIdx", selectedDns).apply()
        try {
            val cr = contentResolver
            when {
                hostname.isEmpty() -> Settings.Global.putString(cr, "private_dns_mode", "opportunistic")
                hostname == "off" -> Settings.Global.putString(cr, "private_dns_mode", "off")
                else -> {
                    Settings.Global.putString(cr, "private_dns_mode", "hostname")
                    Settings.Global.putString(cr, "private_dns_specifier", hostname)
                }
            }
            grant.visibility = View.GONE
            toast("DNS applied: ${currentDns()}")
        } catch (_: SecurityException) {
            grant.visibility = View.VISIBLE
            toast("ADB permission required — see instructions in Settings")
        }
        dnsState.text = "Current system DNS: ${currentDns()}"
        updateShield()
    }

    private fun openPanel() {
        dnsState.text = "Current system DNS: ${currentDns()}"
        val reg = FilterEngine.regDomain(pageHost)
        if (home.visibility != View.VISIBLE && reg.isNotEmpty()) {
            swSite.visibility = View.VISIBLE
            swSite.text = "Pause shield on $reg"
            swSite.isChecked = pausedSites.contains(reg)
        } else {
            swSite.visibility = View.GONE
        }
        refreshStorageInfo()
        updateShield()
        mainContainer.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        panelScrim.visibility = View.VISIBLE
        panel.visibility = View.VISIBLE
        cursor.visibility = View.GONE
        swAds.requestFocus()
    }

    private fun closePanel() {
        panel.visibility = View.GONE
        panelScrim.visibility = View.GONE
        mainContainer.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        if (home.visibility == View.VISIBLE) {
            showHome()
        } else {
            web.requestFocus()
        }
    }

    // ---------- Remote control ----------
    private fun moveCursor() {
        cursor.translationX = cx
        cursor.translationY = cy
    }

    private fun tap() {
        lastTapTime = SystemClock.uptimeMillis()
        lastTapHref = ""
        val t = SystemClock.uptimeMillis()
        for ((a, tm) in listOf(MotionEvent.ACTION_DOWN to t, MotionEvent.ACTION_UP to t + 50)) {
            val e = MotionEvent.obtain(t, tm, a, cx, cy, 0)
            web.dispatchTouchEvent(e)
            e.recycle()
        }
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.keyCode == KeyEvent.KEYCODE_MENU && e.action == KeyEvent.ACTION_DOWN) {
            if (panel.visibility == View.VISIBLE) closePanel() else urlBar.requestFocus()
            return true
        }
        if (customView != null || panel.visibility == View.VISIBLE || home.visibility == View.VISIBLE || !web.hasFocus()) {
            return super.dispatchKeyEvent(e)
        }
        val nav = e.keyCode in listOf(
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER
        )
        if (!nav) return super.dispatchKeyEvent(e)
        if (e.action != KeyEvent.ACTION_DOWN) return true

        val step = if (e.repeatCount > 4) 76f else 36f
        val maxW = (web.width - dp(6)).toFloat().coerceAtLeast(0f)
        val maxH = (web.height - dp(6)).toFloat().coerceAtLeast(0f)
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> cx = (cx - step).coerceAtLeast(0f)
            KeyEvent.KEYCODE_DPAD_RIGHT -> cx = (cx + step).coerceAtMost(maxW)
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (cy <= 0f) {
                    if (web.canScrollVertically(-1)) {
                        web.scrollBy(0, (-step * 6).toInt())
                    } else {
                        urlBar.requestFocus()
                        return true
                    }
                } else {
                    cy = (cy - step).coerceAtLeast(0f)
                }
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (cy >= maxH) web.scrollBy(0, (step * 6).toInt()) else cy = (cy + step).coerceAtMost(maxH)
            }
            else -> {
                if (e.repeatCount == 0) tap()
                return true
            }
        }
        moveCursor()
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            customView != null -> web.webChromeClient?.onHideCustomView()
            panel.visibility == View.VISIBLE -> closePanel()
            findBar.visibility == View.VISIBLE -> closeFindBar()
            home.visibility != View.VISIBLE && web.canGoBack() -> web.goBack()
            home.visibility != View.VISIBLE -> showHome()
            else -> super.onBackPressed()
        }
    }
}
