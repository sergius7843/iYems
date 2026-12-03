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
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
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
import io.github.sergius7843.iyems.domain.model.NotificationExtraAction

class ExpandedPlayerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetStateStore.readSnapshot(context)
        val artworkBitmap = WidgetStateStore.loadCachedArtworkBitmap(snapshot.artworkPath)

        provideContent {
            ExpandedWidgetContent(
                context = context,
                snapshot = snapshot,
                artworkBitmap = artworkBitmap
            )
        }
    }
}

class ExpandedPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExpandedPlayerWidget()
}

@Composable
private fun ExpandedWidgetContent(
    context: Context,
    snapshot: WidgetPlaybackSnapshot,
    artworkBitmap: Bitmap?
) {
    val openPlayerIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(AppConstants.EXTRA_OPEN_PLAYER, snapshot.hasTrack)
    }

    val auraColor = Color(snapshot.auraColorArgb)
    val tintedSurface = Color(
        ColorUtils.blendARGB(
            0xFF0E0E12.toInt(),
            snapshot.auraColorArgb,
            if (snapshot.hasTrack) 0.16f else 0.0f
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

    val extraActive = when (snapshot.extraAction) {
        NotificationExtraAction.SHUFFLE -> snapshot.shuffleEnabled
        NotificationExtraAction.FAVORITE -> snapshot.isFavorite
    }
    val extraIconRes = when (snapshot.extraAction) {
        NotificationExtraAction.SHUFFLE -> {
            if (snapshot.shuffleEnabled) R.drawable.ic_notif_shuffle_on
            else R.drawable.ic_notif_shuffle_off
        }

        NotificationExtraAction.FAVORITE -> {
            if (snapshot.isFavorite) R.drawable.ic_notif_favorite_on
            else R.drawable.ic_notif_favorite_off
        }
    }
    val extraContentDesc = when (snapshot.extraAction) {
        NotificationExtraAction.SHUFFLE -> context.getString(
            if (snapshot.shuffleEnabled) R.string.player_shuffle_on_cd
            else R.string.player_shuffle_off_cd
        )

        NotificationExtraAction.FAVORITE -> context.getString(R.string.player_favorite_cd)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(ColorProvider(tintedSurface))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Top row: Larger artwork + metadata
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity(openPlayerIntent)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetArtworkThumb(
                bitmap = artworkBitmap,
                sizeDp = 58,
                cornerDp = 12
            )

            Spacer(modifier = GlanceModifier.width(12.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = titleText,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ObsidianPalette.TextPrimary),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = subtitleText,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(ObsidianPalette.TextSecondary),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        // Snapshot Progress Indicator (updated only on discrete events, never every second)
        LinearProgressIndicator(
            progress = snapshot.progressFraction,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(3.dp)
                .cornerRadius(2.dp),
            color = ColorProvider(auraColor),
            backgroundColor = ColorProvider(ObsidianPalette.SurfaceHighlight)
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Bottom row: Full Transport Controls (Extra [Shuffle/Fav] | Prev | Play/Pause | Next)
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Secondary button synchronized with Settings preference (Shuffle vs Favorite)
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(40.dp)
                    .cornerRadius(12.dp)
                    .clickable(
                        actionRunCallback<WidgetPlaybackActionCallback>(
                            actionParametersOf(WIDGET_ACTION_KEY to AppConstants.ACTION_WIDGET_TOGGLE_EXTRA)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(extraIconRes),
                    contentDescription = extraContentDesc,
                    colorFilter = ColorFilter.tint(
                        ColorProvider(if (extraActive) auraColor else ObsidianPalette.TextMuted)
                    ),
                    modifier = GlanceModifier.size(20.dp)
                )
            }

            // Previous
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(40.dp)
                    .cornerRadius(12.dp)
                    .clickable(
                        actionRunCallback<WidgetPlaybackActionCallback>(
                            actionParametersOf(WIDGET_ACTION_KEY to AppConstants.ACTION_WIDGET_PREVIOUS)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_prev),
                    contentDescription = context.getString(R.string.player_previous_cd),
                    colorFilter = ColorFilter.tint(ColorProvider(ObsidianPalette.TextPrimary)),
                    modifier = GlanceModifier.size(24.dp)
                )
            }

            // Hero Play / Pause
            Box(
                modifier = GlanceModifier
                    .size(44.dp)
                    .cornerRadius(22.dp)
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
                    modifier = GlanceModifier.size(22.dp)
                )
            }

            // Next
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(40.dp)
                    .cornerRadius(12.dp)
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
                    modifier = GlanceModifier.size(24.dp)
                )
            }
        }
    }
}
