# Prism Browser

<p align="center">
  <strong>A calm, fast, ad-blocking Android TV browser with smooth pointer controls, fullscreen video support, separate Regular & Private Tabs, 7 Light & Dark themes, built-in Downloads Manager, and Android 5.0–17 support.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-5.0%20%E2%80%93%2017-4ADE80" alt="Android TV 5.0 to 17" />
  <img src="https://img.shields.io/badge/Themes-7%20Built--in-8A8F9B" alt="7 Themes" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism Browser v7.0.0** (formerly *Prism TV*) delivers a Chromium/Brave-aligned browsing experience on Android TV: smooth 60fps pointer movement, proper fullscreen video remote handling, separate Regular and Private tab sections, non-nagging smart redirect protection, and hardened WebView security.

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v7.0.0

- **Renamed to Prism Browser:** Cleaner browser branding with the **Browser** suffix (keeps package ID `tv.lumen.browser` so upgrades work seamlessly).
- **Smooth 60fps Cursor & Hover:** Replaced choppy pixel-step jumps with density-scaled frame-animated movement, smooth acceleration, hover events (`ACTION_HOVER_MOVE`), click pulse feedback, and smoother edge scrolling.
- **Fullscreen Video & Remote Fixes:** Volume Up / Down / Mute keys always pass straight to the TV system; added hardware media key support (Play/Pause/Rewind/Fast-Forward); enabled immersive fullscreen + `FLAG_KEEP_SCREEN_ON`; locked background focus so D-Pad never jumps to hidden sidebar/toolbar buttons; added an auto-hiding fullscreen cursor overlay for video controls.
- **Separate Tabs & Private Tabs Sections:** The Tabs screen now cleanly separates **Tabs** and **Private Tabs** with independent counts, empty states, and a **Close all private** button.
- **Smart Chromium-Style Redirects:** Legitimate user clicks to non-blocked websites now open directly without nagging "Allow / Block" popups every time. Known ad/popunder hosts and unrequested background auto-redirects are still blocked automatically. Added an optional **Ask before opening other sites (strict mode)** switch in Shield (with an **Always allow** button).
- **UI Focus & Dialog Polish:** Switching screens now reliably places focus on the active screen, bookmark cards no longer clip on focus zoom, the soft keyboard hides automatically on navigation, JS `alert`/`confirm`/`prompt` dialogs match your active theme, and the temporary popup `WebView` has JS disabled.
- **Auto-Release CI Workflow:** Pushing to `main` automatically builds, tests, reads `versionName` from Gradle, and publishes a GitHub Release with `PrismBrowser-v<version>.apk`.

## Install

1. **Android 5.0 – 17 (recommended):** Download `PrismBrowser-v7.0.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / Android 4.x TVs:** Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or your TV file manager:
   ```bash
   adb install -r PrismBrowser-v7.0.0.apk
   ```
4. *(Optional)* Enable in-app system Private DNS switching:
   ```bash
   adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS
   ```

## Remote Controls

| Where | Action |
| --- | --- |
| **Home / Screens** | D-Pad moves between sidebar items and cards • `OK` selects • **Long-press `OK`** removes a pinned site |
| **Web pages** | Hold arrows for smooth cursor glide • `OK` clicks • Push **`Left`** at left edge to open sidebar • Push **`Up`** at top edge to focus address bar |
| **Fullscreen Video** | **Volume Up / Down / Mute** always control TV volume • **Play/Pause/Rewind/FF** control video directly • Arrows show an auto-hiding pointer cursor • **Menu / Back** exits fullscreen |
| **Menu key** | Shows / hides the left sidebar (or exits fullscreen video) |
| **Back key** | Exits fullscreen → Closes Find/Zoom bar → Unfocuses URL bar → Previous page → Home → Exit prompt |

## License

Released under the [MIT License](LICENSE).
