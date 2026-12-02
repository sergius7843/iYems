# iYems — Especificación Técnica y Arquitectura

## 1. Identidad del Proyecto
- **Nombre de la app:** iYems
- **Package / Application ID:** `io.github.sergius7843.iyems`
- **Repositorio:** `https://github.com/sergius7843/iYems`
- **Licencia:** MIT
- **Plataforma:** Android Nativo (Kotlin), `minSdk = 29` (Android 10+), `targetSdk = 35`
- **Filosofía:** Reproductor local de música 100% enfocado en el audio, rápido, open-source, sin anuncios, sin "reels" y con **CERO telemetría o trackers**.

## 2. Reglas Inquebrantables (Guardrails)
1. **Cero librerías obsoletas:** Usar exclusivamente `androidx.media3.*` (ExoPlayer + MediaSession). PROHIBIDO usar `com.google.android.exoplayer2.*`.
2. **Cero telemetría ni Google Play Services:** Prohibido agregar Firebase, Analytics, Crashlytics, AdMob o SDKs propietarios de rastreo.
3. **Internacionalización obligatoria (EN + ES):** Prohibido escribir texto visible al usuario hardcodeado en Composables. Todo texto va en `res/values/strings.xml` (Inglés por defecto) y `res/values-es/strings.xml` (Español).
4. **Resiliencia en AudioFX:** Toda inicialización de `Equalizer`, `BassBoost` y `LoudnessEnhancer` debe ir envuelta en manejo seguro (`try/catch`) verificando disponibilidad del hardware para evitar cierres forzados en dispositivos con ROMs restrictivas.
5. **Desacoplamiento estricto:** La UI jamás instancia ni controla directamente `ExoPlayer`; toda comunicación ocurre mediante `MediaController` conectado a `MusicPlaybackService`.
6. **Enlaces centralizados:** Todos los enlaces externos (GitHub Repo, Issues, Releases API, GitHub Sponsors, Email de contacto) deben vivir en un único archivo `core/config/AppLinks.kt`.

## 3. Stack Tecnológico
- **UI:** Jetpack Compose + Material 3 (personalizado según `docs/DESIGN_SYSTEM.md`), Navigation Compose.
- **Audio y Segundo Plano:** AndroidX Media3 (`media3-exoplayer`, `media3-session`).
- **Efectos de Audio:** `android.media.audiofx` (`Equalizer`, `BassBoost`, `LoudnessEnhancer`) vinculados al `audioSessionId` activo de ExoPlayer (escuchando `onAudioSessionIdChanged`).
- **Widget de Escritorio:** Jetpack Glance (`glance-appwidget`, `glance-material3`).
- **Persistencia:**
  - `MediaStore` para lectura e indexado rápido de audio local (MP3, FLAC, OGG, WAV, M4A, OPUS).
  - `Room` (con KSP) para Playlists personalizadas, Favoritos, Historial/Conteo de reproducciones, Carpetas incluidas/excluidas y Cola persistida.
  - `DataStore Preferences` para configuración del usuario, presets del ecualizador, modo de repetición/aleatorio y última posición reproducida.
- **Inyección de Dependencias:** Hilt (con KSP).
- **Imágenes y Color Dinámico:** Coil (Compose) + `androidx.palette:palette-ktx`.
- **Concurrencia:** Kotlin Coroutines + StateFlow / SharedFlow.

## 4. Arquitectura de Carpetas (Clean MVVM)
```text
io.github.sergius7843.iyems/
├── core/
│   ├── config/          # AppLinks.kt, AppConstants.kt
│   ├── theme/           # Color.kt, Type.kt, Theme.kt, DynamicAura.kt
│   └── util/            # TimeFormatter, DeviceInfoHelper, PermissionHelper
├── data/
│   ├── local/
│   │   ├── db/          # Room Database, DAOs, Entities
│   │   ├── datastore/   # UserPreferencesRepository
│   │   └── mediastore/  # LocalAudioScanner (MediaStore queries)
│   └── repository/      # MusicRepositoryImpl, PlaylistRepositoryImpl
├── domain/
│   ├── model/           # Song, Album, Artist, Folder, Playlist, PlaybackState, EqState
│   └── repository/      # Interfaces
├── player/
│   ├── MusicPlaybackService.kt   # MediaSessionService + Custom Notification Commands
│   ├── MusicController.kt        # MediaController wrapper exposing StateFlow
│   ├── AudioEffectsManager.kt    # Safe Equalizer / BassBoost / LoudnessEnhancer
│   └── SleepTimerManager.kt      # Timer with 10s smooth fade-out
├── ui/
│   ├── components/      # MiniPlayer, MorphingPlayerSheet, SongRow, AlbumArt, AuraBackground
│   ├── navigation/      # AppNavGraph, BottomNavBar
│   ├── onboarding/      # PermissionScreen (API 29-32 vs API 33+ adaptive)
│   ├── songs/           # SongsScreen
│   ├── library/         # LibraryScreen (Albums, Artists, Folders)
│   ├── playlists/       # PlaylistsScreen + PlaylistDetailScreen
│   ├── player/          # FullPlayerScreen + QueueSheet + LyricsView
│   ├── equalizer/       # EqualizerScreen
│   └── settings/        # SettingsScreen + FolderFilterScreen + AboutSupportScreen
└── widget/
    ├── CompactPlayerWidget.kt    # Glance 4x1
    └── ExpandedPlayerWidget.kt   # Glance 4x2