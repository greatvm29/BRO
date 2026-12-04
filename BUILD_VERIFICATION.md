# Build verification

## Checks completed for this update

- Kotlin structural checker: **0 errors, 0 warnings across 31 Kotlin and 8 Java files** (`python3 tests/kcheck.py app/src/main/java/com/musicconverter/app`).
- Java core unit tests: **298 passed, 0 failed**.
- Real-MP3 integration suite: **43 passed, 0 failed** (`bash tests/integration.sh`, using FFmpeg and FFprobe).

These are source-level and Java/MP3 checks. The structural Kotlin checker is not a Kotlin compiler.

## Android APK build

The Android Gradle build is configured in `.github/workflows/build-apk.yml`. It runs the checks above, then executes `gradle assembleDebug` and uploads the APK.

A full Android APK compilation was not executed in this packaging environment because it has no Android SDK or Gradle installation, and the archive does not include the Gradle wrapper JAR. Therefore, this package does **not** claim that an APK has already been built or installed. Treat a green **Build debug APK** GitHub Actions run, or a successful Android Studio `assembleDebug`, as APK-build verification.
