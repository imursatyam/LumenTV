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

**Prism TV v5.1.0** strips away loud gradients and clutter in favor of a **restrained, tvOS / Linear-inspired interface** with **7 Light & Dark themes**, fast browsing controls right on the toolbar, and broad compatibility (**Android 5.0 Lollipop through Android 17**).

> **Using Android 4.x or an ultra-low-RAM TV box?**
> Install [**Prism TV v3.0.0 (`77 KB`)**](https://github.com/imursatyam/LumenTV/releases/tag/v3.0.0), which uses zero extra libraries.

## What's New in v5.1.0

- **7 Built-in Light & Dark Themes** *(Settings → Appearance)*:
  - **Light (White)** *(pure white, Material 3 Light)*
  - **Paper (Warm Light)** *(soft reading light theme)*
  - **Carbon** *(default — neutral tvOS charcoal)*
  - **OLED Black** *(true `#000000` for OLED displays)*
  - **Slate** *(GitHub Dark blue-gray)*
  - **Espresso** *(warm cinema charcoal)*
  - **Pine** *(muted forest dark)*
- **Shield & Tabs Side-by-Side on the Toolbar:** Live `Shield N` pill directly beside the `Tabs (N)` count button right next to the URL bar — tap to open Shield / Tabs, or **long-press Shield** to toggle protection instantly.
- **Complete Browser Settings:**
  - **Darken bright websites** toggle (force-dark CSS while preserving images/videos)
  - **Cursor speed** picker (`Slow` / `Normal` / `Fast`)
  - **JavaScript**, **Third-party cookies**, **Block images (Data Saver)**, **Confirm before downloading**, and **Reset zoom**
  - **Paused sites manager** inside Shield to inspect or resume whitelisted domains
  - **Reset all settings to defaults** (keeps bookmarks, history & downloads)
- **Wider Android TV Compatibility (`minSdk 21`):** Supports **Android 5.0 Lollipop → Android 17** in one APK.
- **Performance & Memory Optimization:** Single shared `OkHttpClient` singleton across favicons, downloads, filter updates, and GitHub release checks.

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
