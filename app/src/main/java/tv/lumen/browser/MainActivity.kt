package tv.lumen.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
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
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    enum class Screen { HOME, BROWSE, TABS, DOWNLOADS, HISTORY, SHIELD, SETTINGS }

    companion object {
        const val APP_VERSION = "7.1.0"
        const val MAX_TABS = 8
        const val MAX_HISTORY = 120
        const val AUTO_UPDATE_MS = 7L * 24 * 60 * 60 * 1000

        val THEMES = listOf(
            "Carbon (Dark)" to R.style.Theme_Prism,
            "Light (White)" to R.style.Theme_Prism_Light,
            "Paper (Warm Light)" to R.style.Theme_Prism_Paper,
            "OLED Black" to R.style.Theme_Prism_Oled,
            "Slate (Blue-Gray Dark)" to R.style.Theme_Prism_Slate,
            "Espresso (Warm Dark)" to R.style.Theme_Prism_Espresso,
            "Pine (Forest Dark)" to R.style.Theme_Prism_Pine
        )

        // Smooth cursor speeds in dp/frame base and max (at ~60fps)
        val CURSOR_SPEEDS = listOf(
            "Slow" to (3.5f to 10f),
            "Normal" to (5.5f to 16f),
            "Fast" to (8.5f to 24f)
        )

        // Only invert pages whose effective background is actually bright (prevents flipping dark sites white)
        const val DARK_WEB_JS =
            "(function(){try{if(document.getElementById('prism-dark'))return;" +
                "function lum(bg){if(!bg||bg==='transparent'||bg==='rgba(0, 0, 0, 0)')return -1;" +
                "var m=bg.match(/\\d+/g);if(!m||m.length<3)return -1;" +
                "return 0.299*Number(m[0])+0.587*Number(m[1])+0.114*Number(m[2]);}" +
                "var b=document.body?lum(getComputedStyle(document.body).backgroundColor):-1;" +
                "var h=lum(getComputedStyle(document.documentElement).backgroundColor);" +
                "var l=(b>=0)?b:h;" +
                "if(l>=0&&l<110)return;" +
                "var s=document.createElement('style');s.id='prism-dark';" +
                "s.textContent='html{filter:invert(0.9) hue-rotate(180deg)!important;background:#111!important}" +
                "img,video,picture,canvas,svg,iframe{filter:invert(1) hue-rotate(180deg)!important}';" +
                "(document.head||document.documentElement).appendChild(s);}catch(e){}})();"

        val SEARCH_PRESETS = listOf(
            SearchEnginePreset("DuckDuckGo", "https://duckduckgo.com/?q="),
            SearchEnginePreset("Google", "https://www.google.com/search?q="),
            SearchEnginePreset("Brave Search", "https://search.brave.com/search?q="),
            SearchEnginePreset("Bing", "https://www.bing.com/search?q="),
            SearchEnginePreset("Startpage", "https://www.startpage.com/sp/search?query=")
        )

        val DNS_PRESETS = listOf(
            "Automatic" to "",
            "Off" to "off",
            "AdGuard (blocks ads)" to "dns.adguard-dns.com",
            "Cloudflare" to "one.one.one.one",
            "Google" to "dns.google",
            "Quad9 (blocks malware)" to "dns.quad9.net",
            "Custom" to "custom"
        )

        val DEFAULT_SITES = listOf(
            Bookmark("YouTube", "https://www.youtube.com"),
            Bookmark("Twitch", "https://www.twitch.tv"),
            Bookmark("Wikipedia", "https://en.wikipedia.org"),
            Bookmark("Reddit", "https://www.reddit.com"),
            Bookmark("Hacker News", "https://news.ycombinator.com"),
            Bookmark("GitHub", "https://github.com"),
            Bookmark("Archive", "https://archive.org"),
            Bookmark("DuckDuckGo", "https://duckduckgo.com")
        )

        val LISTS = listOf(
            "https://ublockorigin.github.io/uAssets/filters/filters.txt",
            "https://easylist.to/easylist/easylist.txt",
            "https://easylist.to/easylist/easyprivacy.txt",
            "https://pgl.yoyo.org/adservers/serverlist.php?hostformat=hosts&showintro=0&mimetype=plaintext",
            "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/adblock/popupads.txt",
            "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/adblock/light.txt"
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
                "juicyads.io mybestmv.com d1v5ir2lpwr8os.cloudfront.net " +
                "ad-delivery.net adsafeprotected.com doubleverify.com chartboost.com ironsrc.com " +
                "vungle.com fyber.com tapjoy.com mopub.com inmobi.com startappservice.com " +
                "histats.com statcounter.com yandex.ru mc.yandex.ru an.yandex.ru " +
                "adtrafficquality.google fundingchoicesmessages.google.com"
            ).split(" ").toSet()

        // Pure DOM/CSS overlay cleaner — zero JavaScript bridge callbacks into native code
        const val GUARD_JS =
            "(function(){if(window.__lg)return;window.__lg=1;" +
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

    private val prefs by lazy { getSharedPreferences("prism", Context.MODE_PRIVATE) }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private lateinit var favicons: FaviconCache
    private lateinit var downloader: DownloadEngine

    // Views — Rail
    private lateinit var navRail: LinearLayout
    private lateinit var railDivider: View
    private lateinit var railHome: View
    private lateinit var railBrowse: View
    private lateinit var railTabs: View
    private lateinit var railDownloads: View
    private lateinit var railHistory: View
    private lateinit var railShield: View
    private lateinit var railSettings: View
    private lateinit var railTabsBadge: TextView
    private lateinit var railDlBadge: TextView
    private lateinit var railShieldBadge: TextView

    // Views — Screens
    private lateinit var browseContainer: View
    private lateinit var screenHome: View
    private lateinit var screenTabs: View
    private lateinit var screenDownloads: View
    private lateinit var screenHistory: View
    private lateinit var screenShield: View
    private lateinit var screenSettings: View

    // Views — Browse
    private lateinit var web: WebView
    private lateinit var cursor: View
    private lateinit var urlBar: EditText
    private lateinit var backBtn: ImageButton
    private lateinit var forwardBtn: ImageButton
    private lateinit var reloadBtn: ImageButton
    private lateinit var topShieldBtn: LinearLayout
    private lateinit var topShieldIcon: android.widget.ImageView
    private lateinit var topShieldCount: TextView
    private lateinit var topTabsBtn: Button
    private lateinit var progress: ProgressBar
    private lateinit var findBar: View
    private lateinit var findInput: EditText
    private lateinit var findCount: TextView
    private lateinit var zoomBar: View
    private lateinit var zoomBarLabel: TextView

    // Views — Home
    private lateinit var homeGreet: TextView
    private lateinit var homeStatusChip: TextView
    private lateinit var homeClock: TextView
    private lateinit var homeDate: TextView
    private lateinit var homeSearch: EditText
    private lateinit var homeUpdateBanner: TextView

    // Views — Lists & Adapters
    private lateinit var bookmarksAdapter: BookmarksAdapter
    private lateinit var tabsAdapter: TabsAdapter
    private lateinit var privateTabsAdapter: TabsAdapter
    private lateinit var downloadsAdapter: DownloadsAdapter
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var tabsRegularHeader: TextView
    private lateinit var tabsPrivateHeader: TextView
    private lateinit var regularTabsEmptyText: TextView
    private lateinit var privateTabsEmptyText: TextView
    private lateinit var closeAllPrivateBtn: Button
    private lateinit var dlEmptyText: TextView
    private lateinit var histEmptyText: TextView
    private lateinit var dlUrlInput: EditText
    private lateinit var histSearch: EditText

    // Views — Shield & Settings
    private lateinit var shieldSummary: TextView
    private lateinit var blockedLogText: TextView
    private lateinit var managePausedBtn: Button
    private lateinit var swAds: Switch
    private lateinit var swSite: Switch
    private lateinit var swCos: Switch
    private lateinit var swGuard: Switch
    private lateinit var swStrictRedirect: Switch
    private lateinit var swDarkWeb: Switch
    private lateinit var swDesktop: Switch
    private lateinit var swAutoHide: Switch
    private lateinit var swRestoreTabs: Switch
    private lateinit var swAskDownload: Switch
    private lateinit var swJs: Switch
    private lateinit var swThirdCookies: Switch
    private lateinit var swBlockImages: Switch
    private lateinit var moreBtn: ImageButton
    private lateinit var topBarDivider: View
    private lateinit var urlSecurityBadge: TextView
    private lateinit var urlClearBtn: Button
    private lateinit var topModeBtn: Button
    private lateinit var homeSearchClearBtn: Button
    private lateinit var homePasteGoBtn: Button
    private lateinit var reopenTabBtn: Button
    private lateinit var closeAllRegularBtn: Button
    private lateinit var histClearBtn: Button
    private lateinit var toastPill: TextView
    private lateinit var pickThemeBtn: Button
    private lateinit var pickSearchBtn: Button
    private lateinit var pickCursorSpeedBtn: Button
    private lateinit var dnsStateText: TextView
    private lateinit var dnsGrantHint: TextView
    private lateinit var storageInfo: TextView

    // State
    private var currentScreen = Screen.HOME
    private var updatingSiteSwitch = false
    @Volatile private var isExiting = false
    private var cleanedUp = false
    private var lastDlCount = -1
    @Volatile private var engine = FilterEngine()
    @Volatile private var pageHost = ""
    private val blockedPage = AtomicInteger(0)
    private val totalBlocked = AtomicInteger(0)
    private val blockedDomainsPage = Collections.synchronizedSet(LinkedHashSet<String>())

    @Volatile private var lastTapHref = ""
    @Volatile private var lastTapTime = 0L
    @Volatile private var userNavUntil = 0L

    private val allowedSites = HashSet<String>()
    private val pausedSites = HashSet<String>()
    private val bookmarks = ArrayList<Bookmark>()
    private val tabs = ArrayList<TabItem>()
    private val history = ArrayList<HistoryEntry>()
    private val filteredHistory = ArrayList<HistoryEntry>()
    private var lastClosedTab: TabItem? = null

    private var activeTab = 0
    private var isLoading = false
    private var uiRefreshPending = false
    private var clockTicking = false
    private var customView: View? = null
    private var customContainer: FrameLayout? = null
    private var customCursor: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var savedSystemUiFlags = 0
    private var rootViewDescendantFocus = ViewGroup.FOCUS_AFTER_DESCENDANTS
    private var cx = 420f
    private var cy = 240f
    private var cursorHeldDir = 0 // 0=none, KeyEvent.KEYCODE_DPAD_*
    private var cursorHoldStartMs = 0L
    private var cursorAnimRunning = false
    private var cursorLastHoverMs = 0L
    private var scrollMode = false
    private var pageMuted = false
    private var readerModeOn = false
    private var lastBackPressedMs = 0L
    private var zoomPercent = 100
    private var dialogOpen = false
    private var latestReleaseUrl: String? = null

    private val toastHideRunnable = Runnable {
        toastPill.animate().alpha(0f).setDuration(220).withEndAction {
            toastPill.visibility = View.GONE
            toastPill.alpha = 1f
        }.start()
    }

    private val hideFullscreenCursorRunnable = Runnable {
        customCursor?.animate()?.alpha(0f)?.setDuration(250)?.withEndAction {
            customCursor?.visibility = View.GONE
            customCursor?.alpha = 1f
        }?.start()
    }

    private val cursorFrameRunnable = object : Runnable {
        override fun run() {
            if (cursorHeldDir == 0 || isExiting) {
                cursorAnimRunning = false
                return
            }
            val inFs = customContainer != null && customView != null
            val targetView: View = if (inFs) customContainer!! else web
            if (!inFs && (currentScreen != Screen.BROWSE || !web.hasFocus())) {
                stopCursorMove()
                return
            }
            val density = resources.displayMetrics.density
            val (baseDp, maxDp) = cursorSpeedPair().second
            val heldMs = (SystemClock.uptimeMillis() - cursorHoldStartMs).coerceAtLeast(0L)
            // Smooth cubic-ish ramp from base speed to max speed over ~650ms
            val t = (heldMs / 650f).coerceIn(0f, 1f)
            val accel = t * t * (3f - 2f * t)
            val step = (baseDp + (maxDp - baseDp) * accel) * density

            val maxW = (targetView.width - dp(4)).toFloat().coerceAtLeast(0f)
            val maxH = (targetView.height - dp(4)).toFloat().coerceAtLeast(0f)

            var moved = false
            when (cursorHeldDir) {
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!inFs && cx <= 0f) {
                        stopCursorMove()
                        navRail.visibility = View.VISIBLE
                        railDivider.visibility = View.VISIBLE
                        railBrowse.requestFocus()
                        return
                    }
                    val next = (cx - step).coerceAtLeast(0f)
                    if (next != cx) { cx = next; moved = true }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    val next = (cx + step).coerceAtMost(maxW)
                    if (next != cx) { cx = next; moved = true }
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (cy <= 0f) {
                        if (!inFs) {
                            if (web.canScrollVertically(-1)) {
                                web.scrollBy(0, (-step * 1.8f).toInt().coerceAtMost(-1))
                            } else {
                                stopCursorMove()
                                urlBar.requestFocus()
                                return
                            }
                        }
                    } else {
                        val next = (cy - step).coerceAtLeast(0f)
                        if (next != cy) { cy = next; moved = true }
                    }
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (cy >= maxH) {
                        if (!inFs) {
                            web.scrollBy(0, (step * 1.8f).toInt().coerceAtLeast(1))
                        }
                    } else {
                        val next = (cy + step).coerceAtMost(maxH)
                        if (next != cy) { cy = next; moved = true }
                    }
                }
            }

            if (moved) {
                moveCursor(showHover = true)
            }
            if (inFs) {
                revealFullscreenCursor()
            }
            targetView.postOnAnimation(this)
        }
    }

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val query = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!query.isNullOrBlank()) loadUrlOrSearch(query)
        }
    }

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClockAndGreeting()
            if (clockTicking) mainHandler.postDelayed(this, 30_000L)
        }
    }

    private val shieldRefreshRunnable = Runnable {
        uiRefreshPending = false
        updateShieldUi()
    }

    private fun dp(i: Int) = (i * resources.displayMetrics.density).toInt()
    private fun adsOn() = prefs.getBoolean("ads", true)
    private fun desktopMode() = prefs.getBoolean("desktop", true)
    private fun autoHideRail() = prefs.getBoolean("autoHideRail", true)
    private fun restoreTabsOnLaunch() = prefs.getBoolean("restoreTabs", true)
    private fun darkWebOn() = prefs.getBoolean("darkWeb", false)
    private fun askDownloadOn() = prefs.getBoolean("askDownload", true)
    private fun jsOn() = prefs.getBoolean("jsEnabled", true)
    private fun thirdCookiesOn() = prefs.getBoolean("thirdCookies", false)
    private fun blockImagesOn() = prefs.getBoolean("blockImages", false)
    private fun cursorSpeedPair() = CURSOR_SPEEDS[prefs.getInt("cursorSpeed", 1).coerceIn(0, CURSOR_SPEEDS.lastIndex)]
    private fun themeColor(attrRes: Int): Int {
        val tv = android.util.TypedValue()
        theme.resolveAttribute(attrRes, tv, true)
        return tv.data
    }
    private fun isLightTheme(): Boolean {
        val idx = prefs.getInt("themeIdx", 0).coerceIn(0, THEMES.lastIndex)
        return THEMES[idx].second == R.style.Theme_Prism_Light || THEMES[idx].second == R.style.Theme_Prism_Paper
    }
    private fun dialogBuilder(): AlertDialog.Builder {
        val styleRes = if (isLightTheme()) R.style.PrismDialog_Light else R.style.PrismDialog_Dark
        return AlertDialog.Builder(this, styleRes)
    }
    private fun searchPreset(): SearchEnginePreset = SEARCH_PRESETS[prefs.getInt("searchIdx", 0).coerceIn(0, SEARCH_PRESETS.lastIndex)]
    private fun activeUa() = if (desktopMode()) UA_DESKTOP else UA_MOBILE
    private fun isIncognito() = tabs.getOrNull(activeTab)?.incognito == true
    private fun isCurrentSitePaused(): Boolean {
        val reg = FilterEngine.regDomain(pageHost)
        return reg.isNotEmpty() && pausedSites.contains(reg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val themeIdx = prefs.getInt("themeIdx", 0).coerceIn(0, THEMES.lastIndex)
        setTheme(THEMES[themeIdx].second)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        favicons = FaviconCache(this)
        downloader = DownloadEngine(this) { onDownloadsChanged() }

        bindViews()
        totalBlocked.set(prefs.getInt("total", 0))
        zoomPercent = prefs.getInt("zoom", 100).coerceIn(70, 180)
        prefs.getStringSet("pausedSites", emptySet())?.let { pausedSites.addAll(it) }

        loadBookmarks()
        loadHistory()
        loadTabs()

        setupRail()
        setupLists()
        setupWebView()
        setupTopBar()
        setupFindBar()
        setupHomeControls()
        setupDownloadsControls()
        setupHistoryControls()
        setupShieldAndSettings()

        BUILTIN.forEach { engine.addHost(it) }
        loadFilterLists(false)
        checkForUpdates(silent = true)

        updateClockAndGreeting()
        updateBadges()
        updateShieldUi()
        val incomingUrl = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString
        val savedScreenName = savedInstanceState?.getString("screen")
        val savedUrl = savedInstanceState?.getString("url")
        if (!incomingUrl.isNullOrBlank()) {
            loadUrlOrSearch(incomingUrl)
        } else if (!savedUrl.isNullOrEmpty() && savedScreenName == Screen.BROWSE.name) {
            loadUrlOrSearch(savedUrl)
        } else if (!savedScreenName.isNullOrEmpty()) {
            val target = try { Screen.valueOf(savedScreenName) } catch (_: Exception) { Screen.HOME }
            switchScreen(target)
        } else {
            switchScreen(Screen.HOME)
            railHome.requestFocus()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val incomingUrl = intent.takeIf { it.action == Intent.ACTION_VIEW }?.dataString
        if (!incomingUrl.isNullOrBlank()) {
            loadUrlOrSearch(incomingUrl)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("screen", currentScreen.name)
        outState.putString("url", web.url ?: tabs.getOrNull(activeTab)?.url ?: "")
    }

    private fun bindViews() {
        navRail = findViewById(R.id.navRail)
        railDivider = findViewById(R.id.railDivider)
        railHome = findViewById(R.id.railHome)
        railBrowse = findViewById(R.id.railBrowse)
        railTabs = findViewById(R.id.railTabs)
        railDownloads = findViewById(R.id.railDownloads)
        railHistory = findViewById(R.id.railHistory)
        railShield = findViewById(R.id.railShield)
        railSettings = findViewById(R.id.railSettings)
        railTabsBadge = findViewById(R.id.railTabsBadge)
        railDlBadge = findViewById(R.id.railDlBadge)
        railShieldBadge = findViewById(R.id.railShieldBadge)

        browseContainer = findViewById(R.id.browseContainer)
        screenHome = findViewById(R.id.screenHome)
        screenTabs = findViewById(R.id.screenTabs)
        screenDownloads = findViewById(R.id.screenDownloads)
        screenHistory = findViewById(R.id.screenHistory)
        screenShield = findViewById(R.id.screenShield)
        screenSettings = findViewById(R.id.screenSettings)

        web = findViewById(R.id.web)
        cursor = findViewById(R.id.cursor)
        urlBar = findViewById(R.id.urlBar)
        backBtn = findViewById(R.id.backBtn)
        forwardBtn = findViewById(R.id.forwardBtn)
        reloadBtn = findViewById(R.id.reloadBtn)
        topShieldBtn = findViewById(R.id.topShieldBtn)
        topShieldIcon = findViewById(R.id.topShieldIcon)
        topShieldCount = findViewById(R.id.topShieldCount)
        topTabsBtn = findViewById(R.id.topTabsBtn)
        moreBtn = findViewById(R.id.moreBtn)
        topBarDivider = findViewById(R.id.topBarDivider)
        urlSecurityBadge = findViewById(R.id.urlSecurityBadge)
        urlClearBtn = findViewById(R.id.urlClearBtn)
        topModeBtn = findViewById(R.id.topModeBtn)
        progress = findViewById(R.id.progress)
        findBar = findViewById(R.id.findBar)
        findInput = findViewById(R.id.findInput)
        findCount = findViewById(R.id.findCount)
        zoomBar = findViewById(R.id.zoomBar)
        zoomBarLabel = findViewById(R.id.zoomBarLabel)

        homeGreet = findViewById(R.id.homeGreet)
        homeStatusChip = findViewById(R.id.homeStatusChip)
        homeClock = findViewById(R.id.homeClock)
        homeDate = findViewById(R.id.homeDate)
        homeSearch = findViewById(R.id.homeSearch)
        homeSearchClearBtn = findViewById(R.id.homeSearchClearBtn)
        homePasteGoBtn = findViewById(R.id.homePasteGoBtn)
        homeUpdateBanner = findViewById(R.id.homeUpdateBanner)

        tabsRegularHeader = findViewById(R.id.tabsRegularHeader)
        tabsPrivateHeader = findViewById(R.id.tabsPrivateHeader)
        regularTabsEmptyText = findViewById(R.id.regularTabsEmptyText)
        privateTabsEmptyText = findViewById(R.id.privateTabsEmptyText)
        closeAllPrivateBtn = findViewById(R.id.closeAllPrivateBtn)
        reopenTabBtn = findViewById(R.id.reopenTabBtn)
        closeAllRegularBtn = findViewById(R.id.closeAllRegularBtn)
        dlEmptyText = findViewById(R.id.dlEmptyText)
        histEmptyText = findViewById(R.id.histEmptyText)
        dlUrlInput = findViewById(R.id.dlUrlInput)
        histSearch = findViewById(R.id.histSearch)
        histClearBtn = findViewById(R.id.histClearBtn)
        toastPill = findViewById(R.id.toastPill)

        shieldSummary = findViewById(R.id.shieldSummary)
        blockedLogText = findViewById(R.id.blockedLogText)
        managePausedBtn = findViewById(R.id.managePausedBtn)
        swAds = findViewById(R.id.swAds)
        swSite = findViewById(R.id.swSite)
        swCos = findViewById(R.id.swCos)
        swGuard = findViewById(R.id.swGuard)
        swStrictRedirect = findViewById(R.id.swStrictRedirect)
        swDarkWeb = findViewById(R.id.swDarkWeb)
        swDesktop = findViewById(R.id.swDesktop)
        swAutoHide = findViewById(R.id.swAutoHide)
        swRestoreTabs = findViewById(R.id.swRestoreTabs)
        swAskDownload = findViewById(R.id.swAskDownload)
        swJs = findViewById(R.id.swJs)
        swThirdCookies = findViewById(R.id.swThirdCookies)
        swBlockImages = findViewById(R.id.swBlockImages)
        pickThemeBtn = findViewById(R.id.pickThemeBtn)
        pickSearchBtn = findViewById(R.id.pickSearchBtn)
        pickCursorSpeedBtn = findViewById(R.id.pickCursorSpeedBtn)
        dnsStateText = findViewById(R.id.dnsStateText)
        dnsGrantHint = findViewById(R.id.dnsGrantHint)
        storageInfo = findViewById(R.id.storageInfo)
    }

    private fun setupRail() {
        railHome.setOnClickListener { switchScreen(Screen.HOME) }
        railBrowse.setOnClickListener {
            val u = tabs.getOrNull(activeTab)?.url.orEmpty()
            if (u.isEmpty() && web.url.isNullOrEmpty()) switchScreen(Screen.HOME)
            else switchScreen(Screen.BROWSE)
        }
        railTabs.setOnClickListener { switchScreen(Screen.TABS) }
        railDownloads.setOnClickListener { switchScreen(Screen.DOWNLOADS) }
        railHistory.setOnClickListener { switchScreen(Screen.HISTORY) }
        railShield.setOnClickListener { switchScreen(Screen.SHIELD) }
        railSettings.setOnClickListener { switchScreen(Screen.SETTINGS) }
    }

    private fun switchScreen(screen: Screen) {
        stopCursorMove()
        if (currentScreen == Screen.BROWSE && screen != Screen.BROWSE) {
            captureActiveTabPreview()
            hideKeyboard()
        }
        currentScreen = screen
        browseContainer.visibility = if (screen == Screen.BROWSE) View.VISIBLE else View.GONE
        screenHome.visibility = if (screen == Screen.HOME) View.VISIBLE else View.GONE
        screenTabs.visibility = if (screen == Screen.TABS) View.VISIBLE else View.GONE
        screenDownloads.visibility = if (screen == Screen.DOWNLOADS) View.VISIBLE else View.GONE
        screenHistory.visibility = if (screen == Screen.HISTORY) View.VISIBLE else View.GONE
        screenShield.visibility = if (screen == Screen.SHIELD) View.VISIBLE else View.GONE
        screenSettings.visibility = if (screen == Screen.SETTINGS) View.VISIBLE else View.GONE

        railHome.isSelected = screen == Screen.HOME
        railBrowse.isSelected = screen == Screen.BROWSE
        railTabs.isSelected = screen == Screen.TABS
        railDownloads.isSelected = screen == Screen.DOWNLOADS
        railHistory.isSelected = screen == Screen.HISTORY
        railShield.isSelected = screen == Screen.SHIELD
        railSettings.isSelected = screen == Screen.SETTINGS
        updateRailDimming()

        val showRail = !(screen == Screen.BROWSE && autoHideRail())
        navRail.visibility = if (showRail) View.VISIBLE else View.GONE
        railDivider.visibility = navRail.visibility
        if (screen != Screen.BROWSE) cursor.visibility = View.GONE
        updateAdaptiveHints()
        updatePrivateModeVisuals()

        when (screen) {
            Screen.HOME -> {
                updateClockAndGreeting()
                updateShieldUi()
                refreshPasteGoChip()
                if (!navRail.hasFocus() && !screenHome.hasFocus()) {
                    homeSearch.requestFocus()
                }
            }
            Screen.BROWSE -> {
                web.requestFocus()
                updateNavButtons()
                updateSecurityBadge(web.url)
            }
            Screen.TABS -> {
                refreshTabsUi()
                if (!navRail.hasFocus() && !screenTabs.hasFocus()) {
                    findViewById<View>(R.id.newTabBtn).requestFocus()
                }
            }
            Screen.DOWNLOADS -> {
                onDownloadsChanged()
                if (!navRail.hasFocus() && !screenDownloads.hasFocus()) {
                    dlUrlInput.requestFocus()
                }
            }
            Screen.HISTORY -> {
                refreshHistoryFilter(histSearch.text.toString())
                if (!navRail.hasFocus() && !screenHistory.hasFocus()) {
                    histSearch.requestFocus()
                }
            }
            Screen.SHIELD -> {
                updateShieldUi()
                if (!navRail.hasFocus() && !screenShield.hasFocus()) {
                    swAds.requestFocus()
                }
            }
            Screen.SETTINGS -> {
                refreshSettingsUi()
                if (!navRail.hasFocus() && !screenSettings.hasFocus()) {
                    pickThemeBtn.requestFocus()
                }
            }
        }
    }

    private fun updateRailDimming() {
        val items = listOf(railHome, railBrowse, railTabs, railDownloads, railHistory, railShield, railSettings)
        items.forEach { it.alpha = if (it.isSelected || it.hasFocus()) 1f else 0.72f }
    }

    private fun updateAdaptiveHints() {
        val priv = isIncognito()
        val eng = searchPreset().name
        homeSearch.hint = if (priv) "Private search — nothing saved" else "Search $eng or enter website URL"
        urlBar.hint = if (priv) "Private search — nothing saved" else "Search $eng or enter address"
    }

    private fun updatePrivateModeVisuals() {
        val priv = isIncognito()
        val dividerColor = if (priv) {
            androidx.core.content.ContextCompat.getColor(this, R.color.incognito)
        } else {
            themeColor(R.attr.ptHairline)
        }
        topBarDivider.setBackgroundColor(dividerColor)
    }

    private fun updateSecurityBadge(rawUrl: String?) {
        val u = (rawUrl ?: "").trim()
        when {
            isIncognito() -> {
                urlSecurityBadge.text = "🕵"
                urlSecurityBadge.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.incognito))
                urlSecurityBadge.visibility = View.VISIBLE
            }
            u.startsWith("https://", ignoreCase = true) -> {
                urlSecurityBadge.text = "🔒"
                urlSecurityBadge.setTextColor(themeColor(R.attr.ptGood))
                urlSecurityBadge.visibility = View.VISIBLE
            }
            u.startsWith("http://", ignoreCase = true) -> {
                urlSecurityBadge.text = "⚠"
                urlSecurityBadge.setTextColor(themeColor(R.attr.ptWarn))
                urlSecurityBadge.visibility = View.VISIBLE
            }
            else -> urlSecurityBadge.visibility = View.GONE
        }
    }

    private fun readClipboardText(): String {
        return try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager ?: return ""
            val clip = cm.primaryClip ?: return ""
            if (clip.itemCount <= 0) return ""
            clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun refreshPasteGoChip() {
        val clip = readClipboardText()
        if (clip.isNotEmpty()) {
            val preview = if (clip.length > 26) clip.take(24) + "…" else clip
            homePasteGoBtn.text = "Paste & Go: $preview"
            homePasteGoBtn.visibility = View.VISIBLE
        } else {
            homePasteGoBtn.visibility = View.GONE
        }
    }

    private fun regularTabEntries(): List<Pair<Int, TabItem>> =
        tabs.mapIndexedNotNull { idx, t -> if (!t.incognito) idx to t else null }

    private fun privateTabEntries(): List<Pair<Int, TabItem>> =
        tabs.mapIndexedNotNull { idx, t -> if (t.incognito) idx to t else null }

    private fun refreshTabsUi() {
        val regCount = tabs.count { !it.incognito }
        val privCount = tabs.count { it.incognito }
        tabsRegularHeader.text = "Tabs ($regCount)"
        tabsPrivateHeader.text = "Private Tabs ($privCount)"
        regularTabsEmptyText.visibility = if (regCount == 0) View.VISIBLE else View.GONE
        privateTabsEmptyText.visibility = if (privCount == 0) View.VISIBLE else View.GONE
        closeAllPrivateBtn.visibility = if (privCount > 0) View.VISIBLE else View.GONE
        closeAllRegularBtn.visibility = if (regCount > 1) View.VISIBLE else View.GONE
        reopenTabBtn.visibility = if (lastClosedTab != null && tabs.size < MAX_TABS) View.VISIBLE else View.GONE
        tabsAdapter.notifyDataSetChanged()
        privateTabsAdapter.notifyDataSetChanged()
    }

    private fun setupLists() {
        val bmRecycler = findViewById<RecyclerView>(R.id.bookmarksRecycler)
        bmRecycler.layoutManager = GridLayoutManager(this, 4)
        bookmarksAdapter = BookmarksAdapter(
            items = bookmarks,
            favicons = favicons,
            onClick = { loadUrlOrSearch(it.url) },
            onLongClick = { confirmRemoveBookmark(it) }
        )
        bmRecycler.adapter = bookmarksAdapter

        val openTabHandler: (Int) -> Unit = { idx ->
            if (idx in tabs.indices) {
                if (currentScreen == Screen.BROWSE) captureActiveTabPreview()
                activeTab = idx
                updateBadges()
                applyPrivacyModeForActiveTab()
                updateAdaptiveHints()
                updatePrivateModeVisuals()
                val t = tabs[idx]
                if (t.url.isBlank()) switchScreen(Screen.HOME) else loadUrlOrSearch(t.url)
            }
        }
        val closeTabHandler: (Int) -> Unit = { idx ->
            if (tabs.size > 1 && idx in tabs.indices) {
                val closed = tabs.removeAt(idx)
                if (!closed.incognito && closed.url.isNotBlank()) {
                    lastClosedTab = TabItem(closed.title, closed.url, false, null)
                }
                try {
                    closed.preview?.takeIf { !it.isRecycled }?.recycle()
                } catch (_: Exception) {
                }
                closed.preview = null
                val wasPrivate = closed.incognito
                activeTab = activeTab.coerceAtMost(tabs.lastIndex)
                saveTabs()
                updateBadges()
                if (wasPrivate) web.clearCache(false)
                applyPrivacyModeForActiveTab()
                refreshTabsUi()
            }
        }

        val tabsRecycler = findViewById<RecyclerView>(R.id.tabsRecycler)
        tabsRecycler.layoutManager = GridLayoutManager(this, 3)
        tabsAdapter = TabsAdapter(
            entriesProvider = { regularTabEntries() },
            activeIndexProvider = { activeTab },
            totalTabCountProvider = { tabs.size },
            favicons = favicons,
            onOpen = openTabHandler,
            onClose = closeTabHandler
        )
        tabsRecycler.adapter = tabsAdapter

        val privateTabsRecycler = findViewById<RecyclerView>(R.id.privateTabsRecycler)
        privateTabsRecycler.layoutManager = GridLayoutManager(this, 3)
        privateTabsAdapter = TabsAdapter(
            entriesProvider = { privateTabEntries() },
            activeIndexProvider = { activeTab },
            totalTabCountProvider = { tabs.size },
            favicons = favicons,
            onOpen = openTabHandler,
            onClose = closeTabHandler
        )
        privateTabsRecycler.adapter = privateTabsAdapter

        val dlRecycler = findViewById<RecyclerView>(R.id.downloadsRecycler)
        dlRecycler.layoutManager = LinearLayoutManager(this)
        downloadsAdapter = DownloadsAdapter(
            items = { downloader.items },
            onOpen = { item ->
                val err = downloader.openFile(item)
                if (err != null) toast(err)
            },
            onCancel = { downloader.cancel(it) },
            onRetry = { downloader.retry(it, activeUa()) },
            onDelete = { downloader.delete(it) }
        )
        dlRecycler.adapter = downloadsAdapter

        val histRecycler = findViewById<RecyclerView>(R.id.historyRecycler)
        histRecycler.layoutManager = LinearLayoutManager(this)
        historyAdapter = HistoryAdapter(
            items = filteredHistory,
            favicons = favicons,
            onOpen = { loadUrlOrSearch(it.url) },
            onDelete = { entry ->
                history.remove(entry)
                saveHistory()
                refreshHistoryFilter(histSearch.text.toString())
            }
        )
        histRecycler.adapter = historyAdapter
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        web.settings.apply {
            javaScriptEnabled = jsOn()
            domStorageEnabled = true
            userAgentString = activeUa()
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            loadWithOverviewMode = true
            useWideViewPort = true
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            setGeolocationEnabled(false)
            loadsImagesAutomatically = !blockImagesOn()
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            textZoom = zoomPercent
        }
        web.setOnTouchListener { v, ev ->
            if (ev.action == MotionEvent.ACTION_UP || ev.action == MotionEvent.ACTION_DOWN) {
                recordNativeTap(v as WebView)
            }
            false
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, thirdCookiesOn())

        web.setDownloadListener { url, ua, cd, mime, _ ->
            confirmDownload(url, ua, cd, mime)
        }

        web.setFindListener { active, total, _ ->
            runOnUiThread {
                findCount.text = if (total == 0) "0/0" else "${active + 1}/$total"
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
                        if (host.isNotEmpty() && blockedDomainsPage.size < 40) blockedDomainsPage.add(host)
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
                readerModeOn = false
                pageMuted = false
                pageHost = Uri.parse(url ?: "").host ?: ""
                blockedPage.set(0)
                blockedDomainsPage.clear()
                if (adsOn() && !isCurrentSitePaused() && prefs.getBoolean("guard", true)) {
                    v.evaluateJavascript(GUARD_JS, null)
                }
                progress.visibility = View.VISIBLE
                reloadBtn.setImageResource(R.drawable.ic_stop)
                if (url != null && !url.startsWith("data:")) {
                    if (!urlBar.hasFocus()) urlBar.setText(url)
                    tabs.getOrNull(activeTab)?.url = url
                    updateSecurityBadge(url)
                }
                updateShieldUi()
                updateNavButtons()
            }

            override fun onPageFinished(v: WebView, url: String?) {
                isLoading = false
                progress.visibility = View.INVISIBLE
                reloadBtn.setImageResource(R.drawable.ic_reload)
                if (adsOn() && !isCurrentSitePaused()) {
                    if (prefs.getBoolean("guard", true)) {
                        v.evaluateJavascript(GUARD_JS, null)
                    }
                    if (prefs.getBoolean("cos", true)) {
                        v.evaluateJavascript(engine.cosmeticJs(pageHost), null)
                    }
                }
                if (darkWebOn()) {
                    v.evaluateJavascript(DARK_WEB_JS, null)
                }
                if (!url.isNullOrEmpty() && url.startsWith("http")) {
                    val title = (v.title ?: "").trim().ifEmpty { Uri.parse(url).host ?: url }
                    tabs.getOrNull(activeTab)?.let {
                        it.title = title.take(30)
                        it.url = url
                    }
                    saveTabs()
                    if (!isIncognito()) recordHistory(title, url)
                    updateSecurityBadge(url)
                }
                prefs.edit().putInt("total", totalBlocked.get()).apply()
                captureActiveTabPreview()
                updateShieldUi()
                updateNavButtons()
            }

            override fun onReceivedError(
                v: WebView,
                request: WebResourceRequest,
                error: android.webkit.WebResourceError
            ) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && request.isForMainFrame) {
                    val failing = request.url?.toString() ?: ""
                    val desc = error.description?.toString() ?: "Could not load page"
                    showThemedErrorPage(v, failing, desc)
                }
            }

            override fun onReceivedSslError(v: WebView, handler: SslErrorHandler, error: SslError) {
                runOnUiThread {
                    if (isFinishing) {
                        handler.cancel()
                        return@runOnUiThread
                    }
                    val reason = when (error.primaryError) {
                        SslError.SSL_EXPIRED -> "Certificate has expired."
                        SslError.SSL_NOTYETVALID -> "Certificate is not yet valid."
                        SslError.SSL_IDMISMATCH -> "Certificate hostname does not match this site."
                        SslError.SSL_UNTRUSTED -> "Certificate authority is not trusted."
                        SslError.SSL_DATE_INVALID -> "Certificate date is invalid."
                        else -> "Certificate failed verification."
                    }
                    val host = Uri.parse(error.url ?: "").host ?: "this site"
                    dialogBuilder()
                        .setTitle("Security warning")
                        .setMessage("$reason\nSite: $host\n\nGo back for safety?")
                        .setPositiveButton("Go back") { _, _ -> handler.cancel() }
                        .setNegativeButton("Proceed anyway") { _, _ -> handler.proceed() }
                        .setOnCancelListener { handler.cancel() }
                        .show()
                }
            }

            override fun onRenderProcessGone(v: WebView, detail: RenderProcessGoneDetail): Boolean {
                toast("Page ran out of memory — recovering browser.")
                try {
                    val parent = v.parent as? ViewGroup
                    val idx = parent?.indexOfChild(v) ?: -1
                    parent?.removeView(v)
                    v.destroy()
                    if (parent != null && idx >= 0) {
                        val fresh = WebView(this@MainActivity)
                        fresh.id = R.id.web
                        fresh.isFocusable = true
                        parent.addView(fresh, idx, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        web = fresh
                        setupWebView()
                    }
                } catch (_: Exception) {
                }
                switchScreen(Screen.HOME)
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(v: WebView, dialog: Boolean, gesture: Boolean, msg: Message): Boolean {
                val tmp = WebView(this@MainActivity).apply {
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                }
                tmp.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(t: WebView, r: WebResourceRequest): Boolean {
                        val u = r.url
                        val sc = u.scheme ?: ""
                        if (sc == "http" || sc == "https") {
                            val host = u.host ?: ""
                            if (adsOn() && !isCurrentSitePaused() && engine.isBlockedHost(host)) {
                                blockedPage.incrementAndGet()
                                totalBlocked.incrementAndGet()
                                blockedDomainsPage.add(host)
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
                if (p >= 20 && adsOn() && !isCurrentSitePaused() && prefs.getBoolean("guard", true)) {
                    v.evaluateJavascript(GUARD_JS, null)
                }
            }

            override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
                request.deny()
            }

            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult): Boolean {
                if (isFinishing) { result.cancel(); return true }
                dialogBuilder()
                    .setTitle(Uri.parse(url ?: "").host ?: "Prism Browser")
                    .setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult): Boolean {
                if (isFinishing) { result.cancel(); return true }
                dialogBuilder()
                    .setTitle(Uri.parse(url ?: "").host ?: "Prism Browser")
                    .setMessage(message ?: "")
                    .setPositiveButton("OK") { _, _ -> result.confirm() }
                    .setNegativeButton("Cancel") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult): Boolean {
                if (isFinishing) { result.cancel(); return true }
                val input = EditText(this@MainActivity).apply { setText(defaultValue ?: "") }
                dialogBuilder()
                    .setTitle(Uri.parse(url ?: "").host ?: "Prism Browser")
                    .setMessage(message ?: "")
                    .setView(input)
                    .setPositiveButton("OK") { _, _ -> result.confirm(input.text.toString()) }
                    .setNegativeButton("Cancel") { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            @Suppress("DEPRECATION")
            override fun onShowCustomView(v: View, cb: CustomViewCallback) {
                if (customView != null) {
                    cb.onCustomViewHidden()
                    return
                }
                stopCursorMove()
                hideKeyboard()
                customView = v
                customCb = cb
                cursor.visibility = View.GONE

                // Lock background layout focus so TV remote D-Pad never hits hidden sidebar/topbar
                val root = findViewById<ViewGroup>(R.id.root)
                rootViewDescendantFocus = root.descendantFocusability
                root.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS

                val decor = window.decorView as ViewGroup
                savedSystemUiFlags = decor.systemUiVisibility
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                decor.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )

                val container = FrameLayout(this@MainActivity).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    isFocusable = true
                    isFocusableInTouchMode = true
                }
                container.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

                val fsCursor = View(this@MainActivity).apply {
                    setBackgroundResource(R.drawable.cursor)
                    elevation = 32f
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    visibility = View.GONE
                }
                container.addView(fsCursor, FrameLayout.LayoutParams(dp(24), dp(24)))

                customContainer = container
                customCursor = fsCursor
                decor.addView(container, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                container.requestFocus()
                container.post {
                    cx = (container.width / 2f).coerceAtLeast(10f)
                    cy = (container.height / 2f).coerceAtLeast(10f)
                    fsCursor.translationX = cx
                    fsCursor.translationY = cy
                }
            }

            @Suppress("DEPRECATION")
            override fun onHideCustomView() {
                if (customView == null && customContainer == null) return
                stopCursorMove()
                mainHandler.removeCallbacks(hideFullscreenCursorRunnable)
                val decor = window.decorView as? ViewGroup
                customContainer?.let { decor?.removeView(it) }
                customContainer = null
                customCursor = null
                customView = null
                customCb?.onCustomViewHidden()
                customCb = null

                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                decor?.systemUiVisibility = savedSystemUiFlags

                val root = findViewById<ViewGroup>(R.id.root)
                root.descendantFocusability = rootViewDescendantFocus
                if (currentScreen == Screen.BROWSE) {
                    web.requestFocus()
                    cursor.visibility = View.VISIBLE
                }
            }
        }

        web.onFocusChangeListener = View.OnFocusChangeListener { _, f ->
            if (!f) stopCursorMove()
            cursor.visibility = if (f && currentScreen == Screen.BROWSE && customView == null) View.VISIBLE else View.GONE
        }
    }

    private fun showThemedErrorPage(v: WebView, failingUrl: String, reason: String) {
        val bgHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptBg))
        val surfaceHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptSurface))
        val inkHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptInk))
        val muteHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptMute))
        val safeUrl = failingUrl.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
        val safeReason = reason.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val html = """
            <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
            <style>
              body{margin:0;background:$bgHex;color:$inkHex;font-family:system-ui,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;padding:24px;box-sizing:border-box}
              .card{background:$surfaceHex;border:1px solid rgba(128,128,128,.25);border-radius:16px;max-width:540px;width:100%;padding:28px;text-align:center}
              h2{margin:0 0 8px;font-size:22px}
              p{margin:6px 0;color:$muteHex;font-size:14px;word-break:break-word}
              a{display:inline-block;margin-top:18px;background:$inkHex;color:$bgHex;text-decoration:none;font-weight:700;padding:10px 22px;border-radius:10px;font-size:14px}
            </style></head><body><div class="card">
              <h2>Can't reach this page</h2>
              <p>$safeUrl</p>
              <p>$safeReason</p>
              <a href="$safeUrl">Retry</a>
            </div></body></html>
        """.trimIndent()
        runOnUiThread {
            if (!isFinishing && !isDestroyed) {
                v.loadDataWithBaseURL(null, html, "text/html", "utf-8", failingUrl)
            }
        }
    }

    private fun toggleScrollMode() {
        scrollMode = !scrollMode
        stopCursorMove()
        topModeBtn.text = if (scrollMode) "⇅" else "↖"
        cursor.visibility = if (!scrollMode && web.hasFocus() && currentScreen == Screen.BROWSE && customView == null) View.VISIBLE else View.GONE
        toast(if (scrollMode) "Direct Scroll mode (D-Pad scrolls page)" else "Cursor mode (D-Pad moves pointer)")
    }

    private fun togglePageMute() {
        pageMuted = !pageMuted
        val mutedJs = if (pageMuted) "true" else "false"
        web.evaluateJavascript(
            "(function(){document.querySelectorAll('video,audio').forEach(function(m){m.muted=$mutedJs;});})();",
            null
        )
        toast(if (pageMuted) "Tab muted" else "Tab unmuted")
    }

    private fun toggleReaderMode() {
        readerModeOn = !readerModeOn
        if (!readerModeOn) {
            web.evaluateJavascript(
                "(function(){var r=document.getElementById('prism-reader');if(r)r.remove();})();",
                null
            )
            toast("Exited Reader mode")
            return
        }
        val bgHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptBg))
        val inkHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptInk))
        val muteHex = String.format("#%06X", 0xFFFFFF and themeColor(R.attr.ptMute))
        web.evaluateJavascript(
            "(function(){try{if(document.getElementById('prism-reader'))return;" +
                "var src=document.querySelector('article,main,[role=main]')||document.body;" +
                "var t=(document.title||'').trim();" +
                "var txt=(src.innerText||'').split(/\\n+/).filter(function(l){return l.trim().length>25;});" +
                "var ov=document.createElement('div');ov.id='prism-reader';" +
                "ov.style.cssText='position:fixed;inset:0;z-index:2147483647;overflow:auto;background:$bgHex;color:$inkHex;padding:48px 14%;font:20px/1.65 system-ui,sans-serif;box-sizing:border-box';" +
                "var h=document.createElement('h1');h.textContent=t;h.style.cssText='margin:0 0 24px;font-size:30px;line-height:1.25';ov.appendChild(h);" +
                "if(txt.length===0){var p=document.createElement('p');p.textContent='No article text detected on this page.';p.style.color='$muteHex';ov.appendChild(p);}" +
                "else{txt.forEach(function(line){var p=document.createElement('p');p.textContent=line.trim();p.style.margin='0 0 18px';ov.appendChild(p);});}" +
                "document.body.appendChild(ov);}catch(e){}})();",
            null
        )
        toast("Reader mode enabled")
    }

    private fun hardReload() {
        val u = web.url ?: ""
        if (u.isNotEmpty() && u.startsWith("http")) {
            web.clearCache(false)
            web.loadUrl(u)
            toast("Hard reloading…")
        } else {
            web.reload()
        }
    }

    private fun reopenLastClosedTab() {
        val last = lastClosedTab ?: return toast("No closed tab to reopen")
        if (tabs.size >= MAX_TABS) return toast("Maximum $MAX_TABS tabs reached")
        lastClosedTab = null
        tabs.add(last)
        activeTab = tabs.lastIndex
        saveTabs()
        updateBadges()
        applyPrivacyModeForActiveTab()
        loadUrlOrSearch(last.url)
        toast("Reopened \"${last.title}\"")
    }

    private fun setupTopBar() {
        backBtn.setOnClickListener { goBackInWeb() }
        forwardBtn.setOnClickListener { if (web.canGoForward()) web.goForward() }
        reloadBtn.setOnClickListener { if (isLoading) web.stopLoading() else web.reload() }
        reloadBtn.setOnLongClickListener {
            hardReload()
            true
        }
        topModeBtn.setOnClickListener { toggleScrollMode() }
        urlClearBtn.setOnClickListener {
            urlBar.setText("")
            urlBar.requestFocus()
        }
        urlBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                urlClearBtn.visibility = if (urlBar.hasFocus() && !s.isNullOrEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        urlBar.setOnFocusChangeListener { _, hasFocus ->
            urlClearBtn.visibility = if (hasFocus && !urlBar.text.isNullOrEmpty()) View.VISIBLE else View.GONE
            if (hasFocus) urlSecurityBadge.visibility = View.GONE else updateSecurityBadge(web.url)
        }
        topShieldBtn.setOnClickListener { showShieldPopup() }
        topShieldBtn.setOnLongClickListener {
            val next = !adsOn()
            prefs.edit().putBoolean("ads", next).apply()
            swAds.isChecked = next
            updateShieldUi()
            toast(if (next) "Shield enabled" else "Shield disabled")
            true
        }
        topTabsBtn.setOnClickListener { switchScreen(Screen.TABS) }
        findViewById<ImageButton>(R.id.voiceBtn).setOnClickListener { launchVoiceSearch() }
        findViewById<ImageButton>(R.id.starBtn).setOnClickListener { addCurrentBookmark() }
        moreBtn.setOnClickListener { showMoreMenu(it) }
        urlBar.setOnEditorActionListener { v, a, _ ->
            if (a == EditorInfo.IME_ACTION_GO || a == EditorInfo.IME_NULL) {
                loadUrlOrSearch(v.text.toString())
                true
            } else {
                false
            }
        }
    }

    private fun showShieldPopup() {
        val on = adsOn()
        val paused = isCurrentSitePaused()
        val reg = FilterEngine.regDomain(pageHost)
        val count = blockedPage.get()
        val total = totalBlocked.get()
        val updatedLabel = formatUpdatedTs()

        val statusTitle = when {
            !on -> "Shield OFF"
            paused && reg.isNotEmpty() -> "Shield paused on $reg"
            else -> "Shield ON  •  $count blocked here"
        }

        val options = ArrayList<String>()
        val actions = ArrayList<() -> Unit>()

        options.add(if (on) "Turn Shield OFF globally" else "Turn Shield ON globally")
        actions.add {
            val next = !adsOn()
            prefs.edit().putBoolean("ads", next).apply()
            swAds.isChecked = next
            updateShieldUi()
            toast(if (next) "Shield enabled" else "Shield disabled")
            if (!web.url.isNullOrEmpty()) web.reload()
        }

        if (reg.isNotEmpty()) {
            options.add(if (paused) "Resume Shield on $reg" else "Pause Shield on $reg")
            actions.add {
                if (paused) pausedSites.remove(reg) else pausedSites.add(reg)
                prefs.edit().putStringSet("pausedSites", HashSet(pausedSites)).apply()
                updateShieldUi()
                toast(if (paused) "Shield resumed on $reg" else "Shield paused on $reg")
                if (!web.url.isNullOrEmpty()) web.reload()
            }
            options.add("Reset & hard reload $reg")
            actions.add {
                WebStorage.getInstance().deleteOrigin("https://$pageHost")
                WebStorage.getInstance().deleteOrigin("http://$pageHost")
                hardReload()
            }
        }

        options.add("Update Shield filters (${engine.count()} rules • $updatedLabel)")
        actions.add { loadFilterLists(true) }

        options.add("Open full Shield panel ($total blocked total)")
        actions.add { switchScreen(Screen.SHIELD) }

        dialogBuilder()
            .setTitle(statusTitle)
            .setItems(options.toTypedArray()) { _, which -> actions[which]() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showMoreMenu(anchor: View) {
        val on = adsOn() && !isCurrentSitePaused()
        val menu = androidx.appcompat.widget.PopupMenu(this, anchor)
        menu.menu.add(0, 1, 1, "New tab")
        menu.menu.add(0, 2, 2, "New private tab")
        if (lastClosedTab != null) menu.menu.add(0, 14, 3, "Reopen closed tab")
        menu.menu.add(0, 12, 4, "Shield  (${if (on) "ON • ${blockedPage.get()}" else "OFF"})")
        menu.menu.add(0, 15, 5, if (scrollMode) "Switch to Cursor mode" else "Switch to Scroll mode")
        menu.menu.add(0, 16, 6, if (readerModeOn) "Exit Reader mode" else "Reader mode")
        menu.menu.add(0, 17, 7, if (pageMuted) "Unmute tab" else "Mute tab")
        menu.menu.add(0, 3, 8, "Find in page")
        menu.menu.add(0, 4, 9, "Zoom  (${zoomPercent}%)")
        menu.menu.add(0, 5, 10, "Desktop site").apply {
            isCheckable = true
            isChecked = desktopMode()
        }
        menu.menu.add(0, 6, 11, "Darken bright sites").apply {
            isCheckable = true
            isChecked = darkWebOn()
        }
        menu.menu.add(0, 18, 12, "Hard reload")
        menu.menu.add(0, 7, 13, "Downloads")
        menu.menu.add(0, 8, 14, "History")
        menu.menu.add(0, 9, 15, "Copy page URL")
        menu.menu.add(0, 10, 16, if (navRail.visibility == View.VISIBLE) "Hide sidebar" else "Show sidebar")
        menu.menu.add(0, 11, 17, "Settings")
        menu.menu.add(0, 13, 18, "Exit Prism Browser")

        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> createNewTab(false)
                2 -> createNewTab(true)
                14 -> reopenLastClosedTab()
                12 -> showShieldPopup()
                15 -> toggleScrollMode()
                16 -> toggleReaderMode()
                17 -> togglePageMute()
                18 -> hardReload()
                3 -> openFindBar()
                4 -> openZoomBar()
                5 -> {
                    val next = !desktopMode()
                    prefs.edit().putBoolean("desktop", next).apply()
                    swDesktop.isChecked = next
                    web.settings.userAgentString = activeUa()
                    if (!web.url.isNullOrEmpty()) web.reload()
                }
                6 -> {
                    val next = !darkWebOn()
                    prefs.edit().putBoolean("darkWeb", next).apply()
                    swDarkWeb.isChecked = next
                    if (!web.url.isNullOrEmpty()) web.reload()
                }
                7 -> switchScreen(Screen.DOWNLOADS)
                8 -> switchScreen(Screen.HISTORY)
                9 -> {
                    val u = web.url ?: ""
                    if (u.isNotEmpty()) {
                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("URL", u))
                        toast("URL copied")
                    } else toast("No page URL yet")
                }
                10 -> toggleRail()
                11 -> switchScreen(Screen.SETTINGS)
                13 -> confirmExit()
            }
            true
        }
        menu.show()
    }

    private fun openZoomBar() {
        findBar.visibility = View.GONE
        zoomBarLabel.text = "$zoomPercent%"
        zoomBar.visibility = View.VISIBLE
        findViewById<View>(R.id.zoomBarIn).requestFocus()
    }

    private fun closeZoomBar() {
        zoomBar.visibility = View.GONE
        web.requestFocus()
    }

    private fun toggleRail() {
        val next = if (navRail.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        navRail.visibility = next
        railDivider.visibility = next
        if (next == View.VISIBLE) railHome.requestFocus()
        else if (currentScreen == Screen.BROWSE) web.requestFocus()
    }

    private fun showAddPinDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(18)
            setPadding(pad, dp(10), pad, 0)
        }
        val nameInput = EditText(this).apply {
            hint = "Site name (e.g. YouTube)"
            isSingleLine = true
        }
        val urlInput = EditText(this).apply {
            hint = "https://example.com"
            isSingleLine = true
        }
        box.addView(nameInput)
        box.addView(urlInput)
        dialogBuilder()
            .setTitle("Pin a site")
            .setView(box)
            .setPositiveButton("Pin") { _, _ ->
                val rawUrl = urlInput.text.toString().trim()
                if (rawUrl.isEmpty()) {
                    toast("Enter a website URL")
                    return@setPositiveButton
                }
                val finalUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
                val host = Uri.parse(finalUrl).host?.removePrefix("www.") ?: finalUrl
                val name = nameInput.text.toString().trim().ifEmpty { host }.take(20)
                if (bookmarks.any { it.url.equals(finalUrl, ignoreCase = true) }) {
                    toast("Already pinned")
                } else {
                    bookmarks.add(Bookmark(name, finalUrl))
                    saveBookmarks()
                    bookmarksAdapter.notifyDataSetChanged()
                    toast("Pinned \"$name\"")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupHomeControls() {
        findViewById<Button>(R.id.homeGoBtn).setOnClickListener { loadUrlOrSearch(homeSearch.text.toString()) }
        findViewById<ImageButton>(R.id.homeVoiceBtn).setOnClickListener { launchVoiceSearch() }
        homeSearchClearBtn.setOnClickListener {
            homeSearch.setText("")
            homeSearch.requestFocus()
        }
        homeSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                homeSearchClearBtn.visibility = if (!s.isNullOrEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        homePasteGoBtn.setOnClickListener {
            val clip = readClipboardText()
            if (clip.isNotEmpty()) loadUrlOrSearch(clip)
        }
        val chipIds = listOf(
            R.id.chipDotCom to ".com",
            R.id.chipDotIn to ".in",
            R.id.chipDotOrg to ".org",
            R.id.chipDotNet to ".net"
        )
        chipIds.forEach { (id, suffix) ->
            findViewById<View>(id).setOnClickListener {
                val cur = homeSearch.text.toString()
                homeSearch.setText(cur + suffix)
                homeSearch.setSelection(homeSearch.text.length)
                homeSearch.requestFocus()
            }
        }
        findViewById<View>(R.id.homeAddPinBtn).setOnClickListener { showAddPinDialog() }
        homeSearch.setOnEditorActionListener { v, a, _ ->
            if (a == EditorInfo.IME_ACTION_GO || a == EditorInfo.IME_NULL) {
                loadUrlOrSearch(v.text.toString())
                true
            } else {
                false
            }
        }
        findViewById<Button>(R.id.newTabBtn).setOnClickListener { createNewTab(false) }
        findViewById<Button>(R.id.newIncognitoBtn).setOnClickListener { createNewTab(true) }
        reopenTabBtn.setOnClickListener { reopenLastClosedTab() }
        closeAllRegularBtn.setOnClickListener {
            val keep = tabs.filter { it.incognito }
            tabs.filter { !it.incognito }.forEach { t ->
                try { t.preview?.takeIf { !it.isRecycled }?.recycle() } catch (_: Exception) {}
                t.preview = null
            }
            tabs.clear()
            tabs.addAll(keep)
            tabs.add(0, TabItem("Home", ""))
            activeTab = 0
            saveTabs()
            updateBadges()
            applyPrivacyModeForActiveTab()
            refreshTabsUi()
            toast("Closed all regular tabs")
            findViewById<View>(R.id.newTabBtn).requestFocus()
        }
        closeAllPrivateBtn.setOnClickListener {
            val privTabs = tabs.filter { it.incognito }
            if (privTabs.isEmpty()) return@setOnClickListener
            privTabs.forEach { t ->
                try { t.preview?.takeIf { !it.isRecycled }?.recycle() } catch (_: Exception) {}
                t.preview = null
            }
            tabs.removeAll { it.incognito }
            if (tabs.isEmpty()) tabs.add(TabItem("Home", ""))
            activeTab = activeTab.coerceAtMost(tabs.lastIndex)
            web.clearCache(false)
            saveTabs()
            updateBadges()
            applyPrivacyModeForActiveTab()
            refreshTabsUi()
            toast("Closed all private tabs")
            findViewById<View>(R.id.newTabBtn).requestFocus()
        }
        homeUpdateBanner.setOnClickListener {
            latestReleaseUrl?.let { loadUrlOrSearch(it) }
        }
    }

    private fun setupDownloadsControls() {
        findViewById<Button>(R.id.dlClearDoneBtn).setOnClickListener { downloader.clearCompleted() }
        val startDl = {
            val raw = dlUrlInput.text.toString().trim()
            if (raw.startsWith("http://") || raw.startsWith("https://")) {
                confirmDownload(raw, activeUa(), null, null)
                dlUrlInput.setText("")
            } else {
                toast("Enter a valid http:// or https:// file URL")
            }
        }
        findViewById<Button>(R.id.dlStartBtn).setOnClickListener { startDl() }
        dlUrlInput.setOnEditorActionListener { _, a, _ ->
            if (a == EditorInfo.IME_ACTION_GO || a == EditorInfo.IME_NULL) {
                startDl()
                true
            } else {
                false
            }
        }
    }

    private fun setupHistoryControls() {
        findViewById<Button>(R.id.histClearAllBtn).setOnClickListener {
            history.clear()
            saveHistory()
            web.clearHistory()
            refreshHistoryFilter("")
            toast("History cleared")
        }
        histClearBtn.setOnClickListener {
            histSearch.setText("")
            histSearch.requestFocus()
        }
        histSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString() ?: ""
                histClearBtn.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                refreshHistoryFilter(q)
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun setZoomExact(target: Int) {
        zoomPercent = target.coerceIn(70, 180)
        web.settings.textZoom = zoomPercent
        prefs.edit().putInt("zoom", zoomPercent).apply()
        zoomBarLabel.text = "$zoomPercent%"
    }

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
        findViewById<Button>(R.id.findClose).setOnClickListener {
            findBar.visibility = View.GONE
            web.clearMatches()
            findInput.setText("")
            findCount.text = "0/0"
            web.requestFocus()
        }
        findViewById<Button>(R.id.zoomBarOut).setOnClickListener { changeZoom(-10) }
        findViewById<Button>(R.id.zoomBarIn).setOnClickListener { changeZoom(10) }
        findViewById<Button>(R.id.zoomPreset85).setOnClickListener { setZoomExact(85) }
        findViewById<Button>(R.id.zoomPreset100).setOnClickListener { setZoomExact(100) }
        findViewById<Button>(R.id.zoomPreset125).setOnClickListener { setZoomExact(125) }
        findViewById<Button>(R.id.zoomPreset150).setOnClickListener { setZoomExact(150) }
        findViewById<Button>(R.id.zoomBarReset).setOnClickListener { setZoomExact(100) }
        findViewById<Button>(R.id.zoomBarClose).setOnClickListener { closeZoomBar() }
    }

    private fun openFindBar() {
        findBar.visibility = View.VISIBLE
        findCount.text = "0/0"
        findInput.requestFocus()
    }

    private fun applySwitchThemeTints() {
        val accent = themeColor(R.attr.ptAccent)
        val hairline = themeColor(R.attr.ptHairline)
        val mute = themeColor(R.attr.ptMute)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        val thumbColors = android.content.res.ColorStateList(states, intArrayOf(accent, mute))
        val trackColors = android.content.res.ColorStateList(
            states,
            intArrayOf(androidx.core.graphics.ColorUtils.setAlphaComponent(accent, 110), hairline)
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            listOf(
                swAds, swSite, swCos, swGuard, swStrictRedirect,
                swDarkWeb, swDesktop, swAutoHide, swRestoreTabs,
                swAskDownload, swJs, swThirdCookies, swBlockImages
            ).forEach { sw ->
                try {
                    sw.thumbTintList = thumbColors
                    sw.trackTintList = trackColors
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun setupShieldAndSettings() {
        applySwitchThemeTints()
        swAds.isChecked = adsOn()
        swCos.isChecked = prefs.getBoolean("cos", true)
        swGuard.isChecked = prefs.getBoolean("guard", true)
        swStrictRedirect.isChecked = prefs.getBoolean("strictRedirect", false)
        swDarkWeb.isChecked = darkWebOn()
        swDesktop.isChecked = desktopMode()
        swAutoHide.isChecked = autoHideRail()
        swRestoreTabs.isChecked = restoreTabsOnLaunch()
        swAskDownload.isChecked = askDownloadOn()
        swJs.isChecked = jsOn()
        swThirdCookies.isChecked = thirdCookiesOn()
        swBlockImages.isChecked = blockImagesOn()

        swAds.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("ads", on).apply()
            updateShieldUi()
        }
        swSite.setOnCheckedChangeListener { _, paused ->
            if (updatingSiteSwitch) return@setOnCheckedChangeListener
            val reg = FilterEngine.regDomain(pageHost)
            if (reg.isNotEmpty()) {
                if (paused) pausedSites.add(reg) else pausedSites.remove(reg)
                prefs.edit().putStringSet("pausedSites", HashSet(pausedSites)).apply()
                updateShieldUi()
            }
        }
        swCos.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("cos", on).apply() }
        swGuard.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("guard", on).apply() }
        swStrictRedirect.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("strictRedirect", on).apply() }
        swDarkWeb.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("darkWeb", on).apply()
            if (!web.url.isNullOrEmpty()) web.reload()
        }
        swDesktop.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("desktop", on).apply()
            web.settings.userAgentString = activeUa()
            if (!web.url.isNullOrEmpty()) web.reload()
            toast(if (on) "Desktop mode enabled" else "Mobile mode enabled")
        }
        swAutoHide.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("autoHideRail", on).apply() }
        swRestoreTabs.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("restoreTabs", on).apply() }
        swAskDownload.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("askDownload", on).apply() }
        swJs.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("jsEnabled", on).apply()
            web.settings.javaScriptEnabled = on
            if (!web.url.isNullOrEmpty()) web.reload()
            toast(if (on) "JavaScript enabled" else "JavaScript disabled")
        }
        swThirdCookies.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("thirdCookies", on).apply()
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, on)
        }
        swBlockImages.setOnCheckedChangeListener { _, on ->
            prefs.edit().putBoolean("blockImages", on).apply()
            web.settings.loadsImagesAutomatically = !on
            if (!web.url.isNullOrEmpty()) web.reload()
            toast(if (on) "Images blocked (Data Saver)" else "Images enabled")
        }

        findViewById<Button>(R.id.updateListsBtn).setOnClickListener {
            toast("Updating filter lists…")
            loadFilterLists(true)
        }
        managePausedBtn.setOnClickListener { showPausedSitesDialog() }
        pickThemeBtn.setOnClickListener { showThemeDialog() }
        pickSearchBtn.setOnClickListener { showSearchEngineDialog() }
        pickCursorSpeedBtn.setOnClickListener { showCursorSpeedDialog() }
        findViewById<Button>(R.id.pickDnsBtn).setOnClickListener { showDnsDialog() }
        findViewById<Button>(R.id.clearCacheBtn).setOnClickListener {
            web.clearCache(true)
            favicons.clear()
            cacheDir.listFiles()?.forEach { f ->
                if (f.name != "favicons") f.deleteRecursively()
            }
            refreshSettingsUi()
            toast("Cache cleared")
        }
        findViewById<Button>(R.id.clearAllBtn).setOnClickListener { confirmClearAllData() }
        findViewById<Button>(R.id.resetTilesBtn).setOnClickListener {
            bookmarks.clear()
            bookmarks.addAll(DEFAULT_SITES)
            saveBookmarks()
            bookmarksAdapter.notifyDataSetChanged()
            toast("Pinned sites reset")
        }
        findViewById<Button>(R.id.resetSettingsBtn).setOnClickListener { confirmResetSettings() }
        findViewById<Button>(R.id.checkUpdateBtn).setOnClickListener { checkForUpdates(silent = false) }
        dnsGrantHint.text = "Grant once via ADB to switch system Private DNS:\nadb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
    }

    private fun refreshSettingsUi() {
        val themeIdx = prefs.getInt("themeIdx", 0).coerceIn(0, THEMES.lastIndex)
        pickThemeBtn.text = "Theme: ${THEMES[themeIdx].first}"
        pickSearchBtn.text = "Search engine: ${searchPreset().name}"
        pickCursorSpeedBtn.text = "Cursor speed: ${cursorSpeedPair().first}"
        dnsStateText.text = "Current system DNS: ${currentDns()}"
        Thread {
            val cacheMb = dirSize(cacheDir) / (1024f * 1024f)
            val listMb = dirSize(filesDir) / (1024f * 1024f)
            val dlMb = dirSize(downloader.downloadDir()) / (1024f * 1024f)
            runOnUiThread {
                storageInfo.text = String.format(
                    Locale.US,
                    "Cache: %.1f MB  •  Filters: %.1f MB  •  Downloads: %.1f MB",
                    cacheMb, listMb, dlMb
                )
            }
        }.start()
    }

    private fun showPausedSitesDialog() {
        if (pausedSites.isEmpty()) {
            toast("No paused sites")
            return
        }
        val list = pausedSites.toList().sorted()
        dialogBuilder()
            .setTitle("Paused sites (${list.size})")
            .setItems(list.toTypedArray()) { _, idx ->
                val domain = list[idx]
                pausedSites.remove(domain)
                prefs.edit().putStringSet("pausedSites", HashSet(pausedSites)).apply()
                updateShieldUi()
                toast("Shield resumed on $domain")
            }
            .setNeutralButton("Resume all") { _, _ ->
                pausedSites.clear()
                prefs.edit().putStringSet("pausedSites", emptySet()).apply()
                updateShieldUi()
                toast("Shield resumed on all sites")
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showCursorSpeedDialog() {
        val names = CURSOR_SPEEDS.map { it.first }.toTypedArray()
        val cur = prefs.getInt("cursorSpeed", 1).coerceIn(0, CURSOR_SPEEDS.lastIndex)
        dialogBuilder()
            .setTitle("Cursor speed")
            .setSingleChoiceItems(names, cur) { d, idx ->
                prefs.edit().putInt("cursorSpeed", idx).apply()
                pickCursorSpeedBtn.text = "Cursor speed: ${CURSOR_SPEEDS[idx].first}"
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmResetSettings() {
        dialogBuilder()
            .setTitle("Reset all settings?")
            .setMessage("Restores default theme, search engine, zoom, cursor speed, and privacy toggles. Bookmarks and downloads are kept.")
            .setPositiveButton("Reset") { _, _ ->
                val savedBm = prefs.getString("bookmarks", null)
                val savedHist = prefs.getString("history", null)
                val savedTabs = prefs.getString("tabs", null)
                prefs.edit().clear().apply {
                    if (savedBm != null) putString("bookmarks", savedBm)
                    if (savedHist != null) putString("history", savedHist)
                    if (savedTabs != null) putString("tabs", savedTabs)
                }.apply()
                pausedSites.clear()
                recreate()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showThemeDialog() {
        val names = THEMES.map { it.first }.toTypedArray()
        val cur = prefs.getInt("themeIdx", 0).coerceIn(0, THEMES.lastIndex)
        dialogBuilder()
            .setTitle("Choose theme")
            .setSingleChoiceItems(names, cur) { d, idx ->
                d.dismiss()
                if (idx != cur) {
                    prefs.edit().putInt("themeIdx", idx).apply()
                    recreate()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSearchEngineDialog() {
        val names = SEARCH_PRESETS.map { it.name }.toTypedArray()
        val cur = prefs.getInt("searchIdx", 0).coerceIn(0, SEARCH_PRESETS.lastIndex)
        dialogBuilder()
            .setTitle("Default search engine")
            .setSingleChoiceItems(names, cur) { d, idx ->
                prefs.edit().putInt("searchIdx", idx).apply()
                pickSearchBtn.text = "Search engine: ${SEARCH_PRESETS[idx].name}"
                updateClockAndGreeting()
                d.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDnsDialog() {
        val names = DNS_PRESETS.map { it.first }.toTypedArray()
        val cur = prefs.getInt("dnsIdx", 0).coerceIn(0, DNS_PRESETS.lastIndex)
        dialogBuilder()
            .setTitle("Private DNS")
            .setSingleChoiceItems(names, cur) { d, idx ->
                d.dismiss()
                val (_, value) = DNS_PRESETS[idx]
                if (value == "custom") {
                    val input = EditText(this).apply {
                        hint = "dns.adguard-dns.com"
                        setText(prefs.getString("customDns", ""))
                    }
                    dialogBuilder()
                        .setTitle("Custom DNS hostname")
                        .setView(input)
                        .setPositiveButton("Apply") { _, _ ->
                            val clean = input.text.toString().trim()
                                .removePrefix("https://").removePrefix("http://")
                                .substringBefore('/').lowercase(Locale.ROOT)
                            if (!DNS_HOST_REGEX.matches(clean)) {
                                toast("Invalid DNS hostname")
                            } else {
                                prefs.edit().putInt("dnsIdx", idx).putString("customDns", clean).apply()
                                applyDnsValue(clean)
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else {
                    prefs.edit().putInt("dnsIdx", idx).apply()
                    applyDnsValue(value)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun applyDnsValue(hostname: String) {
        try {
            when {
                hostname.isEmpty() -> Settings.Global.putString(contentResolver, "private_dns_mode", "opportunistic")
                hostname == "off" -> Settings.Global.putString(contentResolver, "private_dns_mode", "off")
                else -> {
                    Settings.Global.putString(contentResolver, "private_dns_mode", "hostname")
                    Settings.Global.putString(contentResolver, "private_dns_specifier", hostname)
                }
            }
            dnsGrantHint.visibility = View.GONE
            toast("DNS set to ${currentDns()}")
        } catch (_: SecurityException) {
            dnsGrantHint.visibility = View.VISIBLE
            toast("ADB permission needed (shown below)")
        }
        dnsStateText.text = "Current system DNS: ${currentDns()}"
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

    private fun changeZoom(delta: Int) {
        zoomPercent = (zoomPercent + delta).coerceIn(70, 180)
        web.settings.textZoom = zoomPercent
        prefs.edit().putInt("zoom", zoomPercent).apply()
        zoomBarLabel.text = "$zoomPercent%"
    }

    private fun launchVoiceSearch() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search Prism Browser")
            }
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            toast("Voice search is not available on this TV")
        }
    }

    private fun confirmDownload(url: String, ua: String, cd: String?, mime: String?) {
        if (!askDownloadOn()) {
            downloader.enqueue(url, ua, cd, mime)
            toast("Download started")
            switchScreen(Screen.DOWNLOADS)
            return
        }
        val host = Uri.parse(url).host ?: "website"
        dialogBuilder()
            .setTitle("Download file?")
            .setMessage("Download from $host into Prism Browser Downloads?")
            .setPositiveButton("Download") { _, _ ->
                downloader.enqueue(url, ua, cd, mime)
                toast("Download started — view in Downloads tab")
                switchScreen(Screen.DOWNLOADS)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun onDownloadsChanged() {
        val count = downloader.items.size
        if (count != lastDlCount) {
            lastDlCount = count
            downloadsAdapter.notifyDataSetChanged()
        } else {
            downloader.items.forEachIndexed { idx, item ->
                if (item.status == DownloadStatus.DOWNLOADING) {
                    downloadsAdapter.notifyItemChanged(idx)
                }
            }
        }
        dlEmptyText.visibility = if (count == 0) View.VISIBLE else View.GONE
        val active = downloader.activeCount()
        railDlBadge.visibility = if (active > 0) View.VISIBLE else View.GONE
        railDlBadge.text = active.toString()
    }

    private fun applyPrivacyModeForActiveTab() {
        val priv = isIncognito()
        web.settings.cacheMode = if (priv) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        CookieManager.getInstance().setAcceptCookie(!priv)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, if (priv) false else thirdCookiesOn())
    }

    private fun createNewTab(incognito: Boolean) {
        if (tabs.size >= MAX_TABS) {
            toast("Maximum $MAX_TABS tabs reached")
            return
        }
        if (currentScreen == Screen.BROWSE) captureActiveTabPreview()
        tabs.add(TabItem(if (incognito) "Private Tab" else "Home", "", incognito))
        activeTab = tabs.lastIndex
        saveTabs()
        updateBadges()
        applyPrivacyModeForActiveTab()
        switchScreen(Screen.HOME)
        railHome.requestFocus()
        if (incognito) {
            dialogBuilder()
                .setTitle("Private tab limits")
                .setMessage(
                    "History is not saved, cookies are disabled, and caching is turned off while in a private tab.\n\n" +
                        "Note: Android's system WebView shares one underlying storage process across tabs on most TVs, so some site storage may still persist until you clear data in Settings."
                )
                .setPositiveButton("Got it", null)
                .show()
        } else {
            toast("Opened new tab")
        }
    }

    private fun loadUrlOrSearch(input: String) {
        val q = input.trim()
        if (q.isEmpty()) return
        val low = q.lowercase(Locale.ROOT)
        if (low.startsWith("javascript:") || low.startsWith("file://") || low.startsWith("content://")) {
            toast("Blocked unsupported URL scheme")
            return
        }
        val u = when {
            low.startsWith("http://") || low.startsWith("https://") -> q
            !q.contains(" ") && q.contains(".") -> "https://$q"
            else -> searchPreset().queryPrefix + URLEncoder.encode(q, "UTF-8")
        }
        userNavUntil = SystemClock.uptimeMillis() + 8000
        hideKeyboard()
        urlBar.setText(u)
        homeSearch.setText("")
        findBar.visibility = View.GONE
        applyPrivacyModeForActiveTab()
        tabs.getOrNull(activeTab)?.let {
            it.url = u
            it.title = Uri.parse(u).host?.removePrefix("www.") ?: u
        }
        saveTabs()
        switchScreen(Screen.BROWSE)
        web.loadUrl(u)
        web.post {
            if (cx <= 10f && cy <= 10f) {
                cx = (web.width / 2f).coerceAtLeast(10f)
                cy = (web.height / 2f).coerceAtLeast(10f)
            } else {
                cx = cx.coerceIn(0f, (web.width - dp(4)).toFloat().coerceAtLeast(0f))
                cy = cy.coerceIn(0f, (web.height - dp(4)).toFloat().coerceAtLeast(0f))
            }
            moveCursor()
        }
        updateNavButtons()
    }

    private fun hideKeyboard() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val token = currentFocus?.windowToken ?: web.windowToken
            if (token != null) imm?.hideSoftInputFromWindow(token, 0)
        } catch (_: Exception) {
        }
    }

    private fun updateBadges() {
        val tabStr = tabs.size.toString()
        railTabsBadge.text = tabStr
        topTabsBtn.text = tabStr
        railShieldBadge.text = blockedPage.get().toString()
    }

    private fun updateNavButtons() {
        backBtn.alpha = if (web.canGoBack()) 1f else 0.4f
        forwardBtn.alpha = if (web.canGoForward()) 1f else 0.4f
    }

    private fun updateShieldUi() {
        val on = adsOn()
        val paused = isCurrentSitePaused()
        val count = blockedPage.get()
        val active = on && !paused
        val badgeColor = themeColor(if (active) R.attr.ptGood else R.attr.ptWarn)

        railShieldBadge.text = if (!active) "OFF" else count.toString()
        railShieldBadge.setTextColor(badgeColor)

        topShieldIcon.setColorFilter(badgeColor)
        topShieldCount.text = when {
            !on -> "Off"
            paused -> "Off"
            else -> count.toString()
        }
        topShieldCount.setTextColor(themeColor(R.attr.ptInk))

        managePausedBtn.text = "Paused sites (${pausedSites.size})"

        shieldSummary.text = "${if (on) "Shield ON" else "Shield OFF"}  •  ${engine.count()} rules  •  ${totalBlocked.get()} blocked  •  ${formatUpdatedTs()}"
        shieldSummary.setTextColor(badgeColor)

        val reg = FilterEngine.regDomain(pageHost)
        if (reg.isNotEmpty()) {
            swSite.visibility = View.VISIBLE
            updatingSiteSwitch = true
            swSite.text = "Pause shield on $reg"
            swSite.isChecked = paused
            updatingSiteSwitch = false
        } else {
            swSite.visibility = View.GONE
        }

        val logCopy = synchronized(blockedDomainsPage) { blockedDomainsPage.toList() }
        blockedLogText.text = if (logCopy.isEmpty()) {
            "No blocked domains recorded on this page yet."
        } else {
            logCopy.joinToString("\n") { "•  $it" }
        }
    }

    private fun formatUpdatedTs(): String {
        val ts = prefs.getLong("listsUpdatedTs", 0L)
        if (ts <= 0L) return "Built-in rules"
        return "Updated " + SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ts))
    }

    private fun updateClockAndGreeting() {
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        homeGreet.text = when {
            h < 12 -> "Good morning"
            h < 18 -> "Good afternoon"
            else -> "Good evening"
        }
        homeClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
        homeDate.text = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(cal.time)
        val shieldTxt = if (adsOn()) "Shield On" else "Shield Off"
        homeStatusChip.text = "$shieldTxt  •  ${searchPreset().name}  •  DNS: ${currentDns()}"
    }

    private fun scheduleShieldUpdate() {
        if (uiRefreshPending || isExiting) return
        uiRefreshPending = true
        mainHandler.postDelayed(shieldRefreshRunnable, 350L)
    }

    // ---------- Filter lists & Update check ----------
    private fun loadFilterLists(force: Boolean) {
        if (isExiting) return
        if (force) toast("Updating Shield filters…")
        Thread {
            if (isExiting) return@Thread
            val lastTs = prefs.getLong("listsUpdatedTs", 0L)
            val stale = System.currentTimeMillis() - lastTs > AUTO_UPDATE_MS
            var ok = 0
            LISTS.forEachIndexed { i, url ->
                if (isExiting) return@Thread
                val target = File(filesDir, "list$i.txt")
                if (force || !target.exists() || target.length() == 0L || stale) {
                    val tmp = File(filesDir, "list$i.tmp")
                    try {
                        val req = Request.Builder().url(url).header("User-Agent", UA_DESKTOP).build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                resp.body?.byteStream()?.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
                                if (tmp.length() > 0L) {
                                    if (target.exists()) target.delete()
                                    tmp.renameTo(target)
                                    ok++
                                } else tmp.delete()
                            } else tmp.delete()
                        }
                    } catch (_: Exception) {
                        tmp.delete()
                    }
                }
            }
            if (isExiting) return@Thread
            if (ok > 0) prefs.edit().putLong("listsUpdatedTs", System.currentTimeMillis()).apply()
            val e = FilterEngine()
            BUILTIN.forEach { e.addHost(it) }
            LISTS.indices.forEach { i ->
                val f = File(filesDir, "list$i.txt")
                if (f.exists() && f.length() > 0L) f.bufferedReader().useLines { ls -> ls.forEach { e.addLine(it) } }
            }
            e.finish()
            engine = e
            runOnUiThread {
                if (isExiting || isFinishing) return@runOnUiThread
                updateShieldUi()
                if (force) toast(if (ok == 0) "Update failed. Using ${e.count()} loaded rules." else "Shield updated: $ok/${LISTS.size} lists (${e.count()} rules)")
            }
        }.start()
    }

    private fun checkForUpdates(silent: Boolean) {
        Thread {
            try {
                val req = Request.Builder()
                    .url("https://api.github.com/repos/imursatyam/LumenTV/releases/latest")
                    .header("Accept", "application/vnd.github+json")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        if (!silent) runOnUiThread { toast("Could not check updates") }
                        return@use
                    }
                    val json = JSONObject(resp.body?.string() ?: return@use)
                    val tag = json.optString("tag_name", "").removePrefix("v")
                    val htmlUrl = json.optString("html_url", "")
                    if (tag.isNotEmpty() && tag != APP_VERSION) {
                        latestReleaseUrl = htmlUrl
                        runOnUiThread {
                            homeUpdateBanner.text = "Update available: Prism Browser v$tag — press OK to open release page"
                            homeUpdateBanner.visibility = View.VISIBLE
                            if (!silent) toast("New version v$tag available!")
                        }
                    } else if (!silent) {
                        runOnUiThread { toast("You're on the latest version (v$APP_VERSION)") }
                    }
                }
            } catch (_: Exception) {
                if (!silent) runOnUiThread { toast("Update check failed") }
            }
        }.start()
    }

    // ---------- Persistence ----------
    private fun loadBookmarks() {
        bookmarks.clear()
        val raw = prefs.getString("bookmarks", null)
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    bookmarks.add(Bookmark(o.getString("n"), o.getString("u")))
                }
            } catch (_: Exception) {
                bookmarks.clear()
            }
        }
        if (bookmarks.isEmpty()) bookmarks.addAll(DEFAULT_SITES)
    }

    private fun saveBookmarks() {
        val arr = JSONArray()
        bookmarks.forEach { arr.put(JSONObject().put("n", it.name).put("u", it.url)) }
        prefs.edit().putString("bookmarks", arr.toString()).apply()
    }

    private fun addCurrentBookmark() {
        val url = web.url ?: return toast("Open a page first")
        if (bookmarks.any { it.url == url }) return toast("Already pinned")
        val name = (web.title ?: "").trim().ifEmpty { Uri.parse(url).host?.removePrefix("www.") ?: "Site" }.take(20)
        bookmarks.add(Bookmark(name, url))
        saveBookmarks()
        bookmarksAdapter.notifyDataSetChanged()
        toast("Pinned \"$name\" to Home")
    }

    private fun confirmRemoveBookmark(index: Int) {
        val bm = bookmarks.getOrNull(index) ?: return
        dialogBuilder()
            .setTitle("Remove bookmark?")
            .setMessage("Remove \"${bm.name}\" from Quick Access?")
            .setPositiveButton("Remove") { _, _ ->
                bookmarks.removeAt(index)
                saveBookmarks()
                bookmarksAdapter.notifyDataSetChanged()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadTabs() {
        tabs.clear()
        if (restoreTabsOnLaunch()) {
            val raw = prefs.getString("tabs", null)
            if (raw != null) {
                try {
                    val arr = JSONArray(raw)
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        tabs.add(TabItem(o.optString("t", "Home"), o.optString("u", "")))
                    }
                } catch (_: Exception) {
                }
            }
        }
        if (tabs.isEmpty()) tabs.add(TabItem("Home", ""))
        activeTab = 0
    }

    private fun saveTabs() {
        val arr = JSONArray()
        tabs.filter { !it.incognito }.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url)) }
        prefs.edit().putString("tabs", arr.toString()).apply()
    }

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
        }
    }

    private fun saveHistory() {
        val arr = JSONArray()
        history.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url).put("d", it.time)) }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun recordHistory(title: String, url: String) {
        if (history.firstOrNull()?.url == url) return
        val now = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
        history.add(0, HistoryEntry(title.take(44), url, now))
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        saveHistory()
    }

    private fun refreshHistoryFilter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        filteredHistory.clear()
        filteredHistory.addAll(
            if (q.isEmpty()) history else history.filter {
                it.title.lowercase(Locale.ROOT).contains(q) || it.url.lowercase(Locale.ROOT).contains(q)
            }
        )
        historyAdapter.notifyDataSetChanged()
        histEmptyText.visibility = if (filteredHistory.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmClearAllData() {
        dialogBuilder()
            .setTitle("Clear all browsing data?")
            .setMessage("Clears cookies, cache, favicons, history, and blocked counters.")
            .setPositiveButton("Clear") { _, _ ->
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                WebStorage.getInstance().deleteAllData()
                web.clearCache(true)
                web.clearHistory()
                favicons.clear()
                history.clear()
                saveHistory()
                totalBlocked.set(0)
                blockedPage.set(0)
                blockedDomainsPage.clear()
                prefs.edit().putInt("total", 0).putInt("redir", 0).apply()
                refreshSettingsUi()
                updateShieldUi()
                toast("All browsing data cleared")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var sum = 0L
        dir.listFiles()?.forEach { sum += if (it.isDirectory) dirSize(it) else it.length() }
        return sum
    }

    // ---------- Redirect / Overlay Guard (native tap tracking only) ----------
    private fun recordNativeTap(v: WebView) {
        val now = SystemClock.uptimeMillis()
        lastTapTime = now
        val res = try { v.hitTestResult } catch (_: Exception) { null }
        val href = if (res != null && (
                res.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                res.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            )
        ) {
            res.extra ?: ""
        } else ""
        lastTapHref = href
        val pageReg = FilterEngine.regDomain(pageHost)
        if (pageReg in SEARCH_ENGINES && href.isNotEmpty()) {
            val h = try { Uri.parse(href).host ?: "" } catch (_: Exception) { "" }
            if (h.isNotEmpty() && (!adsOn() || !engine.isBlockedHost(h))) {
                userNavUntil = now + 6000
            }
        }
    }

    private fun navAllowed(actualUri: Uri, gesture: Boolean): Boolean {
        val now = SystemClock.uptimeMillis()
        val hasRecentTap = now - lastTapTime < 3500
        val decision = RedirectGuard.evaluate(
            actualUrl = actualUri.toString(),
            pageHost = pageHost,
            adsEnabled = adsOn(),
            sitePaused = isCurrentSitePaused(),
            guardEnabled = prefs.getBoolean("guard", true),
            hasRecentTap = hasRecentTap,
            gesture = gesture,
            lastTapHref = lastTapHref,
            inUserNavWindow = now < userNavUntil,
            allowedSites = allowedSites,
            searchEngines = SEARCH_ENGINES,
            isBlockedHost = { host -> engine.isBlockedHost(host) },
            strictRedirectPrompt = prefs.getBoolean("strictRedirect", false)
        )
        return when (decision) {
            is RedirectGuard.Decision.Allow -> {
                if (hasRecentTap && FilterEngine.regDomain(actualUri.host ?: "") != FilterEngine.regDomain(pageHost)) {
                    userNavUntil = now + 6000
                }
                true
            }
            is RedirectGuard.Decision.Block -> {
                if (decision.isAd) {
                    blockedPage.incrementAndGet()
                    totalBlocked.incrementAndGet()
                    blockedDomainsPage.add(decision.reason)
                    scheduleShieldUpdate()
                }
                blockedNote(actualUri, decision.isAd)
                false
            }
            is RedirectGuard.Decision.AskUser -> {
                askUser(actualUri)
                false
            }
        }
    }

    private fun blockedNote(u: Uri, isAd: Boolean) {
        prefs.edit().putInt("redir", prefs.getInt("redir", 0) + 1).apply()
        runOnUiThread { toast((if (isAd) "Blocked ad redirect to " else "Blocked redirect to ") + (u.host ?: u.scheme)) }
    }

    private fun askUser(u: Uri) = runOnUiThread {
        if (dialogOpen || isFinishing) return@runOnUiThread
        dialogOpen = true
        val targetReg = FilterEngine.regDomain(u.host ?: "")
        dialogBuilder()
            .setTitle("Open another site?")
            .setMessage("This click tried to open ${u.host}. Allow navigating there?")
            .setPositiveButton("Allow") { _, _ ->
                userNavUntil = SystemClock.uptimeMillis() + 6000
                web.loadUrl(u.toString())
            }
            .setNeutralButton("Always allow") { _, _ ->
                if (targetReg.isNotEmpty()) allowedSites.add(targetReg)
                userNavUntil = SystemClock.uptimeMillis() + 6000
                web.loadUrl(u.toString())
            }
            .setNegativeButton("Block") { _, _ -> blockedNote(u, false) }
            .setOnDismissListener { dialogOpen = false }
            .show()
    }

    // ---------- Lifecycle & Remote ----------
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
        prefs.edit().putInt("total", totalBlocked.get()).apply()
        web.onPause()
        super.onPause()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_MODERATE) {
            try { web.clearCache(false) } catch (_: Exception) {}
        }
    }

    override fun onDestroy() {
        cleanupBackgroundResources()
        super.onDestroy()
    }

    private fun captureActiveTabPreview() {
        if (isExiting) return
        val tab = tabs.getOrNull(activeTab) ?: return
        val u = web.url ?: ""
        if (u.isBlank() || !u.startsWith("http") || web.width <= 0 || web.height <= 0) return
        try {
            val tw = 320
            val th = 180
            val bmp = android.graphics.Bitmap.createBitmap(tw, th, android.graphics.Bitmap.Config.RGB_565)
            val canvas = android.graphics.Canvas(bmp)
            val sx = tw.toFloat() / web.width.toFloat()
            val sy = th.toFloat() / web.height.toFloat()
            canvas.scale(sx, sy)
            web.draw(canvas)
            val old = tab.preview
            tab.preview = bmp
            if (old != null && old !== bmp && !old.isRecycled) {
                old.recycle()
            }
        } catch (_: Exception) {
        }
    }

    private fun confirmExit() {
        val activeDl = try { downloader.activeCount() } catch (_: Exception) { 0 }
        val msg = if (activeDl > 0) {
            "There ${if (activeDl == 1) "is 1 active download" else "are $activeDl active downloads"}.\n\n" +
                "Exiting will stop all downloads, cancel background tasks, and close Prism Browser."
        } else {
            "Stop all background tasks and close Prism Browser?"
        }
        dialogBuilder()
            .setTitle("Exit Prism Browser?")
            .setMessage(msg)
            .setPositiveButton("Exit") { _, _ -> exitAppCompletely() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun exitAppCompletely() {
        isExiting = true
        cleanupBackgroundResources()
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                finishAndRemoveTask()
            } else {
                finishAffinity()
            }
        } catch (_: Exception) {
            finishAffinity()
        }
    }

    private fun cleanupBackgroundResources() {
        if (cleanedUp) return
        cleanedUp = true
        isExiting = true
        try { mainHandler.removeCallbacksAndMessages(null) } catch (_: Exception) {}
        try { saveTabs() } catch (_: Exception) {}
        try { prefs.edit().putInt("total", totalBlocked.get()).commit() } catch (_: Exception) {}
        try { downloader.shutdown() } catch (_: Exception) {}
        try { favicons.shutdown() } catch (_: Exception) {}
        try { Http.shutdown() } catch (_: Exception) {}
        tabs.forEach { t ->
            try {
                t.preview?.takeIf { !it.isRecycled }?.recycle()
            } catch (_: Exception) {}
            t.preview = null
        }
        try {
            val hadPrivate = tabs.any { it.incognito }
            web.stopLoading()
            if (hadPrivate) web.clearCache(false)
            (web.parent as? ViewGroup)?.removeView(web)
            web.destroy()
        } catch (_: Exception) {}
    }

    private fun stopCursorMove() {
        cursorHeldDir = 0
        cursorAnimRunning = false
        web.removeCallbacks(cursorFrameRunnable)
        customContainer?.removeCallbacks(cursorFrameRunnable)
    }

    private fun revealFullscreenCursor() {
        val fs = customCursor ?: return
        fs.animate().cancel()
        fs.alpha = 1f
        fs.visibility = View.VISIBLE
        mainHandler.removeCallbacks(hideFullscreenCursorRunnable)
        mainHandler.postDelayed(hideFullscreenCursorRunnable, 3000L)
    }

    private fun dispatchHover(target: View) {
        val now = SystemClock.uptimeMillis()
        if (now - cursorLastHoverMs < 48L) return
        cursorLastHoverMs = now
        try {
            val ev = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, cx, cy, 0)
            ev.source = android.view.InputDevice.SOURCE_MOUSE
            target.dispatchGenericMotionEvent(ev)
            ev.recycle()
        } catch (_: Exception) {
        }
    }

    private fun moveCursor(showHover: Boolean = false) {
        val inFs = customContainer != null && customView != null
        val activeCursor = if (inFs) customCursor else cursor
        val target: View? = if (inFs) customView else web
        // Compensate slightly for vector arrow tip at (2, 2) in 24x24 viewport
        val tipOffset = dp(2).toFloat()
        activeCursor?.translationX = cx - tipOffset
        activeCursor?.translationY = cy - tipOffset
        if (showHover && target != null) {
            dispatchHover(target)
        }
    }

    private fun pulseCursorClick() {
        val activeCursor = if (customContainer != null && customView != null) customCursor else cursor
        activeCursor?.animate()?.scaleX(0.75f)?.scaleY(0.75f)?.setDuration(70)?.withEndAction {
            activeCursor.animate().scaleX(1f).scaleY(1f).setDuration(90).start()
        }?.start()
    }

    private fun tap() {
        val inFs = customContainer != null && customView != null
        val target: View = if (inFs) (customView ?: return) else web
        if (!inFs) recordNativeTap(web)
        else revealFullscreenCursor()
        pulseCursorClick()
        val t = SystemClock.uptimeMillis()
        for ((a, tm) in listOf(MotionEvent.ACTION_DOWN to t, MotionEvent.ACTION_UP to t + 50)) {
            val ev = MotionEvent.obtain(t, tm, a, cx, cy, 0)
            target.dispatchTouchEvent(ev)
            ev.recycle()
        }
    }

    private fun toggleFullscreenVideoPlayback() {
        web.evaluateJavascript(
            "(function(){var v=document.querySelector('video');if(v){if(v.paused)v.play();else v.pause();}})();",
            null
        )
    }

    private fun seekFullscreenVideo(deltaSec: Int) {
        web.evaluateJavascript(
            "(function(){var v=document.querySelector('video');if(v){v.currentTime=Math.max(0,(v.currentTime||0)+($deltaSec));}})();",
            null
        )
    }

    private fun goBackInWeb() {
        if (web.canGoBack()) web.goBack() else switchScreen(Screen.HOME)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        // NEVER hijack TV volume or mute buttons — always pass straight to the system
        when (e.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE -> return super.dispatchKeyEvent(e)
        }

        // Media hardware keys work directly on HTML5 video
        if (e.action == KeyEvent.ACTION_DOWN && currentScreen == Screen.BROWSE) {
            when (e.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_MEDIA_PLAY,
                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    toggleFullscreenVideoPlayback()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    seekFullscreenVideo(-10)
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    seekFullscreenVideo(10)
                    return true
                }
            }
        }

        // Fullscreen video mode: Menu/Back exit, D-Pad smoothly drives overlay cursor for video controls
        if (customView != null && customContainer != null) {
            if (e.keyCode == KeyEvent.KEYCODE_MENU && e.action == KeyEvent.ACTION_DOWN) {
                web.webChromeClient?.onHideCustomView()
                return true
            }
            val isDir = e.keyCode in listOf(
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN
            )
            val isClick = e.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || e.keyCode == KeyEvent.KEYCODE_ENTER
            if (isDir) {
                if (e.action == KeyEvent.ACTION_DOWN) {
                    revealFullscreenCursor()
                    if (cursorHeldDir != e.keyCode || !cursorAnimRunning) {
                        cursorHeldDir = e.keyCode
                        cursorHoldStartMs = SystemClock.uptimeMillis()
                        if (!cursorAnimRunning) {
                            cursorAnimRunning = true
                            customContainer?.postOnAnimation(cursorFrameRunnable)
                        }
                    }
                } else if (e.action == KeyEvent.ACTION_UP && cursorHeldDir == e.keyCode) {
                    stopCursorMove()
                }
                return true
            }
            if (isClick) {
                if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) {
                    if (customCursor?.visibility == View.VISIBLE) {
                        tap()
                    } else {
                        revealFullscreenCursor()
                        toggleFullscreenVideoPlayback()
                    }
                }
                return true
            }
            return super.dispatchKeyEvent(e)
        }

        // USB/Bluetooth keyboard shortcuts
        if (e.action == KeyEvent.ACTION_DOWN) {
            if (e.isCtrlPressed) {
                when (e.keyCode) {
                    KeyEvent.KEYCODE_T -> { createNewTab(false); return true }
                    KeyEvent.KEYCODE_N -> { createNewTab(e.isShiftPressed); return true }
                    KeyEvent.KEYCODE_W -> {
                        if (tabs.size > 1) {
                            val idx = activeTab
                            val closed = tabs.removeAt(idx)
                            if (!closed.incognito && closed.url.isNotBlank()) {
                                lastClosedTab = TabItem(closed.title, closed.url, false, null)
                            }
                            try { closed.preview?.takeIf { !it.isRecycled }?.recycle() } catch (_: Exception) {}
                            closed.preview = null
                            activeTab = activeTab.coerceAtMost(tabs.lastIndex)
                            saveTabs(); updateBadges(); applyPrivacyModeForActiveTab()
                            if (currentScreen == Screen.TABS) refreshTabsUi()
                            else if (tabs[activeTab].url.isBlank()) switchScreen(Screen.HOME)
                            else loadUrlOrSearch(tabs[activeTab].url)
                        }
                        return true
                    }
                    KeyEvent.KEYCODE_L -> {
                        if (currentScreen == Screen.HOME) homeSearch.requestFocus()
                        else { urlBar.requestFocus(); urlBar.selectAll() }
                        return true
                    }
                    KeyEvent.KEYCODE_F -> { if (currentScreen == Screen.BROWSE) { openFindBar(); return true } }
                    KeyEvent.KEYCODE_R -> { if (currentScreen == Screen.BROWSE) { if (e.isShiftPressed) hardReload() else web.reload(); return true } }
                    KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_PLUS -> { changeZoom(10); return true }
                    KeyEvent.KEYCODE_MINUS -> { changeZoom(-10); return true }
                    KeyEvent.KEYCODE_0 -> { setZoomExact(100); return true }
                }
            }
            if (e.isAltPressed && currentScreen == Screen.BROWSE) {
                when (e.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { goBackInWeb(); return true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { if (web.canGoForward()) web.goForward(); return true }
                }
            }
            if (e.keyCode == KeyEvent.KEYCODE_F5 && currentScreen == Screen.BROWSE) {
                if (e.isShiftPressed) hardReload() else web.reload()
                return true
            }
            // Home number-key shortcuts: 1-8 open pinned sites, 0 focuses search
            if (currentScreen == Screen.HOME && !homeSearch.hasFocus()) {
                when (e.keyCode) {
                    KeyEvent.KEYCODE_0 -> { homeSearch.requestFocus(); return true }
                    in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> {
                        val idx = e.keyCode - KeyEvent.KEYCODE_1
                        val bm = bookmarks.getOrNull(idx)
                        if (bm != null) { loadUrlOrSearch(bm.url); return true }
                    }
                }
            }
            // CH+/CH- & Page Up/Down smooth page scrolling while browsing
            if (currentScreen == Screen.BROWSE && !urlBar.hasFocus()) {
                val pageStep = (web.height * 0.8f).toInt().coerceAtLeast(dp(240))
                when (e.keyCode) {
                    KeyEvent.KEYCODE_CHANNEL_UP, KeyEvent.KEYCODE_PAGE_UP -> {
                        web.scrollBy(0, -pageStep)
                        return true
                    }
                    KeyEvent.KEYCODE_CHANNEL_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> {
                        web.scrollBy(0, pageStep)
                        return true
                    }
                    KeyEvent.KEYCODE_PROG_YELLOW -> {
                        toggleScrollMode()
                        return true
                    }
                }
            }
        }

        if (e.keyCode == KeyEvent.KEYCODE_MENU && e.action == KeyEvent.ACTION_DOWN) {
            stopCursorMove()
            toggleRail()
            return true
        }
        if (currentScreen != Screen.BROWSE || !web.hasFocus()) {
            stopCursorMove()
            return super.dispatchKeyEvent(e)
        }
        val isDir = e.keyCode in listOf(
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN
        )
        val isClick = e.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || e.keyCode == KeyEvent.KEYCODE_ENTER
        if (!isDir && !isClick) return super.dispatchKeyEvent(e)

        // Direct Scroll Mode: D-Pad directly scrolls the page; LEFT at top or UP at top accesses rail/URL bar
        if (scrollMode) {
            if (e.action != KeyEvent.ACTION_DOWN) return true
            val vStep = dp(90)
            val hStep = dp(90)
            when (e.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (web.canScrollVertically(-1)) web.scrollBy(0, -vStep)
                    else urlBar.requestFocus()
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> web.scrollBy(0, vStep)
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (web.canScrollHorizontally(-1)) web.scrollBy(-hStep, 0)
                    else {
                        navRail.visibility = View.VISIBLE
                        railDivider.visibility = View.VISIBLE
                        railBrowse.requestFocus()
                    }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> web.scrollBy(hStep, 0)
                else -> {
                    if (e.repeatCount == 0) toggleScrollMode()
                }
            }
            return true
        }

        if (isDir) {
            if (e.action == KeyEvent.ACTION_DOWN) {
                if (cursorHeldDir != e.keyCode || !cursorAnimRunning) {
                    cursorHeldDir = e.keyCode
                    cursorHoldStartMs = SystemClock.uptimeMillis()
                    if (!cursorAnimRunning) {
                        cursorAnimRunning = true
                        web.postOnAnimation(cursorFrameRunnable)
                    }
                }
            } else if (e.action == KeyEvent.ACTION_UP && cursorHeldDir == e.keyCode) {
                stopCursorMove()
            }
            return true
        }

        // Click / OK
        if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) {
            stopCursorMove()
            tap()
        }
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        stopCursorMove()
        when {
            customView != null -> web.webChromeClient?.onHideCustomView()
            readerModeOn -> toggleReaderMode()
            findBar.visibility == View.VISIBLE -> {
                findBar.visibility = View.GONE
                web.clearMatches()
                web.requestFocus()
            }
            zoomBar.visibility == View.VISIBLE -> closeZoomBar()
            urlBar.hasFocus() -> web.requestFocus()
            currentScreen == Screen.BROWSE -> {
                val now = SystemClock.uptimeMillis()
                if (now - lastBackPressedMs < 400L) {
                    lastBackPressedMs = 0L
                    switchScreen(Screen.HOME)
                } else {
                    lastBackPressedMs = now
                    if (web.canGoBack()) web.goBack() else switchScreen(Screen.HOME)
                }
            }
            currentScreen != Screen.HOME -> switchScreen(Screen.HOME)
            else -> confirmExit()
        }
    }

    private fun toast(t: String) {
        runOnUiThread {
            if (isFinishing || isDestroyed) return@runOnUiThread
            try {
                toastPill.animate().cancel()
                toastPill.text = t
                toastPill.alpha = 1f
                toastPill.visibility = View.VISIBLE
                mainHandler.removeCallbacks(toastHideRunnable)
                mainHandler.postDelayed(toastHideRunnable, 2200L)
            } catch (_: Exception) {
                Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
