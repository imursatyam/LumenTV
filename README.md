# Prism Browser

<p align="center">
  <strong>A calm, fast, ad-blocking Android TV browser with smooth pointer & scroll controls, fullscreen video support, separate Regular & Private Tabs, 7 Light & Dark themes, built-in Downloads Manager, and Android 5.0–17 support.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-5.0%20%E2%80%93%2017-4ADE80" alt="Android TV 5.0 to 17" />
  <img src="https://img.shields.io/badge/Themes-7%20Built--in-8A8F9B" alt="7 Themes" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism Browser v7.1.0** (formerly *Prism TV*) delivers a calm, Chromium/Brave-aligned Android TV browsing experience with smooth 60fps cursor and Direct Scroll modes, full TV remote & keyboard shortcuts, separate Regular and Private tab sections, smart non-nagging redirects, Reader Mode, themed floating notifications, and hardened WebView security.

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v7.1.0

- **UI & Theme Polish:** Private-mode violet top-bar divider & hint, theme-matched `Switch` thumb/track tints (API 23+ guarded), soft dimming of inactive rail items, tabular numerals on clock/counters, fading scroll edges, HTTPS/HTTP/Private badge in the address bar, and sleek themed floating toast pills.
- **Usability & Quick Controls:** Clear (`×`) buttons inside URL, Home Search, and History inputs; one-tap **Paste & Go** clipboard chip; quick domain chips (`.com`, `.in`, `.org`, `.net`); **+ Pin site** button on Home; **Zoom presets** (`85%`, `100%`, `125%`, `150%`); **Close all regular tabs** & **Reopen closed tab**; **Reader Mode** & **Mute tab** toggles.
- **TV Remote & Keyboard Shortcuts:** **Cursor ↔ Direct Scroll** mode toggle (`↖`/`⇅` button or Yellow key), `CH+/CH-` & `PAGE_UP/DOWN` scrolling, Home number keys (`1`–`9` open pinned sites, `0` focuses search), double-press `Back` to jump Home, and USB/Bluetooth keyboard shortcuts (`Ctrl+T`, `Ctrl+N`, `Ctrl+Shift+N`, `Ctrl+W`, `Ctrl+L`, `Ctrl+F`, `Ctrl+R`, `F5`, `Alt+Left/Right`, `Ctrl+±/0`).
- **Glitch Fixes & System Integration:** Custom themed offline/error page with Retry (`onReceivedError` main frame only), `ACTION_VIEW` intent filter for opening `http`/`https` links from other TV apps, hard reload / reset single site data in Shield popup, and stricter lifecycle/null safety.

## Install

1. **Android 5.0 – 17 (recommended):** Download `PrismBrowser-v7.1.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / Android 4.x TVs:** Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or your TV file manager:
   ```bash
   adb install -r PrismBrowser-v7.1.0.apk
   ```
4. *(Optional)* Enable in-app system Private DNS switching:
   ```bash
   adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS
   ```

## Remote & Keyboard Controls

| Where | Action |
| --- | --- |
| **Home** | D-Pad moves between sidebar and cards • **`1`–`9`** opens pinned sites • **`0`** focuses search • **Long-press `OK`** removes a pinned site |
| **Web pages** | Hold arrows for smooth cursor glide (or toggle **Direct Scroll** with **`↖`/`⇅`** / Yellow key) • **`CH+`/`CH-`** scrolls full page • `OK` clicks • **Double-press `Back`** jumps Home |
| **Fullscreen Video** | **Volume Up / Down / Mute** always control TV volume • **Play/Pause/Rewind/FF** control video directly • Arrows show an auto-hiding pointer cursor • **Menu / Back** exits fullscreen |
| **USB/BT Keyboard** | `Ctrl+T` new tab • `Ctrl+Shift+N` private tab • `Ctrl+W` close tab • `Ctrl+L` URL bar • `Ctrl+F` find • `Ctrl+R`/`F5` reload • `Alt+Left/Right` back/forward • `Ctrl+±/0` zoom |
| **Menu key** | Shows / hides the left sidebar (or exits fullscreen video) |

## License

Released under the [MIT License](LICENSE).
