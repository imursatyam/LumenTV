package tv.lumen.browser

import org.json.JSONObject

/**
 * Lightweight Adblock-Plus / uBlock-style filter engine:
 * supports hosts-file entries, ||domain rules, @@ exceptions,
 * $third-party / resource-type options, and cosmetic CSS selectors.
 */
class FilterEngine {
    class Rule(val parts: List<String>, val third: Int, val types: Set<String>)

    private val hostBlock = HashSet<String>(4096)
    private val hostAllow = HashSet<String>(256)
    private val block = HashMap<String, MutableList<Rule>>(1024)
    private val allow = HashMap<String, MutableList<Rule>>(128)
    private val generic = ArrayList<String>(2048)
    private val domCos = HashMap<String, MutableList<String>>(512)
    private var genericCss = ""

    companion object {
        val TYPES = setOf(
            "script", "image", "stylesheet", "xmlhttprequest", "subdocument",
            "media", "font", "object", "ping", "other"
        )
        val LOOSE = setOf("script", "xmlhttprequest", "ping", "other", "subdocument")
        val BAD_COSMETIC = listOf(
            ":-abp", ":has-text", ":xpath", ":matches-", ":upward", ":style(",
            ":remove(", ":contains(", ":watch-attr", ":min-text", ":others(",
            ":nth-ancestor", ":-js", ":if(", "+js(", "{", "}", "script"
        )
        private val MULTI_SUFFIXES = setOf(
            "co.uk", "org.uk", "ac.uk", "gov.uk", "me.uk", "net.uk",
            "com.au", "net.au", "org.au", "edu.au", "gov.au",
            "co.in", "org.in", "net.in", "gov.in", "ac.in", "firm.in", "gen.in", "ind.in",
            "co.jp", "ne.jp", "or.jp", "ac.jp", "go.jp",
            "com.br", "net.br", "org.br", "gov.br",
            "com.cn", "net.cn", "org.cn", "edu.cn", "gov.cn",
            "co.nz", "net.nz", "org.nz",
            "co.za", "org.za", "gov.za",
            "com.mx", "org.mx", "net.mx",
            "com.sg", "com.hk", "com.tw", "com.tr", "com.ar", "co.kr",
            "co.id", "com.ph", "com.my", "com.vn", "com.pk", "com.eg",
            "com.ng", "com.ua", "eu.org", "github.io", "pages.dev",
            "netlify.app", "vercel.app", "blogspot.com", "wordpress.com"
        )

        /** Extracts the registrable domain (eTLD+1) handling common multi-part suffixes. */
        fun regDomain(host: String): String {
            val clean = host.trim().lowercase().trimEnd('.')
            if (clean.isEmpty()) return ""
            val parts = clean.split('.')
            if (parts.size <= 2) return clean
            val lastTwo = "${parts[parts.size - 2]}.${parts[parts.size - 1]}"
            return if (lastTwo in MULTI_SUFFIXES && parts.size >= 3) {
                "${parts[parts.size - 3]}.$lastTwo"
            } else {
                lastTwo
            }
        }
    }

    fun count(): Int = hostBlock.size + block.values.sumOf { it.size }

    fun addHost(h: String) {
        val clean = h.trim().lowercase()
        if (clean.contains('.') && !clean.contains(' ')) hostBlock.add(clean)
    }

    fun addLine(raw: String) {
        if (raw.length > 512) return
        val l = raw.trim()
        if (l.isEmpty()) return

        // Hosts-file format
        if (l.startsWith("0.0.0.0 ") || l.startsWith("127.0.0.1 ")) {
            val space = l.indexOf(' ')
            val h = l.substring(space + 1).substringBefore('#').trim().lowercase()
            if (h.contains('.') && !h.contains(' ') && h != "localhost") hostBlock.add(h)
            return
        }

        val first = l[0]
        if (first == '!' || first == '[') return

        val ci = l.indexOf("##")
        if (ci >= 0) {
            cosmetic(l.substring(0, ci), l.substring(ci + 2))
            return
        }
        if (first == '#' || l.contains("#@#") || l.contains("#?#") || l.contains("#$#") || l.contains("#%#")) return
        network(l)
    }

    private fun cosmetic(doms: String, selRaw: String) {
        val sel = selRaw.trim()
        if (sel.isEmpty() || sel.length > 200 || BAD_COSMETIC.any { sel.contains(it, ignoreCase = true) }) return
        if (doms.isEmpty()) {
            if (generic.size < 2500) generic.add(sel)
            return
        }
        for (d in doms.split(',')) {
            val clean = d.trim().lowercase()
            if (clean.isNotEmpty() && !clean.startsWith("~") && clean.contains('.')) {
                domCos.getOrPut(clean) { ArrayList(2) }.add(sel)
            }
        }
    }

