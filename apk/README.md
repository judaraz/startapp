# Android APK Output Directory (`apk/`)

Compiled Android APKs built from the exported Android Studio project (`gradle assembleDebug` / `./gradlew assembleDebug` or via `.github/workflows/build-apk.yml`) are configured in `app/build.gradle.kts` (`copyApksToApkFolder`) to output directly into `apk/`:

- `apk/StartIoAdStudio-debug.apk`
- `apk/StartIoAdStudio-release.apk`
