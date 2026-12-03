package io.github.sergius7843.iyems.widget

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import io.github.sergius7843.iyems.core.config.AppConstants
import io.github.sergius7843.iyems.player.MusicPlaybackService

val WIDGET_ACTION_KEY = ActionParameters.Key<String>("iyems_widget_action")

/**
 * Dispatches Home Screen widget playback commands directly to MusicPlaybackService,
 * waking it in foreground mode when needed even after the app was closed from Recents.
 */
class WidgetPlaybackActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val action = parameters[WIDGET_ACTION_KEY] ?: AppConstants.ACTION_WIDGET_PLAY_PAUSE
        val serviceIntent = Intent(context, MusicPlaybackService::class.java).apply {
            this.action = action
        }

        val needsForeground = action == AppConstants.ACTION_WIDGET_PLAY_PAUSE ||
            action == AppConstants.ACTION_WIDGET_NEXT ||
            action == AppConstants.ACTION_WIDGET_PREVIOUS

        runCatching {
            if (needsForeground) {
                ContextCompat.startForegroundService(context, serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }.onFailure {
            // Safe fallback if OEM battery manager blocks background startService
            runCatching { ContextCompat.startForegroundService(context, serviceIntent) }
        }
    }
}
