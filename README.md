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

## Roadmap

1. Project setup and first home screen (this version)
2. Live panels: weather, ASCII code art, Wi-Fi/data, battery, location
3. Screen time and recent-apps "system processes" (needs Usage Access)
4. Settings, color themes and polish

## Building on a computer (optional)

Install Android Studio, open this folder, and press Run with your phone plugged in (USB debugging on).
From a terminal: `./gradlew assembleDebug`, then find the APK in `app/build/outputs/apk/debug/`.
