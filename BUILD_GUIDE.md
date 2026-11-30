# Build guide — 3R Player

## One-click build (Windows)
Double-click **`BUILD_APK.bat`**. It installs whatever is missing — **JDK 17** and the **Android SDK** (platform 35, build-tools,
platform-tools) are downloaded into `%USERPROFILE%\3R_Tools` — creates a signing key once, runs the unit tests,
builds a **signed release APK** and copies it to **`OUTPUT\3R_Player.apk`**. It then offers to install it on the phone.
The first run needs internet and takes 5-15 minutes (Gradle + libraries are downloaded). The window never closes by itself (it pauses at the end).

If the build fails, the real compiler errors are printed and saved in **`build_errors.txt`** (full log in `build_log.txt`).
Unit tests that fail are reported as a warning but do not stop the APK.

**Signing key:** generated once in `%USERPROFILE%\3R_Tools\keys` (outside the project). **Back that folder up** — a future update
can only be installed over this version if it is signed with the same key.

## Open in Android Studio instead
*File ▸ Open* → this folder → wait for Gradle sync → *Run ▸ Run 'app'*.

## Tests
- Unit (JVM): `gradlew testDebugUnitTest`
- Instrumented (device/emulator: database, theme persistence, permissions, service): `gradlew connectedDebugAndroidTest`

## Using your own signing key instead
No keys are stored in this project. To use your own:
```
keytool -genkeypair -v -keystore my-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias r3player
```
Copy `keystore.properties.example` to `keystore.properties`, fill in the 4 values, run `BUILD_APK.bat`.
Keep the `.jks` and passwords private (both are git-ignored). Without them, only the debug APK is built.

## Install
`INSTALL.bat` installs `OUTPUT\3R_Player-release.apk` (or the debug one) on a phone connected with USB debugging via `adb`.
Or copy the APK to the phone and open it (allow "install unknown apps").

## Version pins (app/build.gradle.kts, build.gradle.kts)
AGP 8.7.3 · Kotlin 2.0.21 (+Compose compiler plugin) · KSP 2.0.21-1.0.28 · Hilt 2.52 · Compose BOM 2024.12.01 · Media3 1.5.1 · Room 2.6.1 · Gradle 8.11.1.
Newer stable versions can be used; update them together.

## If the first build reports errors
This code was never compiled by its author (see README). Expect to fix a few compile errors; they will be reported with file and line in `build_log.txt`.
