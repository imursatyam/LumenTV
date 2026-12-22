package tv.lumen.browser

import java.net.URI
import java.net.URLDecoder

/**
 * Pure Kotlin redirect validation logic (unit-testable without Robolectric).
 * Always validates the ACTUAL URL host that WebView will load, AND also blocks
 * if an unwrapped redirect query parameter points to a blocked ad/popunder host.
 */
object RedirectGuard {
    private val REDIRECT_KEYS = listOf("uddg", "url", "target", "dest", "redirect", "goto")

    sealed class Decision {
        data object Allow : Decision()
        data class Block(val reason: String, val isAd: Boolean) : Decision()
        data object AskUser : Decision()
    }

    fun extractHost(rawUrl: String): String {
        return try {
            URI(rawUrl).host?.trim()?.lowercase()?.trimEnd('.') ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun unwrapQueryTarget(rawUrl: String): String? {
        return try {
            val query = URI(rawUrl).rawQuery ?: return null
            for (pair in query.split('&')) {
                val eq = pair.indexOf('=')
                if (eq <= 0) continue
                val key = URLDecoder.decode(pair.substring(0, eq), "UTF-8").lowercase()
                if (key !in REDIRECT_KEYS) continue
                val value = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                if (value.startsWith("http://") || value.startsWith("https://")) {
                    return value
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun evaluate(
        actualUrl: String,
        pageHost: String,
        adsEnabled: Boolean,
        sitePaused: Boolean,
        guardEnabled: Boolean,
        hasRecentTap: Boolean,
        gesture: Boolean,
        lastTapHref: String,
        inUserNavWindow: Boolean,
        allowedSites: Set<String>,
        searchEngines: Set<String>,
        isBlockedHost: (String) -> Boolean,
        strictRedirectPrompt: Boolean = false
    ): Decision {
        val actualHost = extractHost(actualUrl)
        if (actualHost.isEmpty()) return Decision.Block("Invalid URL host", false)

        val actualReg = FilterEngine.regDomain(actualHost)
        val pageReg = FilterEngine.regDomain(pageHost)
        val unwrappedUrl = unwrapQueryTarget(actualUrl)
        val unwrappedHost = if (unwrappedUrl != null) extractHost(unwrappedUrl) else ""

        // 1. Block if the ACTUAL host being loaded is on the blocklist
        if (adsEnabled && !sitePaused && actualReg != pageReg && isBlockedHost(actualHost)) {
            return Decision.Block(actualHost, true)
        }

        // 2. Also block if an unwrapped redirect destination is on the blocklist
        if (adsEnabled && !sitePaused && unwrappedHost.isNotEmpty()) {
            val unwrappedReg = FilterEngine.regDomain(unwrappedHost)
            if (unwrappedReg != pageReg && isBlockedHost(unwrappedHost)) {
                return Decision.Block(unwrappedHost, true)
            }
        }

        if (!guardEnabled) return Decision.Allow

        // 3. Same-site check uses the ACTUAL host (never the spoofed ?url= param!)
        if (inUserNavWindow || pageReg.isEmpty() || actualReg == pageReg || allowedSites.contains(actualReg)) {
            return Decision.Allow
        }

        // 4. On search engines, clicking a real result should open the destination
        if (pageReg in searchEngines && (hasRecentTap || gesture)) {
            return Decision.Allow
        }

        // 5. Match against the actual host of the link the user natively tapped
        if (hasRecentTap && lastTapHref.isNotEmpty()) {
            val tapActualHost = extractHost(lastTapHref)
            val tapUnwrapped = unwrapQueryTarget(lastTapHref)
            val tapUnwrappedHost = if (tapUnwrapped != null) extractHost(tapUnwrapped) else ""
            if (tapActualHost.isNotEmpty() && FilterEngine.regDomain(tapActualHost) == actualReg) {
                return Decision.Allow
            }
            if (tapUnwrappedHost.isNotEmpty() && FilterEngine.regDomain(tapUnwrappedHost) == actualReg) {
                return Decision.Allow
            }
        }

        // 6. User-initiated cross-site click to a non-blocked site:
        //    Like Chromium/Brave, allow normal clicks unless strict prompting is enabled.
        if (hasRecentTap && gesture) {
            return if (strictRedirectPrompt) Decision.AskUser else Decision.Allow
        }

        // 7. Unrequested background auto-redirect
        return Decision.Block(actualHost, false)
    }
}
