# DarOld Launcher

Minimal black-and-white Android home screen prototype.

## Build
GitHub Actions builds a debug APK on pushes to `main` and via manual workflow dispatch.

## Compatibility
The app declares `minSdk 5` (Android 2.0). This is a legacy compatibility target, not a guarantee of testing on every Android 2.0–6.0 device. The project currently uses a modern Android Gradle Plugin and Android SDK, so old devices still need real-device testing.

## APK
After a successful Actions run, download the `DarOld-Launcher-debug` artifact, unzip it, and install `app-debug.apk`.

Build trigger update.
