# iYems — Sistema de Diseño: Obsidian OLED + Aura Dinámica

## 1. Dirección Estética (Anti-Genérico)
iYems debe sentirse como un reproductor Hi-Fi minimalista diseñado a mano para pantallas AMOLED.
- **PROHIBIDO** usar la paleta morada/lavanda por defecto de Material 3 (`#6750A4`, tonos pastel genéricos).
- **PROHIBIDO** usar `CardDefaults.elevatedCardColors()` con sombras pesadas o fondos grises planos sin jerarquía.
- **PROHIBIDO** saturar pantallas con badges, íconos innecesarios o botones redundantes. El protagonismo absoluto lo tienen las portadas y la tipografía.

## 2. Tokens de Color
| Token | Hex | Uso |
| :--- | :--- | :--- |
| `ObsidianBg` | `#08080A` | Fondo principal por defecto |
| `TrueBlackBg` | `#000000` | Fondo opcional cuando el usuario activa "AMOLED Puro" en Ajustes |
| `SurfaceElevated` | `#111114` | Mini-player, BottomSheet, barra inferior, contenedores de ajustes |
| `SurfaceHighlight` | `#1B1B20` | Estado presionado, chips activos, filas seleccionadas |
| `HairlineBorder` | `#14FFFFFF` (Blanco al 8%) | Separadores de `1.dp` y bordes sutiles de superficies flotantes |
| `TextPrimary` | `#F5F5F7` | Títulos principales, canción actual |
| `TextSecondary` | `#9A9AA6` | Artistas, subtítulos, metadatos |
| `TextMuted` | `#5E5E6A` | Contadores secundarios, hints, estados inactivos |
| `AccentFallback` | `#F0F0F5` | Acento platino limpio cuando no hay portada o el Aura está desactivada |
| `DangerSoft` | `#FF5C5C` | Acciones destructivas (eliminar playlist) |

### Regla del Aura Dinámica (Dynamic Aura)
- Extraer color dominante/vibrante de la portada usando `androidx.palette.graphics.Palette` (en `Dispatchers.Default`, cacheado por `albumId` para evitar recalcular en scroll).
- **Control de contraste obligatorio:** Normalizar el brillo/saturación del color extraído (en HSL, mantener `lightness` entre `0.35f` y `0.62f` para acentos sobre oscuro) para garantizar legibilidad con texto claro.
- **Aplicación:**
  - En el reproductor completo: gradiente radial/vertical muy suave en el 45% superior (`auraColor.copy(alpha = 0.28f)` difuminándose hacia `ObsidianBg`).
  - En el mini-reproductor: barra de progreso superior de `2.dp` teñida con `auraColor` y un brillo sutil de fondo (`alpha = 0.12f`).
  - En la lista de canciones: solo el título y un micro-indicador animado de la pista en reproducción usan el acento.
- **Toggle en Ajustes:** El usuario puede desactivar el Aura Dinámica (vuelve a `AccentFallback`) o activar `TrueBlackBg` (`#000000`).

## 3. Tipografía y Jerarquía
- Usar familia sans-serif geométrica limpia (incluir **Plus Jakarta Sans** o **Inter** en `res/font/`, con fallback limpio del sistema).
- **Regla estricta de números tabulares:** Todos los tiempos (`02:14 / 04:05`), conteos y frecuencias del ecualizador (`60 Hz`, `+3.5 dB`) DEBEN llevar `fontFeatureSettings = "tnum"` para evitar vibración horizontal al actualizarse cada segundo.
- Escala sugerida:
  - Título de pantalla: `24.sp`, Bold, `letterSpacing = (-0.5).sp`.
  - Título en Reproductor Completo: `22.sp`, SemiBold, `maxLines = 1` con `basicMarquee()` solo si desborda.
  - Título en fila de lista: `15.sp`, Medium, `maxLines = 1`, `TextOverflow.Ellipsis`.
  - Subtítulo (Artista · Álbum): `13.sp`, Normal, `TextSecondary`.
  - Metadatos técnicos (ej. `FLAC · 44.1 kHz`): `11.sp`, Medium, `FontFamily.Monospace`, `TextMuted`.

## 4. Geometría y Espaciados
- Márgenes horizontales de pantalla: `16.dp` (listas) y `24.dp` (reproductor completo).
- Radios de esquina:
  - Portada en lista (`48.dp x 48.dp`): `10.dp`.
  - Portada en cuadrícula de álbumes: `14.dp`.
  - Portada en Reproductor Completo: `20.dp`.
  - Contenedor del Mini-Player flotante: `16.dp` con borde `1.dp` (`HairlineBorder`), separado `8.dp` de los bordes laterales y justo encima de la barra de navegación.
- Altura de fila de canción: `64.dp` mínimo para toque cómodo.

## 5. Reglas de Movimiento y Microinteracciones
1. **Mini-Player Expandible (Morphing Sheet):** Al tocar o arrastrar hacia arriba el mini-reproductor, se expande de forma continua hasta cubrir toda la pantalla (evitar saltos bruscos de navegación). Al arrastrar hacia abajo, colapsa suavemente.
2. **Física de la Portada:** En el reproductor completo, la portada anima su escala según `isPlaying`:
   - Reproduciendo: `scale = 1.0f`, `alpha = 1.0f`.
   - En pausa: `scale = 0.90f`, `alpha = 0.82f`.
   - Animación: `animateFloatAsState` con `spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)`.
3. **Crossfade de Aura:** Todo cambio de color al pasar de canción usa `animateColorAsState(animationSpec = tween(durationMillis = 600))`.
4. **Feedback Háptico:** Disparar `HapticFeedbackType.TextHandleMove` o `LongPress` sutil en botones de Play/Pausa, cambio de modo Shuffle/Repeat y al arrastrar elementos en la cola.