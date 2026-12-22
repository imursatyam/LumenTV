# Lumen TV Browser

A lightweight Android TV browser (about 2 MB) built on the system WebView.

## Features
- **Ad blocker** that reads uBlock Origin filters, EasyList, EasyPrivacy and Peter Lowe's list. Lists download on first launch and can be refreshed in Settings. It blocks by domain, honors exceptions, handles third-party and resource-type options, and hides ad boxes with the lists' own selectors.
- **Redirect and popup guard**: compares what you pressed with where the page tries to send you. Auto-redirects and unrequested popups are blocked, and a press that leads to a different site than the link pressed asks Allow or Block. Links that try to launch other apps are blocked.
- **DNS settings**: Automatic, Off, AdGuard, Cloudflare, Google, Quad9 or a custom host, applied as the system Private DNS. Grant the permission once:
  `adb shell pm grant tv.lumen.browser android.permission.WRITE_SECURE_SETTINGS`
- **TV remote friendly**: focus ring on every control, an on-screen cursor for web pages (arrows move, OK taps, push past the top or bottom edge to scroll), fullscreen video.

Not included: the uBlock Origin extension itself (it needs a browser engine with extension support) and YouTube in-video ad removal.

## Build
- **Android Studio** (Koala or newer): open the folder and choose Build > Build APK(s).
- **Termux on Android**: `bash termux-build.sh`, then find the APK at `app/build/outputs/apk/release/app-release.apk`.
- **GitHub Actions**: every push builds the APK. Download it from the run's Artifacts (`lumen-tv-apk`).

## Remote keys
- Home: arrows move between tiles, OK opens.
- Web pages: arrows move the cursor, OK taps.
- Menu: jump to the address bar. Back: previous page, then Home.