    private fun network(s0: String) {
        var s = s0
        val isAllow = s.startsWith("@@")
        if (isAllow) s = s.substring(2)
        if (!s.startsWith("||")) return

        var third = 0
        var types: Set<String> = emptySet()
        val d = s.lastIndexOf('$')
        if (d >= 0) {
            val opts = s.substring(d + 1)
            s = s.substring(0, d)
            val ts = HashSet<String>(4)
            for (rawOpt in opts.split(',')) {
                val o = rawOpt.trim().lowercase()
                when {
                    o == "third-party" || o == "3p" -> third = 1
                    o == "~third-party" || o == "1p" -> third = -1
                    o == "important" || o == "all" -> Unit
                    o in TYPES -> ts.add(o)
                    else -> return
                }
            }
            types = ts
        }

        val body = s.substring(2)
        var i = 0
        while (i < body.length && (body[i].isLetterOrDigit() || body[i] == '.' || body[i] == '-')) i++
        val domain = body.substring(0, i).lowercase()
        val rest = body.substring(i).trimEnd('|')
        if (!domain.contains('.') || rest.startsWith(":")) return

        val parts = rest.split('*', '^').filter { it.isNotEmpty() }.map { it.lowercase() }
        if (parts.isEmpty() && third == 0 && types.isEmpty()) {
            (if (isAllow) hostAllow else hostBlock).add(domain)
            return
        }
        (if (isAllow) allow else block).getOrPut(domain) { ArrayList(2) }.add(Rule(parts, third, types))
    }

    fun finish() {
        genericCss = generic.joinToString("\n") { "$it{display:none!important}" }
        generic.clear()
        generic.trimToSize()
    }

    private fun guessType(url: String, acceptHeader: String?): String {
        val p = url.substringBefore('?').substringBefore('#')
        when {
            p.endsWith(".js") || p.endsWith(".mjs") -> return "script"
            p.endsWith(".css") -> return "stylesheet"
            p.endsWith(".png") || p.endsWith(".jpg") || p.endsWith(".jpeg") ||
                p.endsWith(".gif") || p.endsWith(".webp") || p.endsWith(".svg") ||
                p.endsWith(".avif") || p.endsWith(".ico") -> return "image"
            p.endsWith(".mp4") || p.endsWith(".webm") || p.endsWith(".m3u8") ||
                p.endsWith(".mp3") || p.endsWith(".ogg") -> return "media"
            p.endsWith(".woff") || p.endsWith(".woff2") || p.endsWith(".ttf") || p.endsWith(".otf") -> return "font"
            p.endsWith(".json") -> return "xmlhttprequest"
        }
        if (!acceptHeader.isNullOrEmpty()) {
            val acc = acceptHeader.lowercase()
            when {
                acc.contains("text/css") -> return "stylesheet"
                acc.contains("image/") -> return "image"
                acc.contains("javascript") -> return "script"
                acc.contains("font/") -> return "font"
                acc.contains("video/") || acc.contains("audio/") -> return "media"
                acc.contains("application/json") -> return "xmlhttprequest"
                acc.contains("text/html") -> return "subdocument"
            }
        }
        return "other"
    }

    private fun match(r: Rule, url: String, third: Boolean, type: String): Boolean {
        if (r.third == 1 && !third) return false
        if (r.third == -1 && third) return false
        if (r.types.isNotEmpty() && type !in r.types && !(type == "other" && r.types.any { it in LOOSE })) return false
        var pos = 0
        for (p in r.parts) {
            val i = url.indexOf(p, pos)
            if (i < 0) return false
            pos = i + p.length
        }
        return true
    }

    fun shouldBlock(url: String, host: String, page: String, acceptHeader: String? = null): Boolean {
        var x = host.lowercase()
        if (x.isEmpty()) return false
        val third = page.isNotEmpty() && regDomain(x) != regDomain(page)
        val low = url.lowercase()
        val type = guessType(low, acceptHeader)
        var blocked = false
        while (true) {
            if (hostAllow.contains(x)) return false
            allow[x]?.let { l -> if (l.any { match(it, low, third, type) }) return false }
            if (!blocked) {
                if (hostBlock.contains(x)) blocked = true
                else block[x]?.let { l -> if (l.any { match(it, low, third, type) }) blocked = true }
            }
            val i = x.indexOf('.')
            if (i < 0) break
            x = x.substring(i + 1)
        }
        return blocked
    }

    /** Checks whether a host (or any parent domain) is explicitly in the blocklist (ignoring third-party/type options). */
    fun isBlockedHost(host: String): Boolean {
        var x = host.trim().lowercase().trimEnd('.')
        if (x.isEmpty()) return false
        while (true) {
            if (hostAllow.contains(x)) return false
            if (hostBlock.contains(x)) return true
            val i = x.indexOf('.')
            if (i < 0) break
            x = x.substring(i + 1)
        }
        return false
    }

    fun cosmeticJs(host: String): String {
        val sb = StringBuilder(genericCss.length + 256)
        sb.append(genericCss).append('\n')
        var h = host.lowercase()
        while (h.isNotEmpty()) {
            domCos[h]?.forEach { sb.append(it).append("{display:none!important}\n") }
            val i = h.indexOf('.')
            if (i < 0) break
            h = h.substring(i + 1)
        }
        val quoted = JSONObject.quote(sb.toString())
        return "(function(){var s=document.getElementById('lumen-cos');" +
            "if(!s){s=document.createElement('style');s.id='lumen-cos';" +
            "(document.head||document.documentElement).appendChild(s);}" +
            "s.textContent=$quoted;})();"
    }
}
