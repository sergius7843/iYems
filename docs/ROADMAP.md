# iYems — Plan de Implementación por Fases

El agente debe ejecutar **una sola fase por iteración**, verificar compilación con `./gradlew assembleDebug` y esperar validación antes de pasar a la siguiente fase.

---

## Fase 1 — Cimientos, Motor Media3 y Carcasa Obsidian (MVP Reproducible)
**Objetivo:** App compilable e instalable que escanea música local, reproduce en segundo plano con notificación completa y luce el diseño Obsidian + Aura Dinámica.
- Configurar `libs.versions.toml` y `build.gradle.kts` (Compose, Media3, Hilt, Room, DataStore, Coil, Palette, Navigation).
- Implementar `core/theme/` cumpliendo exactamente `docs/DESIGN_SYSTEM.md`.
- Implementar pantalla de Onboarding/Permisos adaptativa (`READ_MEDIA_AUDIO` + `POST_NOTIFICATIONS` en Android 13+; `READ_EXTERNAL_STORAGE` en Android 10–12) explicando que la app es 100% offline y sin rastreo.
- Implementar `LocalAudioScanner` (MediaStore) con soporte de caché de portadas.
- Implementar `MusicPlaybackService` (`MediaSessionService`) con:
  - Reproducción en segundo plano resiliente, `AudioFocus` y pausa al desconectar audífonos.
  - Notificación nativa con Anterior, Play/Pausa, Siguiente + botones personalizados de **Shuffle** y **Repeat**.
- Implementar navegación principal con 4 pestañas limpias: **Canciones**, **Biblioteca**, **Playlists**, **Ajustes** (placeholders limpios para pantallas de Fases 2 y 3).
- Implementar **Pantalla de Canciones** (búsqueda en vivo, ordenamiento, botón de "Aleatorio todo").
- Implementar **Mini-Player flotante** y **Reproductor Completo expandible** con Aura Dinámica, barra de progreso interactiva, física de portada, controles de Shuffle/Repeat independientes y "Detener al terminar esta canción".
- Textos 100% en `values/strings.xml` (EN) y `values-es/strings.xml` (ES).

**Criterio de aceptación:** Se puede reproducir música, cerrar la app de recientes y seguir controlándola desde la notificación sin errores ni cierres.

---

## Fase 2 — Biblioteca Completa, Playlists, Cola Editable y Filtros Anti-Basura
**Objetivo:** Experiencia diaria completa y organización real de música local.
- **Biblioteca:** Pestañas deslizables para **Álbumes** (cuadrícula 2 columnas), **Artistas** y **Carpetas** (navegación real por directorios del almacenamiento).
- **Playlists (Room):** Crear, renombrar, eliminar y agregar/quitar canciones + 3 listas automáticas (*Favoritos*, *Recién agregadas*, *Más escuchadas*).
- **Cola de reproducción editable:** BottomSheet desde el reproductor completo con opción de "Reproducir a continuación", eliminar de la cola y reordenamiento *drag & drop*.
- **Persistencia exacta de sesión:** Guardar y restaurar cola, canción activa y milisegundo exacto al reabrir la app.
- **Filtro anti-basura:** Interruptor **Lista Negra / Lista Blanca** de carpetas (excluyendo por defecto `WhatsApp Audio`, `Recordings`, `Notifications` si existen) + filtro de duración mínima configurable (ej. ocultar pistas menores a 30s).
- **Sleep Timer con Fade-Out:** Presets (15, 30, 45, 60 min o fin de pista) con reducción gradual de volumen en los últimos 10 segundos.
- **Reproducción Gapless** habilitada por defecto.

---

## Fase 3 — Ecualizador Nativo, Widgets Glance y Comunidad/GitHub
**Objetivo:** Audio personalizable, control desde el escritorio y preparación para distribución pública del APK.
- **Ecualizador y Control de Audio (`AudioEffectsManager`):**
  - Ecualizador de bandas dinámico según el dispositivo + presets (*Plano, Bass Boost, Rock, Electrónica, Vocal, Personalizado*).
  - Sliders de **Refuerzo de graves (`BassBoost`)** y **Ganancia (`LoudnessEnhancer`)**.
  - Control de velocidad y tono (`PlaybackParameters`).
  - Persistencia en DataStore y degradación segura si el dispositivo bloquea algún efecto.
- **Widgets de Escritorio (Jetpack Glance):**
  - Widget **Compacto (4x1)**: portada, título, artista, Play/Pausa y Siguiente.
  - Widget **Expandido (4x2)**: portada grande, título, artista, progreso, controles completos y tinte sutil con el color de la portada.
- **Ajustes avanzados y Apoyo:**
  - Toggles de apariencia (*Aura Dinámica On/Off*, *Negro AMOLED Puro*, botón extra de notificación: *Shuffle vs Favorito*).
  - Acceso directo a configuración de batería sin restricciones (útil para HyperOS/MIUI, OneUI, etc.).
  - Apartado discreto **Acerca de y Apoyo**:
    - Bloque de donaciones leyendo `AppLinks.kt` (GitHub Sponsors y soporte modular para enlaces futuros).
    - Botón **Reportar error** que abre GitHub Issues pre-llenando versión de app, versión de Android y modelo de dispositivo.
    - Botón **Sugerir mejora** y botón **Contacto por correo (`mailto:`)**.
    - Botón manual **Buscar actualizaciones** consultando la API pública de GitHub Releases (`https://api.github.com/repos/sergius7843/iYems/releases/latest`).
- **Archivos del repositorio:** Crear `README.md` profesional (EN/ES o EN con badges) y plantillas `.github/ISSUE_TEMPLATE/bug_report.yml` y `feature_request.yml`.

---

## Fase 4 — Extras Post-MVP y Empaquetado Release
- Importar y exportar playlists en formato `.m3u` / `.m3u8`.
- Visor de letras locales sincronizadas (`.lrc` junto al archivo de audio o embebidas).
- Editor básico de metadatos locales (título, artista, álbum).
- Configuración segura de firma de Release APK en `build.gradle.kts` leyendo credenciales desde `local.properties` o variables de entorno (nunca commitear el `.jks`).