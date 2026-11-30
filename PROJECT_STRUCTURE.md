# Project structure

```
3R_PLAYER/
├─ BUILD_APK.bat / INSTALL.bat / gradlew(.bat) / keystore.properties.example
├─ app/src/main/java/com/mohamedgamil/r3player/
│  ├─ R3Application.kt, MainActivity.kt         app entry, Hilt, Coil, refresh rate
│  ├─ domain/            pure Kotlin: models, LibraryOps (sort/search/group), LrcParser, ThemeConfig/Presets, AppSettings
│  ├─ data/
│  │  ├─ db/             Room: favorites, playlists, play stats, EQ presets, lyrics links
│  │  ├─ media/          MediaStore scanner, LibraryRepository (cached), Permissions
│  │  └─ settings/       DataStore: SettingsRepository, ThemeRepository, SessionStore
│  ├─ di/                Hilt modules
│  ├─ audio/             Audio Engine + Media Session
│  │  ├─ PlaybackService      MediaSessionService, ExoPlayer, notification, widget, stats
│  │  ├─ AudioEngine.kt       focus controller, equalizer/effects, balance processor, sleep timer, shake
│  │  ├─ FocusPolicy / EqMath pure, unit-tested logic
│  │  └─ PlayerConnection     UI-side MediaController, queue, session restore
│  ├─ floating/          Floating Capsule (overlay window + Compose)
│  ├─ widget/            Home-screen widget
│  └─ ui/
│     ├─ theme/          Theme Engine (R3Theme, R3Style)
│     ├─ components/     glass, buttons, sliders, color picker, seek bar
│     ├─ viewmodel/      Library / Player / Settings / Theme / Equalizer ViewModels
│     └─ screens/        Onboarding, Home, Playlists, Group detail, Now Playing, Equalizer,
│                        Theme Studio, Settings hub + 13 pages, Video player (Video Engine)
├─ app/src/main/res/     strings (en/ar), themes, adaptive launcher icon, splash, widget
├─ app/src/test/         JVM unit tests
└─ app/src/androidTest/  device tests
```
