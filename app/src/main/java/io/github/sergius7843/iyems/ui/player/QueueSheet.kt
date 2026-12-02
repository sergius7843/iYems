package io.github.sergius7843.iyems.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.sergius7843.iyems.R
import io.github.sergius7843.iyems.core.theme.IYemsTextStyles
import io.github.sergius7843.iyems.core.theme.IYemsTheme
import io.github.sergius7843.iyems.domain.model.Song
import io.github.sergius7843.iyems.ui.components.AlbumArt
import io.github.sergius7843.iyems.ui.components.PlayingBarsIndicator
import io.github.sergius7843.iyems.ui.components.SheetDragHandle
import kotlinx.coroutines.launch

@Immutable
private data class QueueEntry(
    val instanceKey: String,
    val song: Song
)

/**
 * Editable Obsidian Queue BottomSheet with haptic Drag & Drop reordering and item removal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveItem: (Int) -> Unit
) {
    val colors = IYemsTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()

    val localEntries = remember { mutableStateListOf<QueueEntry>() }
    var isDragging by remember { mutableStateOf(false) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var localActiveIndex by remember { mutableIntStateOf(currentIndex) }

    LaunchedEffect(queue, currentIndex, isDragging) {
        if (!isDragging) {
            val counts = HashMap<Long, Int>()
            val mapped = queue.map { song ->
                val occurrence = counts[song.id] ?: 0
                counts[song.id] = occurrence + 1
                QueueEntry(instanceKey = "${song.id}#$occurrence", song = song)
            }
            localEntries.clear()
            localEntries.addAll(mapped)
            localActiveIndex = currentIndex
        }
    }

    LaunchedEffect(Unit) {
        if (currentIndex in queue.indices) {
            listState.scrollToItem((currentIndex - 1).coerceAtLeast(0))
        }
    }

    val fallbackItemHeightPx = with(density) { 64.dp.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.queue_sheet_title),
                        style = IYemsTextStyles.PlayerTitle,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = pluralStringResource(
                            R.plurals.songs_count,
                            localEntries.size,
                            localEntries.size
                        ),
                        style = IYemsTextStyles.TabularCounter,
                        color = colors.textMuted
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close_cd),
                        tint = colors.textSecondary
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.hairlineBorder)

            if (localEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.queue_empty),
                        style = IYemsTextStyles.SongRowSubtitle,
                        color = colors.textMuted
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 10.dp,
                        end = 10.dp,
                        top = 8.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = localEntries,
                        key = { _, entry -> entry.instanceKey }
                    ) { index, entry ->
                        val isRowDragged = draggedKey == entry.instanceKey
                        val isActiveRow = index == localActiveIndex
                        val shape = RoundedCornerShape(12.dp)

                        val rowBg = when {
                            isRowDragged -> colors.surfaceHighlight
                            isActiveRow -> colors.surfaceHighlight.copy(alpha = 0.55f)
                            else -> Color.Transparent
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isRowDragged) 2f else 0f)
                                .graphicsLayer {
                                    if (isRowDragged) {
                                        translationY = dragOffsetY
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                    }
                                }
                                .clip(shape)
                                .background(rowBg)
                                .then(
                                    if (isRowDragged) {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = colors.accent.copy(alpha = 0.55f),
                                            shape = shape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    if (!isDragging) {
                                        onPlayIndex(index)
                                    }
                                }
                                .padding(start = 4.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Drag handle with immediate vertical drag + haptic feedback
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .pointerInput(entry.instanceKey) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                val startIdx = localEntries.indexOfFirst {
                                                    it.instanceKey == entry.instanceKey
                                                }
                                                if (startIdx >= 0) {
                                                    isDragging = true
                                                    draggedKey = entry.instanceKey
                                                    dragStartIndex = startIdx
                                                    dragCurrentIndex = startIdx
                                                    dragOffsetY = 0f
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                if (!isDragging || draggedKey != entry.instanceKey) return@detectVerticalDragGestures

                                                dragOffsetY += dragAmount
                                                val itemHeight = listState.layoutInfo.visibleItemsInfo
                                                    .firstOrNull { it.key == entry.instanceKey }
                                                    ?.size?.toFloat()
                                                    ?: fallbackItemHeightPx
                                                val swapThreshold = itemHeight * 0.65f

                                                if (dragOffsetY > swapThreshold && dragCurrentIndex < localEntries.lastIndex) {
                                                    val nextIndex = dragCurrentIndex + 1
                                                    val moved = localEntries.removeAt(dragCurrentIndex)
                                                    localEntries.add(nextIndex, moved)
                                                    localActiveIndex = adjustActiveIndexAfterSwap(
                                                        activeIndex = localActiveIndex,
                                                        from = dragCurrentIndex,
                                                        to = nextIndex
                                                    )
                                                    dragCurrentIndex = nextIndex
                                                    dragOffsetY -= itemHeight
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    scope.launch {
                                                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                                        if (nextIndex >= lastVisible - 1) {
                                                            listState.animateScrollToItem((listState.firstVisibleItemIndex + 1).coerceAtMost(localEntries.lastIndex))
                                                        }
                                                    }
                                                } else if (dragOffsetY < -swapThreshold && dragCurrentIndex > 0) {
                                                    val prevIndex = dragCurrentIndex - 1
                                                    val moved = localEntries.removeAt(dragCurrentIndex)
                                                    localEntries.add(prevIndex, moved)
                                                    localActiveIndex = adjustActiveIndexAfterSwap(
                                                        activeIndex = localActiveIndex,
                                                        from = dragCurrentIndex,
                                                        to = prevIndex
                                                    )
                                                    dragCurrentIndex = prevIndex
                                                    dragOffsetY += itemHeight
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    scope.launch {
                                                        if (prevIndex <= listState.firstVisibleItemIndex + 1 && listState.firstVisibleItemIndex > 0) {
                                                            listState.animateScrollToItem((listState.firstVisibleItemIndex - 1).coerceAtLeast(0))
                                                        }
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val from = dragStartIndex
                                                val to = dragCurrentIndex
                                                isDragging = false
                                                draggedKey = null
                                                dragOffsetY = 0f
                                                dragStartIndex = -1
                                                dragCurrentIndex = -1
                                                if (from >= 0 && to >= 0 && from != to) {
                                                    onMoveItem(from, to)
                                                }
                                            },
                                            onDragCancel = {
                                                isDragging = false
                                                draggedKey = null
                                                dragOffsetY = 0f
                                                dragStartIndex = -1
                                                dragCurrentIndex = -1
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = stringResource(R.string.queue_drag_handle_cd),
                                    tint = if (isRowDragged) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            AlbumArt(
                                songUri = entry.song.contentUri,
                                albumId = entry.song.albumId,
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(44.dp),
                                placeholderIconSize = 18.dp
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isActiveRow) {
                                        PlayingBarsIndicator(
                                            isPlaying = isPlaying,
                                            color = colors.accent,
                                            modifier = Modifier.padding(end = 7.dp)
                                        )
                                    }
                                    Text(
                                        text = entry.song.title,
                                        style = IYemsTextStyles.SongRowTitle,
                                        color = if (isActiveRow) colors.accent else colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.song.artist,
                                    style = IYemsTextStyles.SongRowSubtitle,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRemoveItem(index)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.queue_remove_item_cd),
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun adjustActiveIndexAfterSwap(activeIndex: Int, from: Int, to: Int): Int {
    return when (activeIndex) {
        from -> to
        to -> from
        else -> activeIndex
    }
}
