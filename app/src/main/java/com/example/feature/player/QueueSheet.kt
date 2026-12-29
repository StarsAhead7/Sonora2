package com.example.feature.player

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.audio.playback.QueueItem
import com.example.core.designsystem.SonoraListTopShadow
import com.example.core.designsystem.SonoraTheme
import com.example.core.designsystem.listArtShape
import com.example.core.designsystem.segmentedCardShape
import com.example.core.designsystem.sonoraHeavyWeight
import com.example.core.designsystem.topShadowProgressProvider
import com.example.core.library.sorting.ListSortOption
import com.example.core.library.sorting.LocalPersonalStatesByFp
import com.example.core.library.sorting.LocalSongMetadataDisplayConfig
import com.example.core.library.sorting.SortField
import com.example.core.library.sorting.SortListKeys
import com.example.core.ui.ConfirmRemoveSongsDialog
import com.example.core.ui.SonoraArtwork
import com.example.core.ui.SonoraSelectionActionBar
import com.example.core.ui.SonoraSortPill
import com.example.core.ui.formatDuration
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Bold Play Queue sheet with generous 58dp artwork, 17sp titles, standout Now Playing card,
 * themed top scroll shadow, configurable metadata tags, handle-only drag reordering,
 * and full multi-select actions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun QueueSheet(
    queue: List<QueueItem>,
    currentIndex: Int,
    canUndo: Boolean,
    sortOption: ListSortOption,
    onSortChange: (ListSortOption) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onUndo: () -> Unit,
    onPlayNextItems: (List<QueueItem>) -> Unit = {},
    onAddToPlaylistItems: (List<QueueItem>) -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val tokens = SonoraTheme.tokens
    val elementShapes = tokens.themeConfig.shapes
    val heavyWeight = sonoraHeavyWeight(tokens.themeConfig.fontPreset)
    val reduceMotion = tokens.motion.reduceMotion
    val artShape = remember(elementShapes) {
        elementShapes.listArtShape()
    }
    val cs = MaterialTheme.colorScheme
    val metadataConfig = LocalSongMetadataDisplayConfig.current
    val personalStates = LocalPersonalStatesByFp.current

    var localQueue by remember { mutableStateOf(queue) }
    var isDraggingAny by remember { mutableStateOf(false) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragCurrentIndex by remember { mutableIntStateOf(-1) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showConfirmRemove by remember { mutableStateOf(false) }
    val activeInstanceId = queue.getOrNull(currentIndex)?.instanceId
    val isSelectionMode = selectedIds.isNotEmpty()
    val totalRemainingMs = remember(localQueue, currentIndex) {
        val start = currentIndex.coerceIn(0, localQueue.size)
        localQueue.drop(start).sumOf { it.durationMs.coerceAtLeast(0L) }
    }

    // Freeze external queue updates while the user is actively dragging a card.
    LaunchedEffect(queue, isDraggingAny) {
        if (!isDraggingAny) {
            localQueue = queue
            val validIds = queue.mapTo(HashSet()) { it.instanceId }
            selectedIds = selectedIds.intersect(validIds)
        }
    }

    // Auto-scroll to current song once on open (never during drag).
    LaunchedEffect(Unit) {
        if (currentIndex > 2 && currentIndex < queue.size) {
            listState.scrollToItem((currentIndex - 1).coerceAtLeast(0))
        }
    }

    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        if (dragStartIndex == -1) dragStartIndex = from.index
        dragCurrentIndex = to.index
        localQueue = localQueue.toMutableList().apply {
            add(to.index, removeAt(from.index))
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Queue",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            fontWeight = heavyWeight,
                            letterSpacing = (-0.8).sp
                        ),
                        color = cs.onSurface
                    )
                    Text(
                        text = "${localQueue.size} tracks · ${formatDuration(totalRemainingMs)} left",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canUndo) {
                        TextButton(onClick = onUndo) {
                            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Undo", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    SonoraSortPill(
                        listKey = SortListKeys.QUEUE,
                        currentOption = sortOption,
                        onSelectOption = onSortChange
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 560.dp)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        items = localQueue,
                        key = { _, item -> item.instanceId }
                    ) { index, item ->
                        val isCurrent = item.instanceId == activeInstanceId
                        val isSelected = item.instanceId in selectedIds
                        val personalState = personalStates[item.fingerprint]
                        val nextBadges = remember(metadataConfig, item.instanceId, item.year, item.album, item.artist, item.durationMs, item.formatExtension, item.sampleRateHz, item.bitrateKbps, personalState) {
                            metadataConfig.formatQueueNextToTitleBadges(item, personalState)
                        }
                        val underLine = remember(metadataConfig, item.instanceId, item.year, item.album, item.artist, item.durationMs, item.formatExtension, item.sampleRateHz, item.bitrateKbps, personalState) {
                            metadataConfig.formatQueueUnderTitleLine(item, personalState)
                        }

                        ReorderableItem(
                            state = reorderState,
                            key = item.instanceId,
                            enabled = !isSelectionMode
                        ) { isDragging ->
                            val cardScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.035f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "queue_drag_scale"
                            )
                            val rowShape = if (isCurrent && !isSelected) {
                                RoundedCornerShape(28.dp)
                            } else {
                                segmentedCardShape(index, localQueue.size, outerCorner = 24.dp, innerCorner = 8.dp)
                            }
                            val bgColor = when {
                                isDragging -> cs.secondaryContainer
                                isSelected -> cs.secondaryContainer
                                isCurrent -> cs.primaryContainer
                                else -> cs.surfaceContainer
                            }
                            val titleColor = when {
                                isSelected -> cs.onSecondaryContainer
                                isCurrent -> cs.onPrimaryContainer
                                else -> cs.onSurface
                            }
                            val subtitleColor = when {
                                isSelected -> cs.onSecondaryContainer.copy(alpha = 0.82f)
                                isCurrent -> cs.onPrimaryContainer.copy(alpha = 0.84f)
                                else -> cs.onSurfaceVariant
                            }
                            val badgeBg = when {
                                isSelected -> cs.primary.copy(alpha = 0.16f)
                                isCurrent -> cs.primary.copy(alpha = 0.22f)
                                else -> cs.surfaceContainerHighest
                            }

                            Surface(
                                shape = rowShape,
                                color = bgColor,
                                border = when {
                                    isSelected -> BorderStroke(1.5.dp, cs.primary)
                                    isCurrent -> BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f))
                                    else -> null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 76.dp)
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        scaleX = cardScale
                                        scaleY = cardScale
                                    }
                                    .then(
                                        if (!isDraggingAny && !isDragging) {
                                            Modifier.animateItem(
                                                placementSpec = spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        } else Modifier
                                    )
                                    .clip(rowShape)
                                    .combinedClickable(
                                        enabled = !isDraggingAny,
                                        onClick = {
                                            if (isSelectionMode) {
                                                selectedIds = if (isSelected) selectedIds - item.instanceId
                                                else selectedIds + item.instanceId
                                            } else {
                                                val realIdx = queue.indexOfFirst { it.instanceId == item.instanceId }
                                                if (realIdx >= 0) onSelectIndex(realIdx)
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectedIds = if (isSelected) selectedIds - item.instanceId
                                            else selectedIds + item.instanceId
                                        }
                                    )
                                    .testTag("queue_item_$index")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!isSelectionMode) {
                                        IconButton(
                                            onClick = {},
                                            modifier = Modifier.draggableHandle(
                                                onDragStarted = {
                                                    isDraggingAny = true
                                                    dragStartIndex = index
                                                    dragCurrentIndex = index
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDragStopped = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val from = dragStartIndex
                                                    val to = dragCurrentIndex
                                                    dragStartIndex = -1
                                                    dragCurrentIndex = -1
                                                    isDraggingAny = false
                                                    if (from in queue.indices && to in localQueue.indices && from != to) {
                                                        if (sortOption.field != SortField.CUSTOM) {
                                                            onSortChange(sortOption.copy(field = SortField.CUSTOM))
                                                        }
                                                        onMoveItem(from, to)
                                                    }
                                                }
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DragHandle,
                                                contentDescription = "Reorder ${item.title}",
                                                tint = if (isDragging) cs.onSecondaryContainer else cs.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) cs.primary else cs.surfaceContainerHighest),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Selected",
                                                        tint = cs.onPrimary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.size(58.dp)) {
                                        SonoraArtwork(
                                            contentUri = item.contentUri,
                                            filePath = item.filePath,
                                            albumId = item.albumId,
                                            contentDescription = item.title,
                                            shape = artShape,
                                            iconSize = 24.dp,
                                            maxDecodePx = 192,
                                            songId = item.trackId,
                                            lastModifiedMs = item.lastModifiedMs,
                                            sizeBytes = item.sizeBytes,
                                            modifier = Modifier.matchParentSize()
                                        )
                                        if (isCurrent && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                                    .clip(artShape)
                                                    .background(cs.primary.copy(alpha = 0.34f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.GraphicEq,
                                                    contentDescription = "Now playing",
                                                    tint = cs.onPrimary,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (isCurrent) {
                                            Text(
                                                text = "NOW PLAYING",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.8.sp,
                                                    fontSize = 10.sp
                                                ),
                                                color = cs.primary
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = if (isCurrent) 18.sp else 17.sp,
                                                    fontWeight = if (isCurrent) heavyWeight else FontWeight.Bold
                                                ),
                                                color = titleColor,
                                                maxLines = if (isCurrent && !reduceMotion) 1 else 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = nextBadges.isNotEmpty())
                                                    .then(
                                                        if (isCurrent && !reduceMotion) Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                                                        else Modifier
                                                    )
                                            )
                                            nextBadges.take(2).forEach { badge ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = badgeBg
                                                ) {
                                                    Text(
                                                        text = badge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = titleColor,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (nextBadges.size > 2) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                nextBadges.drop(2).forEach { badge ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = badgeBg
                                                    ) {
                                                        Text(
                                                            text = badge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = titleColor,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (underLine.isNotBlank()) {
                                            Text(
                                                text = underLine,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                                color = subtitleColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Column(
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (item.durationMs > 0L) {
                                            Text(
                                                text = formatDuration(item.durationMs),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = subtitleColor,
                                                modifier = Modifier.padding(end = if (isSelectionMode) 10.dp else 4.dp)
                                            )
                                        }
                                        if (!isSelectionMode) {
                                            IconButton(
                                                enabled = !isDraggingAny,
                                                onClick = {
                                                    val realIdx = queue.indexOfFirst { it.instanceId == item.instanceId }
                                                    if (realIdx >= 0) onRemoveItem(realIdx)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove from queue",
                                                    tint = cs.onSurfaceVariant,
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
                SonoraListTopShadow(
                    scrollProgressProvider = listState.topShadowProgressProvider(),
                    baseColor = cs.surfaceContainerLow,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            SonoraSelectionActionBar(
                selectedCount = selectedIds.size,
                totalCount = localQueue.size,
                onClear = { selectedIds = emptySet() },
                onSelectAll = { selectedIds = localQueue.mapTo(HashSet()) { it.instanceId } },
                onPlayNow = {
                    val firstId = selectedIds.firstOrNull()
                    val idx = queue.indexOfFirst { it.instanceId == firstId }
                    if (idx >= 0) onSelectIndex(idx)
                    selectedIds = emptySet()
                },
                onPlayNext = {
                    val items = queue.filter { it.instanceId in selectedIds }
                    if (items.isNotEmpty()) onPlayNextItems(items)
                    selectedIds = emptySet()
                },
                onAddToPlaylist = {
                    val items = queue.filter { it.instanceId in selectedIds }
                    if (items.isNotEmpty()) onAddToPlaylistItems(items)
                    selectedIds = emptySet()
                },
                onShare = {
                    val items = queue.filter { it.instanceId in selectedIds }
                    if (items.isNotEmpty()) {
                        val text = items.take(25).mapIndexed { i, q ->
                            "${i + 1}. ${q.title}" + if (q.artist.isNotBlank()) " — ${q.artist}" else ""
                        }.joinToString("\n")
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share queue songs")) }
                    }
                    selectedIds = emptySet()
                },
                onRemove = { showConfirmRemove = true },
                removeLabel = "Remove",
                useRootOverlay = false
            )
        }
    }

    if (showConfirmRemove && selectedIds.isNotEmpty()) {
        ConfirmRemoveSongsDialog(
            title = "Remove ${selectedIds.size} from queue?",
            message = "These songs will be removed from the current play queue. Your library files are unaffected.",
            confirmLabel = "Remove",
            onConfirm = {
                val indicesDesc = queue.indices.filter { queue[it].instanceId in selectedIds }.sortedDescending()
                indicesDesc.forEach { onRemoveItem(it) }
                selectedIds = emptySet()
            },
            onDismiss = { showConfirmRemove = false }
        )
    }
}
