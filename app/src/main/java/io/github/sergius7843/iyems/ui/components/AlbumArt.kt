package io.github.sergius7843.iyems.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.data.local.mediastore.SongArtwork

@Composable
fun AlbumArt(
    songUri: Uri,
    albumId: Long,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = 22.dp,
    showBorder: Boolean = true
) {
    val colors = IYemsTheme.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)

    val imageRequest = remember(songUri, albumId) {
        ImageRequest.Builder(context)
            .data(SongArtwork(songUri = songUri, albumId = albumId))
            .crossfade(true)
            .build()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceHighlight)
            .then(
                if (showBorder) {
                    Modifier.border(width = 1.dp, color = colors.hairlineBorder, shape = shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = imageRequest,
            contentDescription = stringResource(R.string.player_album_art_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = {
                AlbumArtPlaceholder(iconSize = placeholderIconSize)
            },
            error = {
                AlbumArtPlaceholder(iconSize = placeholderIconSize)
            }
        )
    }
}

@Composable
private fun AlbumArtPlaceholder(iconSize: Dp) {
    val colors = IYemsTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surfaceHighlight),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(iconSize)
        )
    }
}
