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

**Prism TV v6.0.0** strips away loud gradients and clutter in favor of a **restrained, tvOS / Linear-inspired interface** with **7 Light & Dark themes**, hardened WebView security, fast browsing controls right on the toolbar, and broad compatibility (**Android 5.0 Lollipop through Android 17**).

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v6.0.0

- **4 Core Security Fixes:**
  - `RedirectGuard` validates the *actual* URL host being loaded and blocks unwrapped redirect destinations matching the blocklist (with JUnit tests).
  - Removed the `LumenGuard` JavaScript bridge (`addJavascriptInterface`); taps are recorded natively via `WebView.hitTestResult`.
  - Private tabs force `LOAD_NO_CACHE`, disable cookies & third-party cookies, clear cache on close, never persist URLs, and explain WebView's shared-process storage limits.
  - `GUARD_JS` respects both Shield off and per-site pause.
- **Hardened WebView & Downloads:** `allowBackup="false"`, disabled file/universal file access, disabled geolocation, `MIXED_CONTENT_NEVER_ALLOW`, third-party cookies off by default, denies `onPermissionRequest`, clearer SSL certificate error reasons, and download filename/URL sanitization.
- **Fixed Solid White Buttons Bug:** Custom toolbar and zoom buttons render cleanly across all 7 themes (`Light`, `Paper`, `Carbon`, `OLED Black`, `Slate`, `Espresso`, `Pine`).
- **Shield Icon Pill & Active Sidebar:** Compact shield icon + blocked count pill tinted by protection state, left-edge active indicator bar on the sidebar, and **auto-hide sidebar ON by default**.
- **Inline Floating Zoom Bar:** Open **Zoom (N%)** from the 3-dot menu (`⋮`) to adjust `−  100%  +  Reset  ×` repeatedly without reopening the menu.
- **Wider Android TV Compatibility (`minSdk 21`):** Supports **Android 5.0 Lollipop → Android 17** in one APK.

## Install

1. **Android 5.0 – 17 (recommended):** Download `PrismTV-v6.0.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / Android 4.x TVs:** Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or your TV file manager:
   ```bash
   adb install -r PrismTV-v6.0.0.apk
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
