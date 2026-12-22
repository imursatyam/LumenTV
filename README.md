# Prism TV

<p align="center">
  <strong>A modern, Nuvio-inspired Android TV browser with a built-in Downloads Manager, real favicons, ad &amp; popunder blocking, Private Tabs, Voice Search, and Private DNS.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?color=38BDF8&label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-8.0%2B-34D399" alt="Android TV 8.0+" />
  <img src="https://img.shields.io/badge/UI-Material%203%20%2B%20OLED-818CF8" alt="Material 3 OLED" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism TV v4.0.0** is a major overhaul built with **AndroidX, Material Design 3, RecyclerView, and OkHttp** — inspired by Nuvio TV's sleek OLED capsule navigation rail, dark glass cards, and crisp D-Pad focus choreography.

> **Using a very old or ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0) instead! That legacy release runs with zero extra libraries for maximum compatibility on aging hardware.

## What's New in v4.0.0

| Feature | What it does |
| --- | --- |
| **Nuvio-inspired OLED UI** | Sleek **left capsule navigation rail** (`Home`, `Browse`, `Tabs`, `Downloads`, `History`, `Shield`, `Settings`), distinct focus vs. active highlights, hero search bar, and smooth focus-scale animations. |
| **Real Built-In Downloads Manager** | Powered by **OkHttp** with live progress bar, transfer speed (`MB/s`), downloaded / total size, **Cancel / Retry / Delete**, direct **Paste File URL** downloader, and `FileProvider` **Open** (APKs, videos, PDFs, ZIPs). |
| **Real Website Favicons** | Fetches and caches real site logos locally (`LruCache` + disk cache) for Quick Access cards, Tabs cards, and History rows. |
| **Visual Tabs & Private Mode** | Full-screen Tabs grid (up to 8 tabs), **Private / Incognito tabs** (no history, cookies paused), and optional **Restore tabs on startup**. |
| **Search Engine Picker & Voice** | Choose **DuckDuckGo**, **Google**, **Brave Search**, **Bing**, or **Startpage**, plus a **Voice Search** mic button on both Home and the browsing toolbar. |
| **Prism Shield Dashboard** | Live blocked-domain log showing *exactly* what was blocked on the current page, per-site Shield pause, popunder & invisible overlay killer, search-engine redirect unwrapping, and automatic 7-day filter list refresh. |
| **History, Find & Display** | Searchable **History** screen with individual delete, native **Find in Page** bar, **Desktop / Mobile** toggle, **Auto-hide left rail**, **Page Zoom** (`70%–180%`), and live **Cache / Filters / Downloads** storage breakdown. |
| **Built-In Update Checker** | Checks GitHub Releases automatically in the background and shows an update banner on Home (plus a manual check button in Settings). |

## Install

1. **Modern Android TV / Google TV / Fire TV (recommended):**
   Download `PrismTV-v4.0.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / ultra-low-RAM TV boxes:**
   Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or a TV file manager:
   ```bash
   adb install -r PrismTV-v4.0.0.apk
   ```
4. *(Optional)* Grant permission once to let Prism TV switch system Private DNS directly from Settings:
   ```bash
   adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS
   ```

## Remote Controls

| Where | Action |
| --- | --- |
| **Home / Overlays** | D-Pad moves between rail capsules and cards • `OK` selects • **Long-press `OK`** removes a Quick Access tile |
| **Web pages** | Arrows move the electric-cyan pointer cursor • `OK` clicks • Push **`Left`** at the left edge to open the menu rail • Push **`Up`** at the top edge to focus the address bar |
| **Menu key** | Shows / hides the left navigation rail |
| **Back key** | Closes Find bar → Previous page → Home |

## Build from Source

```bash
gradle assembleRelease --no-daemon
```

Every push to `main` and every `v*` tag builds and publishes automatically via GitHub Actions.

## License

Released under the [MIT License](LICENSE).
