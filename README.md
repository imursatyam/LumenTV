# Prism TV

<p align="center">
  <strong>A calm, fast, ad-blocking Android TV browser with 7 curated Light & Dark themes, built-in Downloads Manager, real favicons, Private Tabs, and Android 5.0–17 support.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-5.0%20%E2%80%93%2017-4ADE80" alt="Android TV 5.0 to 17" />
  <img src="https://img.shields.io/badge/Themes-7%20Built--in-8A8F9B" alt="7 Themes" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism TV v6.1.0** strips away loud gradients and clutter in favor of a **restrained, tvOS / Linear-inspired interface** with **7 Light & Dark themes**, hardened WebView security, live tab previews, quick Shield popup, clean Exit shutdown, and broad compatibility (**Android 5.0 Lollipop through Android 17**).

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v6.1.0 (Final Release)

- **Shield Popup:** Tap the toolbar **Shield icon pill** or select **Shield** from the 3-dot menu (`⋮`) for instant global toggle, per-site pause/resume, **Update Shield filters**, rule count, and last-updated timestamp.
- **Exit Confirmation & Full Background Shutdown:** **Exit Prism TV** (3-dot menu or Back on Home) asks before exiting and cleanly cancels active downloads, stops background executors, cancels shared OkHttp calls, clears private tab cache, recycles previews, destroys `WebView`, and removes the task.
- **Live Tab Previews:** Real lightweight `320×180` thumbnails in the Tabs grid (in-memory only, recycled on close/exit).
- **Updated Shield Blocklists:** Added **HaGeZi Pop-up Ads** and **HaGeZi Light** lists alongside uBlock Origin, EasyList, EasyPrivacy, and Peter Lowe's list, plus expanded built-in ad/redirect/tracker domains.
- **Hardened Security & Modern UI:** Includes all `v6.0.0` security fixes (`RedirectGuard` with JUnit tests, removed `LumenGuard` JS bridge, private tab isolation, `GUARD_JS` gating), inline floating Zoom bar, fixed button contrast across all 7 themes, and auto-hide sidebar ON by default.

## Install

1. **Android 5.0 – 17 (recommended):** Download `PrismTV-v6.1.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / Android 4.x TVs:** Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or your TV file manager:
   ```bash
   adb install -r PrismTV-v6.1.0.apk
   ```
4. *(Optional)* Enable in-app system Private DNS switching:
   ```bash
   adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS
   ```

## Remote Controls

| Where | Action |
| --- | --- |
| **Home / Screens** | D-Pad moves between sidebar items and cards • `OK` selects • **Long-press `OK`** removes a pinned site |
| **Web pages** | Arrows move the pointer cursor • `OK` clicks • Push **`Left`** at the left edge to open the sidebar • Push **`Up`** at the top edge to focus the address bar |
| **Menu key** | Shows / hides the left sidebar |
| **Back key** | Closes Find bar → Previous page → Home |

## License

Released under the [MIT License](LICENSE).
