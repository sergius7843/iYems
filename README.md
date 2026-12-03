# iYems

**Pure local Hi-Fi music player for Android — handcrafted with Obsidian OLED aesthetics, Dynamic Aura, and zero tracking.**

[![Platform](https://img.shields.io/badge/Android-10%2B%20(API%2029–35)-111114?style=flat-square&logo=android&logoColor=F5F5F7)](https://github.com/sergius7843/iYems)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%20%2B%20Compose-111114?style=flat-square&logo=kotlin&logoColor=F5F5F7)](https://kotlinlang.org)
[![Media3](https://img.shields.io/badge/AndroidX-Media3%20ExoPlayer-111114?style=flat-square)](https://developer.android.com/media/media3)
[![Telemetry](https://img.shields.io/badge/Telemetry-Zero-111114?style=flat-square)](https://github.com/sergius7843/iYems)
[![License: MIT](https://img.shields.io/badge/License-MIT-111114?style=flat-square)](LICENSE)

---

## Philosophy

iYems is built for people who own their local music library (`MP3`, `FLAC`, `OGG`, `WAV`, `M4A`, `OPUS`) and want a fast, quiet, distortion-free player without bloat:

- **100% Ad-Free & Zero Telemetry:** No Firebase, no Google Play Services, no Analytics, no Crashlytics, and no background network requests. The `INTERNET` permission is used exclusively when you manually tap **Check for Updates** in Settings.
- **Obsidian OLED + Dynamic Aura:** Designed specifically for AMOLED panels (`#08080A` Obsidian default + optional `#000000` Pure Black mode), `1.dp` 8%-white hairline surfaces, Plus Jakarta Sans with tabular numerals (`tnum`), and contrast-normalized Dynamic Aura accents extracted asynchronously from album artwork.
- **English & Spanish:** Fully localized (`EN` / `ES`) with zero hardcoded UI copy.

---

## Features

- **Resilient Media3 Playback Engine:** Foreground `MediaSessionService` with `AudioFocus`, automatic pause on headphone/Bluetooth disconnect, **Gapless playback**, and persistent notification controls that survive swiping the app from Recents.
- **Morphing Mini-Player → Full Player:** Tap or drag upward smoothly into the full-screen player featuring spring-animated artwork physics, interactive seek bar, marquee titles, and subtle haptic feedback.
- **Full Local Library:** Swipeable **Albums** (2-column grid), **Artists**, and real storage **Folders** (`MediaStore.Audio.Media.RELATIVE_PATH`), plus live search and persistent sort orders.
- **Room Playlists & Smart Lists:** Create, rename, and delete local playlists alongside automatic **Favorites**, **Recently Added**, and **Most Played** (counted only after real listening).
- **Smart Editable Queue:** Drag-and-drop reordering with haptics, swipe/tap removal, intelligent deduplication for *Play Next* and *Add to End of Queue*, and **exact cold-start session restoration** (resumes paused at the exact millisecond).
- **Anti-Junk Filters:** Real-time **Blacklist / Whitelist** folder filtering (auto-detecting `WhatsApp Audio`, `Recordings`, `Notifications`, `Alarms`, `Ringtones`) and configurable minimum track duration (`0s / 15s / 30s / 60s`).
- **Service-Scoped Sleep Timer:** `15 / 30 / 45 / 60 min` or *End of current track* with a smooth **10-second volume fade-out** and automatic volume restoration.
- **Native Equalizer & Audio FX:** Dynamic device band Equalizer with presets (*Flat, Bass Boost, Rock, Electronic, Vocal, Custom*), **Bass Boost**, **Loudness Enhancer**, and **Speed & Pitch** controls — safely wrapped for OEM ROM resilience.
- **Jetpack Glance Home Screen Widgets:** **Compact (4x1)** and **Expanded (4x2)** Obsidian widgets with Dynamic Aura tint, `<= 220x220 px` cached artwork, and configurable secondary Shuffle/Favorite button synced with media notifications.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **UI & Motion** | Jetpack Compose, Material 3 (custom Obsidian tokens), Navigation Compose |
| **Audio Engine** | AndroidX Media3 (`media3-exoplayer`, `media3-session`) |
| **Audio Effects** | `android.media.audiofx` (`Equalizer`, `BassBoost`, `LoudnessEnhancer`) |
| **Home Widgets** | Jetpack Glance (`glance-appwidget`, `glance-material3`) |
| **Persistence** | `MediaStore`, Room (KSP), Preferences DataStore |
| **DI & Async** | Hilt (KSP), Kotlin Coroutines, `StateFlow` / `SharedFlow` |
| **Artwork & Color** | Coil Compose, `androidx.palette:palette-ktx` |

---

## Building from Source

### Prerequisites
- Android Studio Ladybug+ (or JDK 17–21)
- Android SDK `compileSdk = 36`, `minSdk = 29` (Android 10+)

### Commands
```bash
git clone https://github.com/sergius7843/iYems.git
cd iYems
./gradlew assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. To install directly onto a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Support & Contributing

Bug reports and feature suggestions are welcome via [GitHub Issues](https://github.com/sergius7843/iYems/issues).
If you find iYems useful, feel free to star the repository or contribute pull requests.

## License

iYems is open-source software licensed under the [MIT License](LICENSE).
