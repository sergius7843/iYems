package io.github.sergius7843.iyems.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import io.github.sergius7843.iyems.core.theme.IYemsTheme

/**
 * Full-player Dynamic Aura atmospheric background:
 * Soft radial + vertical glow across the upper 45% (alpha 0.28f) dissolving seamlessly into Obsidian OLED.
 */
@Composable
fun AuraBackground(
    auraColor: Color,
    modifier: Modifier = Modifier
) {
    val backgroundColor = IYemsTheme.colors.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topGlowHeight = size.height * 0.45f

            // Soft top-center radial bloom
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = 0.28f),
                        auraColor.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(x = size.width * 0.5f, y = size.height * 0.16f),
                    radius = maxOf(size.width * 0.85f, topGlowHeight)
                )
            )

            // Smooth vertical veil dissolving cleanly into ObsidianBg / TrueBlackBg by 45% height
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to auraColor.copy(alpha = 0.14f),
                        0.28f to auraColor.copy(alpha = 0.06f),
                        0.45f to Color.Transparent,
                        1.00f to Color.Transparent
                    )
                )
            )
        }
    }
}
