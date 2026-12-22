# Prism TV

<p align="center">
  <strong>A calm, fast, ad-blocking Android TV browser with 5 curated themes, built-in Downloads Manager, real favicons, Private Tabs, and Android 5.0–17 support.</strong>
</p>

<p align="center">
  <a href="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml"><img src="https://github.com/imursatyam/LumenTV/actions/workflows/build.yml/badge.svg" alt="Build APK" /></a>
  <a href="https://github.com/imursatyam/LumenTV/releases/latest"><img src="https://img.shields.io/github/v/release/imursatyam/LumenTV?label=release" alt="Latest Release" /></a>
  <img src="https://img.shields.io/badge/Android%20TV-5.0%20%E2%80%93%2017-4ADE80" alt="Android TV 5.0 to 17" />
  <img src="https://img.shields.io/badge/Themes-5%20Built--in-8A8F9B" alt="5 Themes" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT License" /></a>
</p>

---

**Prism TV v5.0.0** strips away loud gradients and clutter in favor of a **restrained, tvOS / Linear-inspired dark interface** designed for real 10-foot TV viewing, lower RAM usage, and broad compatibility (**Android 5.0 Lollipop through Android 17**).

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v5.0.0

- **Restrained TV-first UI:** Flat neutral surfaces, single `1dp` hairline dividers, calm monochrome rail icons, crisp high-contrast D-Pad focus rings, and zero neon/gradient clutter.
- **5 Built-in Themes:** Switch instantly in **Settings → Appearance**:
  - **Carbon** *(default — neutral tvOS charcoal)*
  - **OLED Black** *(true `#000000` for OLED displays)*
  - **Slate** *(GitHub Dark blue-gray)*
  - **Espresso** *(warm cinema charcoal)*
  - **Pine** *(muted forest dark)*
- **Wider Android TV Compatibility (`minSdk 21`):** Supports **Android 5.0 Lollipop → Android 17** in one APK (covers every official Android TV ever shipped).
- **Performance & Memory Optimization:** Consolidated all networking (`FaviconCache`, `DownloadEngine`, filter list updates, release checks) into a **single shared `OkHttpClient` singleton**, removed multi-layer radial background overdraw, and kept R8 shrinking enabled (`~1.8 MB`).
- **Full Browser Feature Set:** Built-in **Downloads Manager** (progress, speed, Cancel/Retry/Delete, direct URL paste, `FileProvider` Open), real cached **favicons**, **Tabs** + **Private/Incognito tabs**, **Search Engine Picker** (DuckDuckGo, Google, Brave, Bing, Startpage), **Voice Search**, **Shield blocked-domain log**, **History search**, **Find in Page**, **Desktop/Mobile UA**, **Auto-hide sidebar**, **Zoom (`70%–180%`)**, **Private DNS**, and **GitHub Releases update checker**.

## Install

1. **Android 5.0 – 17 (recommended):** Download `PrismTV-v5.0.0.apk` from [**Latest Release**](https://github.com/imursatyam/LumenTV/releases/latest).
2. **Very old / Android 4.x TVs:** Download `PrismTV-v3.0.0.apk` (`77 KB`) from [**v3.0.0 Release**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0).
3. Sideload via ADB or your TV file manager:
   ```bash
   adb install -r PrismTV-v5.0.0.apk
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
