package io.github.sergius7843.iyems.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.sergius7843.iyems.MainActivity
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.core.theme.ObsidianPalette

class CompactPlayerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        val artworkBitmap = WidgetStateStore.loadCachedArtworkBitmap(snapshot.artworkPath)

        provideContent {
            CompactWidgetContent(
                context = context,
                snapshot = snapshot,
                artworkBitmap = artworkBitmap
            )
        }
    }
}

class CompactPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactPlayerWidget()
}

@Composable
private fun CompactWidgetContent(
    context: Context,
    snapshot: WidgetPlaybackSnapshot,
    artworkBitmap: Bitmap?
) {
    val openPlayerIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(AppConstants.EXTRA_OPEN_PLAYER, snapshot.hasTrack)
    }

    val auraColor = Color(snapshot.auraColorArgb)
    val tintedBg = Color(
        ColorUtils.blendARGB(
            0xFF111114.toInt(),
            snapshot.auraColorArgb,
            if (snapshot.hasTrack) 0.10f else 0.0f
        )
    )

    val titleText = if (snapshot.hasTrack && snapshot.title.isNotBlank()) {
        snapshot.title
    } else {
        context.getString(R.string.widget_idle_title)
    }
    val subtitleText = if (snapshot.hasTrack && snapshot.artist.isNotBlank()) {
        snapshot.artist
    } else {
        context.getString(R.string.widget_idle_subtitle)
    }

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(ColorProvider(tintedBg))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Artwork + Title/Artist open player
        Row(
            modifier = GlanceModifier
                .defaultWeight()
                .clickable(actionStartActivity(openPlayerIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtworkThumb(
                bitmap = artworkBitmap,
                sizeDp = 44,
                cornerDp = 10
            )

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = titleText,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ObsidianPalette.TextPrimary),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitleText,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ObsidianPalette.TextSecondary),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        // Play / Pause pill tinted with Dynamic Aura
        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .cornerRadius(19.dp)
                .background(ColorProvider(auraColor))
                .clickable(
                    actionRunCallback<WidgetPlaybackActionCallback>(
                        actionParametersOf(WIDGET_ACTION_KEY to AppConstants.ACTION_WIDGET_PLAY_PAUSE)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(
                    if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
                ),
                contentDescription = context.getString(
                    if (snapshot.isPlaying) R.string.player_pause_cd else R.string.player_play_cd
                ),
                colorFilter = ColorFilter.tint(ColorProvider(ObsidianPalette.OnAccentDark)),
                modifier = GlanceModifier.size(20.dp)
            )
        }

        Spacer(modifier = GlanceModifier.width(4.dp))

        // Next Track button
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .cornerRadius(18.dp)
                .clickable(
                    actionRunCallback<WidgetPlaybackActionCallback>(
                        actionParametersOf(WIDGET_ACTION_KEY to AppConstants.ACTION_WIDGET_NEXT)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_next),
                contentDescription = context.getString(R.string.player_next_cd),
                colorFilter = ColorFilter.tint(ColorProvider(ObsidianPalette.TextPrimary)),
                modifier = GlanceModifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun WidgetArtworkThumb(
    bitmap: Bitmap?,
    sizeDp: Int,
    cornerDp: Int
) {
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .cornerRadius(cornerDp.dp)
            .background(ColorProvider(ObsidianPalette.SurfaceHighlight)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(cornerDp.dp)
            )
        } else {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_music_note),
                contentDescription = null,
                colorFilter = ColorFilter.tint(ColorProvider(ObsidianPalette.TextMuted)),
                modifier = GlanceModifier.size((sizeDp / 2).dp)
            )
        }
    }
}
