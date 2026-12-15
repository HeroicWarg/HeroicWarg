# HeroicWarg Launcher

A red-on-black "tactical hacker" home screen for Android, inspired by the eDEX-UI look.

Built with Kotlin and Jetpack Compose. Works on Android 10 and newer, made for an Android 16 phone.

## Install on your phone (no Android Studio needed)

1. Open the repository's **Actions** tab on GitHub and click the latest green **Build APK** run.
2. Scroll to **Artifacts** and download **HeroicWarg-launcher-apk**. It downloads as a `.zip`.
3. On your phone, open the zip and tap `app-debug.apk`. If Android asks, allow your browser or file manager to **install unknown apps**.
4. Press the Home button. Android asks which home app to use: pick **HeroicWarg** and choose **Always**.
   If it doesn't ask, go to **Settings > Apps > Default apps > Home app** and pick HeroicWarg.

To go back to your old launcher, choose it again in **Settings > Apps > Default apps > Home app**.

## Using it

- The right-edge strip is your favorites dock (Claude, Gemini, Instagram, InShot, Duolingo/Duo, WhatsApp, Wallet, GPay), shown with their app icons. A dim two-letter tag means that app is not installed.
- Swipe up anywhere on the home screen, or tap **:::** at the bottom of the dock, to open the full app list.
- Type part of an app's name to filter. Press Enter on the keyboard to open the top match.
- Press Back to return to the home screen.
- **Hold** anywhere on the home screen (or tap **[CFG]** in the app list, or type `config`) to open settings:
  - Color theme: red, green, cyan, amber or purple.
  - Effects: scan lines, text glow, boot sequence.
  - Permissions: one place to grant default home app, location (for weather) and usage access (for screen time and processes).
  - Hidden apps: tap an app to hide it from the app list.

## Permissions it uses

- **Location (approximate):** finds your city for the weather and location panels. Weather comes from the free Open-Meteo service.
- **Usage access:** reads today's app usage for the screen time and system processes panels. Grant it in settings; it never leaves your phone.
- **Internet / network state:** weather, and the Wi-Fi/data panel.

## Roadmap

1. Project setup and first home screen (done)
2. Live panels: weather, ASCII code art, Wi-Fi/data, battery, location (done)
3. Screen time and recent-apps "system processes" (done)
4. Settings, color themes, boot sequence and polish (done)

## Building on a computer (optional)

Install Android Studio, open this folder, and press Run with your phone plugged in (USB debugging on).
From a terminal: `./gradlew assembleDebug`, then find the APK in `app/build/outputs/apk/debug/`.
