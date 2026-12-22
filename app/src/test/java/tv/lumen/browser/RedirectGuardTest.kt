package tv.lumen.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RedirectGuardTest {

    private val searchEngines = setOf("duckduckgo.com", "google.com")
    private val blockedHosts = setOf("ads.evil.net", "popads.net", "tracker.example")
    private val isBlocked: (String) -> Boolean = { host ->
        val h = host.lowercase()
        blockedHosts.any { h == it || h.endsWith(".$it") }
    }

    @Test
    fun blocksSpoofedSameSiteQueryParamOnEvilHost() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://evil.example/?url=https://current-site.com",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = false,
            gesture = false,
            lastTapHref = "",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertTrue("Expected Block, got $decision", decision is RedirectGuard.Decision.Block)
        assertEquals("evil.example", (decision as RedirectGuard.Decision.Block).reason)
    }

    @Test
    fun asksUserOnSpoofedSameSiteQueryParamAfterGestureInStrictMode() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://evil.example/?url=https://current-site.com",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = true,
            lastTapHref = "",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked,
            strictRedirectPrompt = true
        )
        assertEquals(RedirectGuard.Decision.AskUser, decision)
    }

    @Test
    fun allowsUserGestureToNonBlockedSiteByDefault() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://legit-target.example/article",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = true,
            lastTapHref = "",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertEquals(RedirectGuard.Decision.Allow, decision)
    }

    @Test
    fun blocksWhenUnwrappedDestinationIsOnBlocklist() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://redirect.good-site.org/go?url=https%3A%2F%2Fpopads.net%2Fclick",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = true,
            lastTapHref = "https://redirect.good-site.org/go?url=https%3A%2F%2Fpopads.net%2Fclick",
            inUserNavWindow = true,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertTrue("Expected ad Block, got $decision", decision is RedirectGuard.Decision.Block)
        val block = decision as RedirectGuard.Decision.Block
        assertTrue(block.isAd)
        assertEquals("popads.net", block.reason)
    }

    @Test
    fun blocksWhenActualHostIsOnBlocklistEvenInUserNavWindow() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://ads.evil.net/landing",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = true,
            lastTapHref = "https://ads.evil.net/landing",
            inUserNavWindow = true,
            allowedSites = setOf("evil.net"),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertTrue(decision is RedirectGuard.Decision.Block)
        assertTrue((decision as RedirectGuard.Decision.Block).isAd)
    }

    @Test
    fun allowsRealSameSiteNavigation() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://sub.current-site.com/article",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = false,
            gesture = false,
            lastTapHref = "",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertEquals(RedirectGuard.Decision.Allow, decision)
    }

    @Test
    fun allowsDuckDuckGoSearchResultClick() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://duckduckgo.com/l/?uddg=https%3A%2F%2Fexample.org%2Fpage",
            pageHost = "duckduckgo.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = true,
            lastTapHref = "https://example.org/page",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertEquals(RedirectGuard.Decision.Allow, decision)
    }

    @Test
    fun allowsMatchingTappedLinkDestination() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://wikipedia.org/wiki/Android_TV",
            pageHost = "example.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = true,
            gesture = false,
            lastTapHref = "https://en.wikipedia.org/wiki/Android_TV",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertEquals(RedirectGuard.Decision.Allow, decision)
    }

    @Test
    fun blocksUnrequestedBackgroundAutoRedirect() {
        val decision = RedirectGuard.evaluate(
            actualUrl = "https://random-redirect.example/offer",
            pageHost = "current-site.com",
            adsEnabled = true,
            sitePaused = false,
            guardEnabled = true,
            hasRecentTap = false,
            gesture = false,
            lastTapHref = "",
            inUserNavWindow = false,
            allowedSites = emptySet(),
            searchEngines = searchEngines,
            isBlockedHost = isBlocked
        )
        assertTrue("Expected Block, got $decision", decision is RedirectGuard.Decision.Block)
        assertEquals("random-redirect.example", (decision as RedirectGuard.Decision.Block).reason)
    }
}
