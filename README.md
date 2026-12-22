# Prism TV

<p align="center">
  <strong>A blazing-fast, ~75 KB Android TV browser with built-in ad &amp; popunder blocking, Private DNS, tabs, downloads, and a crisp D-Pad UI.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?color=FFB84D&label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-8.0%2B-3DD68C" alt="Android TV 8.0+" />
  <img src="https://img.shields.io/badge/APK%20size-~75%20KB-6C8CFF" alt="APK Size" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism TV** (formerly *Lumen TV*) is an ultra-lightweight, zero-bloat web browser built specifically for Android TV remotes and low-RAM TV boxes. No AndroidX bloat, no trackers, no subscriptions — just the Android system WebView paired with a native D-Pad interface and a built-in shield.

## Features

| Feature | What it does |
| --- | --- |
| **Built-in Ad & Tracker Blocker** | Reads **uBlock Origin**, **EasyList**, **EasyPrivacy**, and **Peter Lowe** filter lists with automatic 7-day refresh, multi-part TLD matching (`.co.uk`, `.com.au`, `.co.in`, …), `Accept`-header type detection, and cosmetic CSS hiding. |
| **Popunder & Overlay Shield** | Neutralizes `window.open` hijacks, removes invisible full-screen clickjacking overlays, and blocks known popunder networks — while unwrapping search-engine redirects (`DuckDuckGo`, `Google`, `Bing`, `Brave`, etc.) so your real clicks always open. |
| **Per-Site Shield Toggle** | Pause ad blocking for a single domain right from the Menu drawer without turning off global protection. |
| **Native Browser Essentials** | Lightweight **Tabs** (up to 6 without extra WebView RAM), persistent **Browsing History**, **Find in Page** with match counter, **Desktop / Mobile** user-agent toggle, **Page Zoom** (`70%–180%`), and fullscreen video. |
| **System Download Manager** | Prompts before saving files (respects `Content-Disposition`, `User-Agent`, and cookies) and downloads straight to your TV's `Downloads` folder with progress notifications. |
| **Cache & Storage Optimization** | Live cache & filter-list size readout, separate **Clear Cache** and **Clear All Data** buttons, automatic temp-file cleanup, and `onTrimMemory()` handling for low-RAM TVs. |
| **Private DNS Control** | Switch system Private DNS between **Automatic**, **Off**, **AdGuard**, **Cloudflare**, **Google**, **Quad9**, or a validated custom hostname. |
| **Designed for TV Remotes** | Responsive Obsidian & Warm Amber UI sized cleanly for 720p, 1080p, and 4K TVs, custom prism logo & Leanback banner, focus-animated bookmark tiles, live clock, and a precision pointer cursor. |

## Install

1. Download the latest APK from [**Releases**](https://github.com/imursatyam/LumenTV/releases/latest).
2. Sideload it onto your Android TV / Google TV / Fire TV using ADB or your preferred file manager:
   ```bash
   adb install -r PrismTV-v3.0.0.apk
   ```
3. *(Optional)* Grant permission once to let Prism TV toggle system Private DNS directly from Settings:
   ```bash
   adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS
   ```

## Remote Controls

| Where | Action |
| --- | --- |
| **Home screen** | Arrows move between tiles • `OK` opens • **Long-press `OK`** removes a tile |
| **Web pages** | Arrows move the sharp pointer cursor • `OK` clicks • Push **`Up`** at the top edge to jump back to the address bar |
| **Menu key** | Opens the address bar or closes the Settings drawer |
| **Back key** | Closes Settings / Find bar → Previous page → Home |

## Build from Source

Open the repository in **Android Studio** (or build via GitHub Actions on any push to `main` / tag `v*`):

```bash
gradle assembleRelease --no-daemon
```

The minified, resource-shrunk release APK is output to `app/build/outputs/apk/release/app-release.apk`.

## Notes

- Because Prism TV runs on the system WebView, browser extensions (like the full uBlock Origin add-on) and YouTube in-video ad skipping are not supported.
- Existing **Lumen TV** installs upgrade seamlessly to **Prism TV v3.0.0** (same `tv.lumen.browser` package ID).

## License

Released under the [MIT License](LICENSE).
