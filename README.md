# 3R Player

**A premium offline music & video player for Android.**
Designed, developed & owned by **Mohamed Gamil** — Copyright © 2026 Mohamed Gamil. All Rights Reserved.

Kotlin · Jetpack Compose · Material 3 · Media3 (ExoPlayer, MediaSession) · Room · DataStore · Hilt · Coil

> **Status of this delivery.** The full source project, tests and build scripts are here. The project was
> written in an environment with no Android SDK and no access to Maven/Google repositories, so it has **not been
> compiled, the tests have not been run, and no APK exists yet**. Run `BUILD_APK.bat` on a Windows PC (it installs the JDK/SDK itself);
> if the compiler reports errors they are saved in `build_errors.txt` (see BUILD_GUIDE.md). Nothing in this repo claims otherwise.

## Features (implemented in code)
- Library from MediaStore: songs, albums, artists, folders, favorites, recently played/added, most played, videos; instant search; 4 sort modes; multi-select; add to playlist; delete with system confirmation; file details.
- Playlists (Room) with JSON backup/restore, queue management (move/remove/play next), shuffle, repeat one/all, speed, sleep timer (with fade-out), fade-in/out between tracks, skip silence, gapless (ExoPlayer), L/R balance.
- Foreground `MediaSessionService`: notification, lock screen, Bluetooth/headset buttons, home-screen widget, resume of last session.
- Smart audio focus: pause-on-call, resume-after-call, ducking with a user %, restore volume, 4 focus modes.
- Equalizer Pro: 10 faders mapped to the device equalizer, Bass Boost, Virtualizer, Loudness Enhancer, Reverb, 9 presets + custom presets.
- Theme Studio: 10 built-in themes, full editor with live preview, save/edit/delete/reset, JSON export/import, DataStore persistence.
- Floating Capsule (official overlay window, user-granted permission): mini/compact/expanded, wave, controls, progress, swipe-up to hide, size/opacity/position.
- Video player: gestures (brightness, volume, seek, double-tap ±10 s), speed, aspect ratio, rotation, subtitle toggle.
- Lyrics (.lrc next to the file or linked manually), tag editing (library metadata), shake-to-skip (optional).
- Arabic + English, RTL/LTR, text scaling, 60/90/120 Hz request. No INTERNET permission, no account, no analytics.

See **PROJECT_STRUCTURE.md** for the code layout and **BUILD_GUIDE.md** to build and install.

## Known limits (by design / Android rules)
- Voice-message ducking only works if the other app requests audio focus; Android offers no other detection.
- "Crossfade" is a fade-out/fade-in gain ramp, not overlapping playback of two tracks.
- Tag editor changes the Android media database entry, not the tags inside the file.
- The capsule needs "Display over other apps"; some OEMs restrict overlays further.
- The lock-screen player is shown by Android according to the user's system settings.
- The wave animation is decorative (a real spectrum would require the RECORD_AUDIO permission, which this app never requests).
