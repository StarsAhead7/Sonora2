package com.example.feature.player

import kotlinx.coroutines.launch
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.referentialEqualityPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import com.example.core.audio.playback.PlaybackUiState
import com.example.core.audio.playback.QueueItem
import com.example.core.audio.playback.SonoraRepeatMode
import com.example.core.audio.playback.SonoraShuffleMode
import com.example.core.designsystem.GlassSurface
import com.example.core.designsystem.NowPlayingDesignId
import com.example.core.designsystem.ShapeChoice
import com.example.core.designsystem.ShapePresetId
import com.example.core.designsystem.SonoraExpressiveShapes
import com.example.core.designsystem.SonoraMonoFont
import com.example.core.designsystem.SonoraTheme
import com.example.core.designsystem.TrackTransitionId
import com.example.core.designsystem.nowPlayingArtShape
import com.example.core.designsystem.playButtonShape
import com.example.core.designsystem.skipButtonsShape
import com.example.core.library.data.db.MoodEntity
import com.example.core.library.data.db.NoteEntity
import com.example.core.library.data.db.TagEntity
import androidx.compose.ui.graphics.toArgb
import com.example.core.ui.SonoraArtwork
import com.example.core.ui.SonoraLayeredCover
import com.example.core.ui.formatDuration
import com.example.core.ui.squishyPress
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-delay juicy bouncy Material 3 Expressive press response used on every Now Playing button.
 */
@Composable
private fun Modifier.instantBouncyPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.80f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = if (pressed) 0.62f else 0.40f,
            stiffness = if (pressed) 1150f else 420f
        ),
        label = "instant_bounce_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

data class NowPlayingMetaPreview(
    val moods: List<MoodEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList()
) {
    val isEmpty: Boolean get() = moods.isEmpty() && tags.isEmpty() && notes.isEmpty()
}

data class NowPlayingCallbacks(
    val onCollapse: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    val onSeekTo: (Long) -> Unit,
    val onCycleShuffle: () -> Unit,
    val onCycleRepeat: () -> Unit,
    val onLongPressRepeat: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onOpenQueue: () -> Unit,
    val onOpenLyrics: () -> Unit,
    val onOpenStats: () -> Unit,
    val onOpenOrganize: () -> Unit,
    val onOpenSongInfo: () -> Unit,
    val onOpenDesignPicker: () -> Unit = {},
    val onOpenArtist: (String) -> Unit,
    val onOpenAlbum: (String) -> Unit,
    val onRestartTrack: () -> Unit = { onSeekTo(0L) },
    val onOpenGenre: (String) -> Unit = {},
    val onSetRatingHalfStars: ((Int) -> Unit)? = null
)

@Stable
class NowPlayingStageContext(
    controlsEnabled: Boolean = true,
    bookmarkFractions: List<Float> = emptyList(),
    flipMode: CoverFlipMode = CoverFlipMode.NONE,
    lyricSnippet: String? = null,
    genre: String = "",
    composer: String = "",
    albumArtist: String = "",
    trackNumber: Int? = null,
    discNumber: Int? = null,
    personalState: com.example.core.library.data.db.TrackPersonalStateEntity? = null,
    heartBurstCounter: Int = 0,
    rippleCounter: Int = 0,
    queue: List<QueueItem> = emptyList(),
    currentQueueIndex: Int = 0,
    displayAccentColor: Color? = null,
    val onSelectQueueIndex: (Int) -> Unit = {},
    val onDisplayedPageChanged: (Int) -> Unit = {},
    val onSettledPageChanged: (Int) -> Unit = {},
    val onScrollingChanged: (Boolean) -> Unit = {},
    val coverEntranceScaleProvider: () -> Float = { 1f },
    val controlsEntryProvider: () -> Float = { 1f },
    val positionMsProvider: (() -> Long)? = null,
    val durationMsProvider: (() -> Long)? = null,
    val onArtAction: (com.example.core.designsystem.AlbumArtGestureAction) -> Unit = {},
    val onSwipeNext: () -> Unit = {},
    val onSwipePrev: () -> Unit = {}
) {
    var controlsEnabled by mutableStateOf(controlsEnabled)
    var bookmarkFractions by mutableStateOf(bookmarkFractions)
    var flipMode by mutableStateOf(flipMode)
    var lyricSnippet by mutableStateOf(lyricSnippet)
    var genre by mutableStateOf(genre)
    var composer by mutableStateOf(composer)
    var albumArtist by mutableStateOf(albumArtist)
    var trackNumber by mutableStateOf(trackNumber)
    var discNumber by mutableStateOf(discNumber)
    var personalState by mutableStateOf(personalState)
    var heartBurstCounter by mutableIntStateOf(heartBurstCounter)
    var rippleCounter by mutableIntStateOf(rippleCounter)
    var queue by mutableStateOf(queue, referentialEqualityPolicy())
    var currentQueueIndex by mutableIntStateOf(currentQueueIndex)
    var displayAccentColor by mutableStateOf(displayAccentColor)
}

/**
 * Computes a fast identity token across all queue instance IDs so reorders,
 * replacements, or prepends are detected reliably without only checking index 0.
 */
internal fun computeQueueIdentity(queue: List<QueueItem>): Long {
    var hash = queue.size.toLong()
    for (i in queue.indices) {
        hash = hash * 31L + queue[i].instanceId
    }
    return hash
}

private fun Modifier.nowPlayingContentEntry(progressProvider: () -> Float): Modifier =
    this.graphicsLayer {
        val e = progressProvider().coerceIn(0f, 1f)
        translationY = (1f - e) * 24.dp.toPx()
        alpha = e
    }

val LocalNowPlayingStageContext = androidx.compose.runtime.staticCompositionLocalOf { NowPlayingStageContext() }

/**
 * Renders one of the 10 genuinely distinct Now Playing layouts while keeping EVERY
 * playback, design-picker, mood/tag/note, progress bar, gesture, and library feature reachable on all 10 designs.
 */
@Composable
fun NowPlayingDesignStage(
    design: NowPlayingDesignId,
    playback: PlaybackUiState,
    currentItem: QueueItem,
    forwardDirection: Boolean,
    lyricSnippet: String?,
    cb: NowPlayingCallbacks,
    modifier: Modifier = Modifier,
    metaPreview: NowPlayingMetaPreview = NowPlayingMetaPreview(),
    hasLyrics: Boolean = false
) {
    androidx.compose.runtime.SideEffect {
        com.example.core.debug.SonoraTransitionProbe.recordRecomposition("NowPlayingDesignStage")
    }
    val tokens = SonoraTheme.tokens
    val isDark = tokens.isDark
    val stageTint = remember(tokens.accentSeedColor, isDark, design) {
        if (design == NowPlayingDesignId.EXPRESSIVE || design == NowPlayingDesignId.FULL_COVER) {
            Color.Transparent
        } else if (isDark) {
            com.example.core.designsystem.SonoraColorEngine.toneColor(tokens.accentSeedColor, tone = 8f, chromaScale = 0.36f).copy(alpha = 0.36f)
        } else {
            com.example.core.designsystem.SonoraColorEngine.toneColor(tokens.accentSeedColor, tone = 95f, chromaScale = 0.28f).copy(alpha = 0.34f)
        }
    }
    Box(modifier = modifier.fillMaxSize().background(stageTint)) {
        when (design) {
            NowPlayingDesignId.EXPRESSIVE -> ExpressiveDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.MINIMAL -> MinimalDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.FULL_COVER -> FullCoverDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.VINYL_TURNTABLE -> VinylDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.CASSETTE -> CassetteDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.CARD_STACK -> CardStackDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.BIG_TYPOGRAPHY -> BigTypographyDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.LYRICS_FIRST -> LyricsFirstDesign(playback, currentItem, lyricSnippet, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.GESTURE_ONLY -> GestureOnlyDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
            NowPlayingDesignId.SPLIT_CONTROLS -> SplitControlsDesign(playback, currentItem, forwardDirection, metaPreview, hasLyrics, cb, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TopHeader(
    label: String,
    currentItem: QueueItem,
    cb: NowPlayingCallbacks,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = cb.onCollapse, modifier = Modifier.testTag("np_collapse_button")) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = tint, modifier = Modifier.size(30.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = tint.copy(alpha = 0.78f))
            if (currentItem.album.isNotBlank()) {
                Text(
                    text = currentItem.album,
                    style = MaterialTheme.typography.bodySmall,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { cb.onOpenAlbum(currentItem.album) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = cb.onOpenDesignPicker, modifier = Modifier.testTag("np_design_brush_button")) {
                Icon(Icons.Rounded.Brush, contentDescription = "Choose Now Playing design", tint = tint)
            }
            IconButton(onClick = cb.onOpenSongInfo, modifier = Modifier.testTag("np_info_button")) {
                Icon(Icons.Rounded.Info, contentDescription = "Song info", tint = tint)
            }
        }
    }
}

/**
 * Compact mood chips, tag chips, and note preview rendered ONLY when the song has at least one.
 * Tapping anywhere opens the Organize sheet to edit.
 */
@Composable
private fun SongMetaPreviewStrip(
    meta: NowPlayingMetaPreview,
    onEdit: () -> Unit,
    onColor: Color = com.example.core.designsystem.SonoraColorEngine.nowPlayingTextColor(
        SonoraTheme.tokens.accentSeedColor,
        MaterialTheme.colorScheme.background,
        SonoraTheme.tokens.isDark
    ),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
    modifier: Modifier = Modifier
) {
    if (meta.isEmpty) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("np_meta_preview_strip"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (meta.moods.isNotEmpty() || meta.tags.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                meta.moods.forEach { mood ->
                    Surface(
                        shape = CircleShape,
                        color = Color(mood.colorArgb).copy(alpha = 0.28f),
                        onClick = onEdit
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Mood, contentDescription = null, tint = onColor, modifier = Modifier.size(13.dp))
                            Text(mood.name, style = MaterialTheme.typography.labelSmall, color = onColor, maxLines = 1)
                        }
                    }
                }
                meta.tags.forEach { tag ->
                    Surface(
                        shape = CircleShape,
                        color = containerColor,
                        onClick = onEdit
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = onColor.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                            Text(tag.name, style = MaterialTheme.typography.labelSmall, color = onColor, maxLines = 1)
                        }
                    }
                }
            }
        }
        meta.notes.firstOrNull()?.let { note ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.StickyNote2, contentDescription = null, tint = onColor.copy(alpha = 0.82f), modifier = Modifier.size(16.dp))
                    Text(
                        text = note.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = onColor.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (meta.notes.size > 1) {
                        Text(
                            text = "+${meta.notes.size - 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = onColor.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TappableTitleArtist(
    item: QueueItem,
    cb: NowPlayingCallbacks,
    textAlign: TextAlign = TextAlign.Center,
    color: Color = com.example.core.designsystem.SonoraColorEngine.nowPlayingTextColor(
        SonoraTheme.tokens.accentSeedColor,
        MaterialTheme.colorScheme.background,
        SonoraTheme.tokens.isDark
    ),
    artistColor: Color = com.example.core.designsystem.SonoraColorEngine.nowPlayingMutedTextColor(
        SonoraTheme.tokens.accentSeedColor,
        MaterialTheme.colorScheme.background,
        SonoraTheme.tokens.isDark
    )
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (textAlign == TextAlign.Start) Alignment.Start else Alignment.CenterHorizontally
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(4.dp))
        val reduceMotion = SonoraTheme.tokens.motion.reduceMotion
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = if (!reduceMotion) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier
        ) {
            Text(
                text = item.artist.ifBlank { "Unknown artist" },
                style = MaterialTheme.typography.titleMedium,
                color = artistColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = item.artist.isNotBlank()) { cb.onOpenArtist(item.artist) }
            )
            if (item.album.isNotBlank()) {
                Text("•", color = color.copy(alpha = 0.5f))
                Text(
                    text = item.album,
                    style = MaterialTheme.typography.bodyMedium,
                    color = color.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { cb.onOpenAlbum(item.album) }
                )
            }
        }
    }
}

@Composable
private fun SeekBarBlock(
    playback: PlaybackUiState,
    onSeekTo: (Long) -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
    modifier: Modifier = Modifier,
    displayedItem: QueueItem? = null
) {
    val stageCtx = LocalNowPlayingStageContext.current
    var seeking by remember { mutableStateOf(false) }
    var frac by remember { mutableFloatStateOf(0f) }
    val activeItem = playback.currentItem
    val activeInstanceId = activeItem?.instanceId ?: 0L
    val isShowingActiveTrack = displayedItem == null ||
        activeItem == null ||
        displayedItem.instanceId == activeItem.instanceId
    val dur = (if (isShowingActiveTrack) {
        stageCtx.durationMsProvider?.invoke()?.takeIf { it > 0L } ?: playback.durationMs
    } else {
        displayedItem.durationMs
    }).coerceAtLeast(1L)
    val livePosMs = if (isShowingActiveTrack) {
        stageCtx.positionMsProvider?.invoke() ?: playback.positionMs
    } else {
        0L
    }

    LaunchedEffect(activeInstanceId) {
        seeking = false
    }

    val effectivePosMs = if (isShowingActiveTrack) livePosMs else 0L
    val value = if (seeking) frac else (effectivePosMs.toFloat() / dur).coerceIn(0f, 1f)
    val loopStart = if (isShowingActiveTrack) playback.loopStartMs?.let { (it.toFloat() / dur).coerceIn(0f, 1f) } else null
    val loopEnd = if (isShowingActiveTrack) playback.loopEndMs?.let { (it.toFloat() / dur).coerceIn(0f, 1f) } else null
    Column(modifier = modifier.fillMaxWidth()) {
        SonoraProgressBar(
            value = value,
            onValueChange = { seeking = true; frac = it },
            onValueChangeFinished = {
                val targetMs = (frac * dur).toLong().coerceIn(0L, dur)
                seeking = false
                onSeekTo(targetMs)
            },
            activeColor = activeColor,
            inactiveColor = inactiveColor,
            thumbColor = activeColor,
            isPlaying = playback.playWhenReady && isShowingActiveTrack,
            enabled = true,
            bookmarkFractions = if (isShowingActiveTrack) stageCtx.bookmarkFractions else emptyList(),
            loopStartFraction = loopStart,
            loopEndFraction = loopEnd,
            trackKey = activeInstanceId
        )
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(if (seeking) (frac * dur).toLong() else effectivePosMs), style = MaterialTheme.typography.bodySmall.copy(fontFamily = SonoraMonoFont), color = tint)
            if (isShowingActiveTrack && playback.isAbLoopActive) {
                Text("A-B LOOP", style = MaterialTheme.typography.labelSmall, color = activeColor)
            }
            Text(formatDuration(dur), style = MaterialTheme.typography.bodySmall.copy(fontFamily = SonoraMonoFont), color = tint)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TransportControls(
    playback: PlaybackUiState,
    cb: NowPlayingCallbacks,
    widePlayPill: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    val shapes = SonoraTheme.tokens.themeConfig.shapes
    val playShape = remember(shapes) { shapes.playButtonShape() }
    val skipShape = remember(shapes) { shapes.skipButtonsShape() }
    val motion = SonoraTheme.tokens.motion

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        val shuffleOn = playback.shuffleMode != SonoraShuffleMode.OFF
        val shuffleInter = remember { MutableInteractionSource() }
        IconButton(
            interactionSource = shuffleInter,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                cb.onCycleShuffle()
            },
            modifier = Modifier.instantBouncyPress(shuffleInter, 0.78f)
        ) {
            Icon(
                Icons.Rounded.Shuffle,
                contentDescription = "Shuffle: ${playback.shuffleMode.label}",
                tint = if (shuffleOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val prevInter = remember { MutableInteractionSource() }
        Surface(
            shape = skipShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb.onPrevious() },
            interactionSource = prevInter,
            modifier = Modifier.size(58.dp).instantBouncyPress(prevInter, 0.86f).testTag("np_prev_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(28.dp))
            }
        }

        val playInter = remember { MutableInteractionSource() }
        val pressed by playInter.collectIsPressedAsState()
        val showPause = playback.playWhenReady
        val playCorner by animateDpAsState(if (pressed) 18.dp else if (showPause) 24.dp else 36.dp, motion.expressiveSpring(), label = "play_corner")
        val resolvedPlayShape = if (widePlayPill) RoundedCornerShape(playCorner) else playShape
        val playEnabled = LocalNowPlayingStageContext.current.controlsEnabled
        Box(
            modifier = (if (widePlayPill) Modifier.height(68.dp).weight(1f) else Modifier.size(76.dp))
                .instantBouncyPress(playInter, 0.88f)
                .clip(resolvedPlayShape)
                .background(MaterialTheme.colorScheme.primary)
                .combinedClickable(
                    enabled = playEnabled,
                    interactionSource = playInter,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb.onTogglePlayPause() },
                    onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); cb.onRestartTrack() }
                )
                .testTag("np_play_pause_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                Icon(
                    if (showPause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (showPause) "Pause (hold to restart)" else "Play (hold to restart)",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
                if (widePlayPill) {
                    Text(if (showPause) "Pause" else "Play", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        val nextInter = remember { MutableInteractionSource() }
        Surface(
            shape = skipShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb.onNext() },
            interactionSource = nextInter,
            modifier = Modifier.size(58.dp).instantBouncyPress(nextInter, 0.86f).testTag("np_next_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(28.dp))
            }
        }

        val repeatOn = playback.repeatMode != SonoraRepeatMode.OFF
        val repeatInter = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .instantBouncyPress(repeatInter, 0.78f)
                .clip(CircleShape)
                .background(if (repeatOn) MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent)
                .combinedClickable(
                    interactionSource = repeatInter,
                    indication = androidx.compose.material3.ripple(),
                    onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); cb.onCycleRepeat() },
                    onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); cb.onLongPressRepeat() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = playback.repeatMode.icon(),
                contentDescription = "Repeat: ${playback.repeatMode.label}",
                tint = if (repeatOn) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (playback.repeatMode == SonoraRepeatMode.REPEAT_N) {
                Text(
                    text = playback.repeatRemaining.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp)
                )
            }
        }
    }
}

@Composable
private fun UtilityActionStrip(playback: PlaybackUiState, cb: NowPlayingCallbacks, hasLyrics: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val items = listOf(
            Triple(Icons.Rounded.BarChart, "Stats", cb.onOpenStats),
            Triple(if (playback.isCurrentFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder, "Like", cb.onToggleFavorite),
            Triple(Icons.Rounded.BookmarkBorder, "Organize", cb.onOpenOrganize),
            Triple(Icons.Rounded.Lyrics, "Lyrics", cb.onOpenLyrics),
            Triple(Icons.Rounded.QueueMusic, "Queue", cb.onOpenQueue)
        )
        items.forEachIndexed { idx, (icon, label, action) ->
            val liked = idx == 1 && playback.isCurrentFavorite
            val lyricsGlow = idx == 3 && hasLyrics
            val inter = remember { MutableInteractionSource() }
            val shape = RoundedCornerShape(
                topStart = if (idx == 0) 24.dp else 8.dp,
                bottomStart = if (idx == 0) 24.dp else 8.dp,
                topEnd = if (idx == items.lastIndex) 24.dp else 8.dp,
                bottomEnd = if (idx == items.lastIndex) 24.dp else 8.dp
            )
            Surface(
                shape = shape,
                color = when {
                    liked -> MaterialTheme.colorScheme.errorContainer
                    lyricsGlow -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
                },
                onClick = action,
                interactionSource = inter,
                modifier = Modifier.weight(1f).height(54.dp).instantBouncyPress(inter, 0.88f).testTag("np_action_$label")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = when {
                            liked -> MaterialTheme.colorScheme.onErrorContainer
                            lyricsGlow -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Resolves the active transition style for a cover transition, picking a deterministic
 * concrete transition per track index when [TrackTransitionId.RANDOM] is selected.
 */
internal fun resolveTrackTransition(
    selected: TrackTransitionId,
    trackIndex: Int
): TrackTransitionId {
    if (selected != TrackTransitionId.RANDOM) return selected
    val concrete = TrackTransitionId.concrete
    val idx = ((trackIndex * 7 + 3) % concrete.size + concrete.size) % concrete.size
    return concrete[idx]
}

/**
 * Single full-width HorizontalPager over the queue driving all cover transitions and artwork gestures:
 * - Honors all 9 [TrackTransitionId] styles with GPU-only graphicsLayer transforms (zero per-frame recomposition).
 * - Wraps covers in [GestureAwareArtworkBox] with horizontal swipe disabled so the pager owns swiping cleanly.
 * - Reports both `currentPage` (for synchronized title/duration) and `settledPage` (for smooth background updates).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueueCoverPager(
    fallbackItem: QueueItem,
    sizeDp: Int?,
    shape: Shape,
    modifier: Modifier = Modifier
) {
    androidx.compose.runtime.SideEffect {
        com.example.core.debug.SonoraTransitionProbe.recordRecomposition("QueueCoverPager")
    }
    val stageCtx = LocalNowPlayingStageContext.current
    val queue = stageCtx.queue
    val targetIndex = stageCtx.currentQueueIndex
    val configuredTransition = SonoraTheme.tokens.themeConfig.trackTransition
    val motionTokens = SonoraTheme.tokens.motion
    val reduceMotion = motionTokens.reduceMotion

    if (queue.isEmpty()) {
        val coverMod = if (sizeDp != null) Modifier.size(sizeDp.dp) else Modifier.fillMaxSize()
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            GestureAwareArtworkBox(
                item = fallbackItem,
                shape = shape,
                flipMode = stageCtx.flipMode,
                lyricSnippet = stageCtx.lyricSnippet,
                genre = stageCtx.genre,
                controlsEnabled = stageCtx.controlsEnabled,
                onAction = stageCtx.onArtAction,
                heartBurstCounter = stageCtx.heartBurstCounter,
                rippleCounter = stageCtx.rippleCounter,
                enableHorizontalSwipe = false,
                modifier = coverMod.graphicsLayer {
                    val s = stageCtx.coverEntranceScaleProvider()
                    scaleX = s
                    scaleY = s
                    alpha = 1f
                }
            ) {
                SonoraLayeredCover(
                    contentUri = fallbackItem.contentUri,
                    filePath = fallbackItem.filePath,
                    albumId = fallbackItem.albumId,
                    contentDescription = fallbackItem.title,
                    songId = fallbackItem.trackId,
                    lastModifiedMs = fallbackItem.lastModifiedMs,
                    sizeBytes = fallbackItem.sizeBytes,
                    shape = shape,
                    iconSize = if (sizeDp != null) 72.dp else 84.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    val safeTarget = targetIndex.coerceIn(0, queue.size - 1)
    val targetItem = queue[safeTarget]
    var current by remember { mutableStateOf(targetItem) }
    var other by remember { mutableStateOf<QueueItem?>(null) }
    var direction by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    var stageWidth by remember { mutableStateOf(1f) }
    val progress = remember { androidx.compose.animation.core.Animatable(1f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var lastRandomTransition by remember { mutableStateOf<TrackTransitionId?>(null) }
    var activeTransition by remember(configuredTransition) {
        mutableStateOf(
            if (configuredTransition == TrackTransitionId.RANDOM) {
                pickNextRandomTransition(lastRandomTransition).also { lastRandomTransition = it }
            } else {
                configuredTransition
            }
        )
    }
    fun pickTransitionForChange() {
        val next = resolveTrackTransitionStyle(configuredTransition, lastRandomTransition)
        if (configuredTransition == TrackTransitionId.RANDOM) {
            lastRandomTransition = next
        }
        activeTransition = next
    }
    val latestQueue by rememberUpdatedState(queue)
    val latestOnSelect by rememberUpdatedState(stageCtx.onSelectQueueIndex)
    val latestOnSettled by rememberUpdatedState(stageCtx.onSettledPageChanged)
    val latestOnScrolling by rememberUpdatedState(stageCtx.onScrollingChanged)

    suspend fun runTransition(from: Float, waitForLayout: Boolean) {
        latestOnScrolling(true)
        try {
            progress.snapTo(from)
            // Let the incoming cover compose and draw before the clock starts.
            if (waitForLayout) repeat(2) { androidx.compose.runtime.withFrameNanos { } }
            progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            other = null
            latestOnSettled(latestQueue.indexOfFirst { it.instanceId == current.instanceId }.coerceAtLeast(0))
        } finally {
            latestOnScrolling(false)
        }
    }

    LaunchedEffect(targetItem.instanceId) {
        if (current.instanceId == targetItem.instanceId) return@LaunchedEffect
        val old = queue.indexOfFirst { it.instanceId == current.instanceId }
        val last = queue.size - 1
        direction = when {
            old < 0 -> 1f
            old == last && safeTarget == 0 -> 1f
            old == 0 && safeTarget == last && last > 1 -> -1f
            safeTarget > old -> 1f
            else -> -1f
        }
        pickTransitionForChange()
        dragging = false
        other = current
        current = targetItem
        if (reduceMotion) {
            progress.snapTo(1f)
            other = null
            latestOnSettled(safeTarget)
        } else {
            runTransition(0f, waitForLayout = true)
        }
    }

    val swipe = Modifier.pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = {
                dragFraction = 0f
                dragging = true
                other = null
                pickTransitionForChange()
            },
            onDragCancel = { dragging = false; dragFraction = 0f; other = null },
            onDragEnd = {
                val neighbor = other
                if (neighbor != null && abs(dragFraction) > 0.22f) {
                    val from = abs(dragFraction)
                    direction = if (dragFraction > 0f) 1f else -1f
                    other = current
                    current = neighbor
                    dragging = false
                    val index = latestQueue.indexOfFirst { it.instanceId == neighbor.instanceId }
                    if (index >= 0) latestOnSelect(index)
                    scope.launch { runTransition(from, waitForLayout = false) }
                } else {
                    scope.launch {
                        androidx.compose.animation.core.animate(dragFraction, 0f) { v, _ -> dragFraction = v }
                        dragging = false
                        other = null
                    }
                }
            },
            onHorizontalDrag = { change, amount ->
                change.consume()
                var next = (dragFraction - amount / stageWidth).coerceIn(-1f, 1f)
                val index = latestQueue.indexOfFirst { it.instanceId == current.instanceId }
                val neighbor = latestQueue.getOrNull(index + if (next > 0f) 1 else -1)
                if (neighbor == null) next = 0f
                other = neighbor
                dragFraction = next
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { stageWidth = it.width.toFloat().coerceAtLeast(1f) }
            .then(if (queue.size > 1) swipe else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val shownCurrent = if (current.instanceId == targetItem.instanceId) targetItem else current
        for (artItem in listOfNotNull(other, shownCurrent)) {
            androidx.compose.runtime.key(artItem.instanceId) {
                val isCurrent = artItem.instanceId == current.instanceId
                val isIncoming = if (dragging) !isCurrent else isCurrent
                val layerZ = if (activeTransition == TrackTransitionId.CARD_TOSS) {
                    if (isIncoming) 0f else 1f
                } else {
                    if (isIncoming) 1f else 0f
                }
                val coverMod = (if (sizeDp != null) Modifier.size(sizeDp.dp) else Modifier.fillMaxSize())
                    .then(Modifier.graphicsLayer {
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        // 0 = centered, +1 = fully out to the left, -1 = fully out to the right.
                        val pageOffset = when {
                            dragging -> if (isCurrent) dragFraction else dragFraction - (if (dragFraction > 0f) 1f else -1f)
                            isCurrent -> direction * (progress.value - 1f)
                            else -> direction * progress.value
                        }.coerceIn(-1f, 1f)
                        val entranceScale = stageCtx.coverEntranceScaleProvider()
                        if (reduceMotion) {
                            translationX = 0f
                            translationY = 0f
                            rotationX = 0f
                            rotationY = 0f
                            rotationZ = 0f
                            scaleX = entranceScale
                            scaleY = entranceScale
                            alpha = if (isIncoming) 1f else 0f
                            return@graphicsLayer
                        }
                        applyTrackTransition(
                            style = activeTransition,
                            offset = pageOffset,
                            isIncoming = isIncoming,
                            stageWidth = stageWidth,
                            entranceScale = entranceScale
                        )
                    })
                    .then(Modifier.zIndex(layerZ))
                GestureAwareArtworkBox(
                    item = artItem,
                    shape = shape,
                    flipMode = if (isCurrent) stageCtx.flipMode else CoverFlipMode.NONE,
                    lyricSnippet = if (isCurrent) stageCtx.lyricSnippet else null,
                    genre = if (isCurrent) stageCtx.genre else "",
                    controlsEnabled = stageCtx.controlsEnabled,
                    onAction = stageCtx.onArtAction,
                    heartBurstCounter = if (isCurrent) stageCtx.heartBurstCounter else 0,
                    rippleCounter = if (isCurrent) stageCtx.rippleCounter else 0,
                    enableHorizontalSwipe = false,
                    modifier = coverMod
                ) {
                    SonoraLayeredCover(
                        contentUri = artItem.contentUri,
                        filePath = artItem.filePath,
                        albumId = artItem.albumId,
                        contentDescription = artItem.title,
                        songId = artItem.trackId,
                        lastModifiedMs = artItem.lastModifiedMs,
                        sizeBytes = artItem.sizeBytes,
                        shape = shape,
                        iconSize = if (sizeDp != null) 72.dp else 84.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtStage(
    currentItem: QueueItem,
    @Suppress("UNUSED_PARAMETER") forwardDirection: Boolean,
    sizeDp: Int,
    shape: Shape? = null
) {
    val shapes = SonoraTheme.tokens.themeConfig.shapes
    val resolvedShape = shape ?: remember(shapes) { shapes.nowPlayingArtShape() }
    QueueCoverPager(
        fallbackItem = currentItem,
        sizeDp = sizeDp,
        shape = resolvedShape,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Design 1: "Expressive" — matches the teal reference layout:
 * - Full-bleed artwork-tinted background color (rich deep tone derived from active color scheme)
 * - Sparse faint circular accents in the background
 * - Small circular translucent collapse button top-left; artist-brush + stats + info top-right
 * - Large centered pinched/shaped artwork
 * - Centered bold white title + muted artist name
 * - Compact mood/tag/note preview strip (hidden when empty)
 * - Asymmetrical Row 1: wide white Play/Pause pill with dark text on LEFT + scalloped Next button on RIGHT
 * - Asymmetrical Row 2: scalloped Previous button on LEFT + clean seek bar with timestamps underneath
 * - Bottom connected segmented pill bar (Shuffle, Like, Organize, Lyrics, Repeat, Queue)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveDesign(
    playback: PlaybackUiState,
    item: QueueItem,
    fwd: Boolean,
    meta: NowPlayingMetaPreview,
    hasLyrics: Boolean,
    cb: NowPlayingCallbacks,
    modifier: Modifier
) {
    androidx.compose.runtime.SideEffect {
        com.example.core.debug.SonoraTransitionProbe.recordRecomposition("ExpressiveDesign")
    }
    val shapes = SonoraTheme.tokens.themeConfig.shapes
    val artShape: Shape = remember(shapes) {
        if (shapes.preset == ShapePresetId.RETRO_POP && shapes.nowPlayingArt == ShapeChoice.COOKIE) {
            SonoraExpressiveShapes.ExpressiveWaistShape
        } else {
            shapes.nowPlayingArtShape()
        }
    }
    val skipShape: Shape = remember(shapes) {
        if (shapes.preset == ShapePresetId.RETRO_POP && shapes.skipButtons == ShapeChoice.BURST) {
            SonoraExpressiveShapes.Cookie9Shape
        } else {
            shapes.skipButtonsShape()
        }
    }
    val controlsEntryProvider = LocalNowPlayingStageContext.current.controlsEntryProvider

    Box(modifier = modifier.fillMaxSize()) {
        // Animated expressive gradient lives in its own leaf composable so displayAccentColor changes
        // never recompose ExpressiveDesign or QueueCoverPager.
        ExpressiveGradientBackground(modifier = Modifier.fillMaxSize())

        // Subtle luminous circular accents
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dotCol = Color.White.copy(alpha = 0.09f)
            drawCircle(dotCol, 5.dp.toPx(), Offset(w * 0.14f, h * 0.12f))
            drawCircle(dotCol, 3.dp.toPx(), Offset(w * 0.78f, h * 0.18f))
            drawCircle(dotCol, 4.dp.toPx(), Offset(w * 0.08f, h * 0.44f))
            drawCircle(dotCol, 6.dp.toPx(), Offset(w * 0.90f, h * 0.38f))
            drawCircle(dotCol, 3.5.dp.toPx(), Offset(w * 0.24f, h * 0.56f))
            drawCircle(dotCol, 4.5.dp.toPx(), Offset(w * 0.85f, h * 0.62f))
            drawCircle(dotCol, 3.dp.toPx(), Offset(w * 0.60f, h * 0.08f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ExpressiveHeaderBar(
                cb = cb,
                controlsEntryProvider = controlsEntryProvider
            )

            Spacer(modifier = Modifier.weight(0.38f))

            // Full-width HorizontalPager so adjacent covers never clip at the sides
            QueueCoverPager(
                fallbackItem = item,
                sizeDp = 286,
                shape = artShape,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.weight(0.30f))

            ExpressiveTitleBlock(
                item = item,
                meta = meta,
                cb = cb,
                controlsEntryProvider = controlsEntryProvider
            )

            Spacer(modifier = Modifier.weight(0.32f))

            ExpressiveControlsBlock(
                playback = playback,
                item = item,
                meta = meta,
                hasLyrics = hasLyrics,
                skipShape = skipShape,
                cb = cb,
                controlsEntryProvider = controlsEntryProvider
            )
        }
    }
}

private data class ExpressiveColors(
    val deepBgTarget: Color,
    val bottomBgTarget: Color,
    val onBg: Color,
    val onBgMuted: Color,
    val softChipBg: Color,
    val activePillBg: Color,
    val onActivePill: Color
)

@Composable
private fun rememberExpressiveColors(): ExpressiveColors {
    val config = SonoraTheme.tokens.themeConfig
    val isDark = SonoraTheme.tokens.isDark
    val accentSeed = LocalNowPlayingStageContext.current.displayAccentColor ?: SonoraTheme.tokens.accentSeedColor
    // Dark base strictly in tone 6..12; light mode airy tonal base.
    // Title: tone 25 (light) / 90 (dark); Artist/album/tags: tone 35 (light) / 80 (dark); contrast >= 4.5:1.
    return remember(accentSeed, isDark, config.expressiveBgSaturation, config.expressiveBgBrightness) {
        val deepBgTarget = if (isDark) {
            val darkTone = (6f + config.expressiveBgBrightness * 6f).coerceIn(6f, 12f)
            com.example.core.designsystem.SonoraColorEngine.toneColor(
                accentSeed,
                tone = darkTone,
                chromaScale = (0.32f + config.expressiveBgSaturation * 0.30f).coerceIn(0.24f, 0.65f)
            )
        } else {
            val lightTone = (82f + config.expressiveBgBrightness * 14f).coerceIn(82f, 95f)
            com.example.core.designsystem.SonoraColorEngine.toneColor(
                accentSeed,
                tone = lightTone,
                chromaScale = (0.28f + config.expressiveBgSaturation * 0.30f).coerceIn(0.20f, 0.64f)
            )
        }
        val bottomBgTarget = if (isDark) {
            com.example.core.designsystem.SonoraColorEngine.toneColor(deepBgTarget, 6f, 0.34f)
        } else {
            com.example.core.designsystem.SonoraColorEngine.toneColor(deepBgTarget, 84f, 0.34f)
        }
        val onBg = com.example.core.designsystem.SonoraColorEngine.nowPlayingTextColor(accentSeed, deepBgTarget, isDark)
        val onBgMuted = com.example.core.designsystem.SonoraColorEngine.nowPlayingMutedTextColor(accentSeed, deepBgTarget, isDark)
        ExpressiveColors(
            deepBgTarget = deepBgTarget,
            bottomBgTarget = bottomBgTarget,
            onBg = onBg,
            onBgMuted = onBgMuted,
            softChipBg = if (isDark) Color.White.copy(alpha = 0.14f) else onBg.copy(alpha = 0.10f),
            activePillBg = if (isDark) onBg.copy(alpha = 0.96f) else onBg,
            onActivePill = deepBgTarget
        )
    }
}

@Composable
private fun ExpressiveGradientBackground(modifier: Modifier = Modifier) {
    val config = SonoraTheme.tokens.themeConfig
    val motion = SonoraTheme.tokens.motion
    val colors = rememberExpressiveColors()
    val colorAnimSpec = if (motion.reduceMotion) snap<Color>() else tween<Color>(durationMillis = 500)
    // Keep animated background colors as State<Color> (never `by` delegated)
    // so only drawBehind re-runs per frame with zero recomposition during track changes.
    val deepBgState: State<Color> = animateColorAsState(colors.deepBgTarget, colorAnimSpec, label = "exp_deep_bg")
    val bottomBgState: State<Color> = animateColorAsState(colors.bottomBgTarget, colorAnimSpec, label = "exp_bottom_bg")

    // Apply user's expressive background color strength slider while keeping animated background visible.
    val bgStrength = config.expressiveBgStrength.coerceIn(0.2f, 1f)
    val topAlpha = (0.14f + bgStrength * 0.58f).coerceIn(0.14f, 0.80f)
    val bottomAlpha = (topAlpha + 0.14f).coerceAtMost(0.92f)
    Box(
        modifier = modifier.drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        deepBgState.value.copy(alpha = topAlpha),
                        bottomBgState.value.copy(alpha = bottomAlpha)
                    )
                )
            )
        }
    )
}

@Composable
private fun ExpressiveHeaderBar(
    cb: NowPlayingCallbacks,
    controlsEntryProvider: () -> Float
) {
    val stageCtx = LocalNowPlayingStageContext.current
    val controlsEnabled = stageCtx.controlsEnabled
    val colors = rememberExpressiveColors()
    val onBg = colors.onBg
    val softChipBg = colors.softChipBg
    // Top bar: translucent circular collapse button left, stats + brush + info right
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .nowPlayingContentEntry(controlsEntryProvider),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
                val collapseInter = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = softChipBg,
                    enabled = controlsEnabled,
                    onClick = cb.onCollapse,
                    interactionSource = collapseInter,
                    modifier = Modifier.size(48.dp).instantBouncyPress(collapseInter, 0.86f).testTag("np_collapse_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = onBg, modifier = Modifier.size(28.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val statsInter = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = softChipBg,
                        enabled = controlsEnabled,
                        onClick = cb.onOpenStats,
                        interactionSource = statsInter,
                        modifier = Modifier.size(48.dp).instantBouncyPress(statsInter, 0.86f).testTag("np_stats_top_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.BarChart, contentDescription = "Track stats", tint = onBg, modifier = Modifier.size(23.dp))
                        }
                    }
                    val brushInter = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = softChipBg,
                        enabled = controlsEnabled,
                        onClick = cb.onOpenDesignPicker,
                        interactionSource = brushInter,
                        modifier = Modifier.size(48.dp).instantBouncyPress(brushInter, 0.86f).testTag("np_design_brush_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Brush, contentDescription = "Choose Now Playing design", tint = onBg, modifier = Modifier.size(22.dp))
                        }
                    }
                    val infoInter = remember { MutableInteractionSource() }
                    Surface(
                        shape = CircleShape,
                        color = softChipBg,
                        enabled = controlsEnabled,
                        onClick = cb.onOpenSongInfo,
                        interactionSource = infoInter,
                        modifier = Modifier.size(48.dp).instantBouncyPress(infoInter, 0.86f).testTag("np_info_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Info, contentDescription = "Song info", tint = onBg, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
}

@Composable
private fun ExpressiveTitleBlock(
    item: QueueItem,
    meta: NowPlayingMetaPreview,
    cb: NowPlayingCallbacks,
    controlsEntryProvider: () -> Float
) {
    val stageCtx = LocalNowPlayingStageContext.current
    val colors = rememberExpressiveColors()
    NowPlayingInfoBlock(
        item = item,
        meta = meta,
        cb = cb,
        designId = NowPlayingDesignId.EXPRESSIVE.id,
        personalState = stageCtx.personalState,
        genre = stageCtx.genre,
        composer = stageCtx.composer,
        albumArtist = stageCtx.albumArtist,
        trackNumber = stageCtx.trackNumber,
        discNumber = stageCtx.discNumber,
        onSetRatingHalfStars = cb.onSetRatingHalfStars,
        onOpenGenre = cb.onOpenGenre,
        textColor = colors.onBg,
        mutedColor = colors.onBgMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .nowPlayingContentEntry(controlsEntryProvider)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveControlsBlock(
    playback: PlaybackUiState,
    item: QueueItem,
    meta: NowPlayingMetaPreview,
    hasLyrics: Boolean,
    skipShape: Shape,
    cb: NowPlayingCallbacks,
    controlsEntryProvider: () -> Float
) {
    val haptic = LocalHapticFeedback.current
    val cs = MaterialTheme.colorScheme
    val motion = SonoraTheme.tokens.motion
    val controlsEnabled = LocalNowPlayingStageContext.current.controlsEnabled
    val colors = rememberExpressiveColors()
    val onBg = colors.onBg
    val onBgMuted = colors.onBgMuted
    val softChipBg = colors.softChipBg
    val activePillBg = colors.activePillBg
    val onActivePill = colors.onActivePill
            // Controls enter with motion (24dp rise + fade from progress 0.4)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .nowPlayingContentEntry(controlsEntryProvider)
            ) {
            // Asymmetrical Row 1: wide Play/Pause pill with text on LEFT + scalloped Next button on RIGHT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val playInter = remember { MutableInteractionSource() }
                val pressed by playInter.collectIsPressedAsState()
                val showPause = playback.playWhenReady
                val playCorner by animateDpAsState(
                    if (pressed) 20.dp else if (showPause) 28.dp else 38.dp,
                    motion.expressiveSpring(),
                    label = "exp_play_corner"
                )
                val playShapeExp = RoundedCornerShape(playCorner)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .instantBouncyPress(playInter, 0.88f)
                        .clip(playShapeExp)
                        .background(activePillBg)
                        .combinedClickable(
                            enabled = controlsEnabled,
                            interactionSource = playInter,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                cb.onTogglePlayPause()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                cb.onRestartTrack()
                            }
                        )
                        .testTag("np_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = if (showPause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (showPause) "Pause (hold to restart)" else "Play (hold to restart)",
                            tint = onActivePill,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (showPause) "Pause" else "Play",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = onActivePill
                        )
                    }
                }

                val nextInter = remember { MutableInteractionSource() }
                Surface(
                    shape = skipShape,
                    color = softChipBg,
                    enabled = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cb.onNext()
                    },
                    interactionSource = nextInter,
                    modifier = Modifier
                        .size(76.dp)
                        .instantBouncyPress(nextInter, 0.85f)
                        .testTag("np_next_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = onBg,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Asymmetrical Row 2: scalloped Previous button on LEFT + seek bar with timestamps underneath
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val prevInter = remember { MutableInteractionSource() }
                Surface(
                    shape = skipShape,
                    color = softChipBg,
                    enabled = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cb.onPrevious()
                    },
                    interactionSource = prevInter,
                    modifier = Modifier
                        .size(72.dp)
                        .instantBouncyPress(prevInter, 0.85f)
                        .testTag("np_prev_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = onBg,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                SeekBarBlock(
                    playback = playback,
                    onSeekTo = cb.onSeekTo,
                    tint = onBgMuted,
                    activeColor = onBg,
                    inactiveColor = onBg.copy(alpha = 0.22f),
                    modifier = Modifier.weight(1f),
                    displayedItem = item
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Lifted, bolder connected bottom segmented button group with glowing Lyrics accent when available
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val shuffleOn = playback.shuffleMode != SonoraShuffleMode.OFF
                val repeatOn = playback.repeatMode != SonoraRepeatMode.OFF

                ExpressiveGroupButton(
                    icon = Icons.Rounded.Shuffle,
                    label = "Shuffle",
                    active = shuffleOn,
                    index = 0,
                    count = 6,
                    activeBg = activePillBg,
                    inactiveBg = softChipBg,
                    activeTint = onActivePill,
                    inactiveTint = onBg,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cb.onCycleShuffle()
                    },
                    modifier = Modifier.weight(1f)
                )
                ExpressiveGroupButton(
                    icon = if (playback.isCurrentFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    label = "Like",
                    active = playback.isCurrentFavorite,
                    index = 1,
                    count = 6,
                    activeBg = cs.errorContainer,
                    inactiveBg = softChipBg,
                    activeTint = cs.onErrorContainer,
                    inactiveTint = onBg,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cb.onToggleFavorite()
                    },
                    modifier = Modifier.weight(1f)
                )
                ExpressiveGroupButton(
                    icon = Icons.Rounded.BookmarkBorder,
                    label = "Organize",
                    active = !meta.isEmpty,
                    index = 2,
                    count = 6,
                    activeBg = activePillBg,
                    inactiveBg = softChipBg,
                    activeTint = onActivePill,
                    inactiveTint = onBg,
                    onClick = cb.onOpenOrganize,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveGroupButton(
                    icon = Icons.Rounded.Lyrics,
                    label = "Lyrics",
                    active = hasLyrics,
                    index = 3,
                    count = 6,
                    activeBg = cs.primaryContainer,
                    inactiveBg = softChipBg,
                    activeTint = cs.onPrimaryContainer,
                    inactiveTint = onBg,
                    onClick = cb.onOpenLyrics,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveGroupButton(
                    icon = playback.repeatMode.icon(),
                    label = "Repeat",
                    active = repeatOn,
                    index = 4,
                    count = 6,
                    activeBg = activePillBg,
                    inactiveBg = softChipBg,
                    activeTint = onActivePill,
                    inactiveTint = onBg,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        cb.onCycleRepeat()
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        cb.onLongPressRepeat()
                    },
                    modifier = Modifier.weight(1f)
                )
                ExpressiveGroupButton(
                    icon = Icons.Rounded.QueueMusic,
                    label = "Queue",
                    active = false,
                    index = 5,
                    count = 6,
                    activeBg = activePillBg,
                    inactiveBg = softChipBg,
                    activeTint = onActivePill,
                    inactiveTint = onBg,
                    onClick = cb.onOpenQueue,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveGroupButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    index: Int,
    count: Int,
    activeBg: Color,
    inactiveBg: Color,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    val inter = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(
        topStart = if (index == 0) 28.dp else 9.dp,
        bottomStart = if (index == 0) 28.dp else 9.dp,
        topEnd = if (index == count - 1) 28.dp else 9.dp,
        bottomEnd = if (index == count - 1) 28.dp else 9.dp
    )
    Box(
        modifier = modifier
            .height(58.dp)
            .instantBouncyPress(inter, 0.85f)
            .clip(shape)
            .background(if (active) activeBg else inactiveBg)
            .combinedClickable(
                interactionSource = inter,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("np_action_$label"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeTint else inactiveTint,
            modifier = Modifier.size(25.dp)
        )
    }
}

// 2. Minimal
@Composable
private fun MinimalDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopHeader("Minimal", item, cb)
        Spacer(modifier = Modifier.weight(1f))
        ArtStage(item, fwd, 240, shape = RoundedCornerShape(28.dp))
        Spacer(modifier = Modifier.height(30.dp))
        NowPlayingInfoBlock(
            item = item,
            meta = meta,
            cb = cb,
            designId = NowPlayingDesignId.MINIMAL.id,
            personalState = LocalNowPlayingStageContext.current.personalState,
            genre = LocalNowPlayingStageContext.current.genre,
            composer = LocalNowPlayingStageContext.current.composer,
            albumArtist = LocalNowPlayingStageContext.current.albumArtist,
            trackNumber = LocalNowPlayingStageContext.current.trackNumber,
            discNumber = LocalNowPlayingStageContext.current.discNumber,
            onSetRatingHalfStars = cb.onSetRatingHalfStars,
            onOpenGenre = cb.onOpenGenre
        )
        Spacer(modifier = Modifier.height(22.dp))
        SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
        Spacer(modifier = Modifier.height(20.dp))
        TransportControls(playback, cb, widePlayPill = false)
        Spacer(modifier = Modifier.weight(1f))
        UtilityActionStrip(playback, cb, hasLyrics)
    }
}

// 3. Full cover
@Composable
private fun FullCoverDesign(playback: PlaybackUiState, item: QueueItem, @Suppress("UNUSED_PARAMETER") fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        QueueCoverPager(
            fallbackItem = item,
            sizeDp = null,
            shape = RectangleShape,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, Color.Black.copy(alpha = 0.78f))
                )
            )
        )
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(18.dp)) {
            TopHeader("Full cover", item, cb, tint = Color.White)
            Spacer(modifier = Modifier.weight(1f))
            GlassSurface(shape = RoundedCornerShape(30.dp), tintColor = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val fcStage = LocalNowPlayingStageContext.current
                    NowPlayingInfoBlock(
                        item = item,
                        meta = meta,
                        cb = cb,
                        designId = NowPlayingDesignId.FULL_COVER.id,
                        personalState = fcStage.personalState,
                        genre = fcStage.genre,
                        composer = fcStage.composer,
                        albumArtist = fcStage.albumArtist,
                        trackNumber = fcStage.trackNumber,
                        discNumber = fcStage.discNumber,
                        onSetRatingHalfStars = cb.onSetRatingHalfStars,
                        onOpenGenre = cb.onOpenGenre,
                        overrideAlignment = com.example.core.library.sorting.InfoAlignment.START
                    )
                    SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
                    TransportControls(playback, cb, widePlayPill = false)
                    UtilityActionStrip(playback, cb, hasLyrics)
                }
            }
        }
    }
}

// 4. Vinyl turntable
@Composable
private fun VinylDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    val spin = if (playback.isPlaying && !SonoraTheme.tokens.motion.reduceMotion) {
        val inf = rememberInfiniteTransition(label = "vinyl_spin")
        val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart), label = "deg")
        a
    } else 0f

    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopHeader("Vinyl", item, cb)
        Spacer(modifier = Modifier.weight(0.5f))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(300.dp)) {
            Canvas(modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = spin }) {
                drawCircle(Color(0xFF16161A))
                for (r in 1..6) {
                    drawCircle(Color.White.copy(alpha = 0.08f), radius = size.minDimension * (0.24f + r * 0.042f), style = Stroke(1.5f))
                }
                drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 2f)
            }
            Box(modifier = Modifier.graphicsLayer { rotationZ = spin }) {
                ArtStage(item, fwd, 152, shape = CircleShape)
            }
            Box(modifier = Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
        }
        Spacer(modifier = Modifier.weight(0.5f))
        val vStage = LocalNowPlayingStageContext.current
        NowPlayingInfoBlock(
            item = item,
            meta = meta,
            cb = cb,
            designId = NowPlayingDesignId.VINYL_TURNTABLE.id,
            personalState = vStage.personalState,
            genre = vStage.genre,
            composer = vStage.composer,
            albumArtist = vStage.albumArtist,
            trackNumber = vStage.trackNumber,
            discNumber = vStage.discNumber,
            onSetRatingHalfStars = cb.onSetRatingHalfStars,
            onOpenGenre = cb.onOpenGenre
        )
        Spacer(modifier = Modifier.height(16.dp))
        SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
        Spacer(modifier = Modifier.height(12.dp))
        TransportControls(playback, cb, widePlayPill = false)
        Spacer(modifier = Modifier.height(14.dp))
        UtilityActionStrip(playback, cb, hasLyrics)
    }
}

// 5. Cassette deck
@Composable
private fun CassetteDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    val spin = if (playback.isPlaying && !SonoraTheme.tokens.motion.reduceMotion) {
        val inf = rememberInfiniteTransition(label = "reel_spin")
        val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart), label = "reel_deg")
        a
    } else 0f

    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopHeader("Cassette", item, cb)
        Spacer(modifier = Modifier.weight(0.45f))
        GlassSurface(shape = RoundedCornerShape(28.dp), tintColor = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().height(230.dp)) {
            Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SIDE A · ${item.formatExtension.uppercase().ifBlank { "HI-FI" }}", style = MaterialTheme.typography.labelMedium.copy(fontFamily = SonoraMonoFont), color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(formatDuration(playback.durationMs), style = MaterialTheme.typography.labelMedium.copy(fontFamily = SonoraMonoFont), color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
                Box(modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF1A1A1F)), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                        Reel(spin)
                        ArtStage(item, fwd, 68, shape = RoundedCornerShape(10.dp))
                        Reel(spin)
                    }
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.weight(0.45f))
        val cStage = LocalNowPlayingStageContext.current
        NowPlayingInfoBlock(
            item = item,
            meta = meta,
            cb = cb,
            designId = NowPlayingDesignId.CASSETTE.id,
            personalState = cStage.personalState,
            genre = cStage.genre,
            composer = cStage.composer,
            albumArtist = cStage.albumArtist,
            trackNumber = cStage.trackNumber,
            discNumber = cStage.discNumber,
            onSetRatingHalfStars = cb.onSetRatingHalfStars,
            onOpenGenre = cb.onOpenGenre
        )
        Spacer(modifier = Modifier.height(16.dp))
        SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
        Spacer(modifier = Modifier.height(14.dp))
        TransportControls(playback, cb, widePlayPill = false)
        Spacer(modifier = Modifier.height(14.dp))
        UtilityActionStrip(playback, cb, hasLyrics)
    }
}

@Composable
private fun Reel(rotationDeg: Float) {
    val ring = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(54.dp).graphicsLayer { rotationZ = rotationDeg }) {
        drawCircle(Color.White.copy(alpha = 0.85f), style = Stroke(3f))
        for (i in 0..5) {
            val a = i * (Math.PI / 3.0)
            drawLine(
                color = ring,
                start = center,
                end = Offset(center.x + (cos(a) * size.minDimension * 0.36f).toFloat(), center.y + (sin(a) * size.minDimension * 0.36f).toFloat()),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
    }
}

// 6. Card stack
@Composable
private fun CardStackDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    val prevItem = playback.queue.getOrNull(playback.currentIndex - 1)
    val nextItem = playback.queue.getOrNull(playback.currentIndex + 1)
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopHeader("Card stack", item, cb)
        Spacer(modifier = Modifier.weight(0.5f))
        Box(modifier = Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            if (prevItem != null) {
                Box(modifier = Modifier.offset(x = (-32).dp, y = 10.dp).graphicsLayer { rotationZ = -7f; alpha = 0.55f }) {
                    SonoraArtwork(
                        contentUri = prevItem.contentUri,
                        filePath = prevItem.filePath,
                        albumId = prevItem.albumId,
                        contentDescription = null,
                        shape = RoundedCornerShape(28.dp),
                        songId = prevItem.trackId,
                        lastModifiedMs = prevItem.lastModifiedMs,
                        sizeBytes = prevItem.sizeBytes,
                        modifier = Modifier.size(230.dp)
                    )
                }
            }
            if (nextItem != null) {
                Box(modifier = Modifier.offset(x = 32.dp, y = 12.dp).graphicsLayer { rotationZ = 7f; alpha = 0.55f }) {
                    SonoraArtwork(
                        contentUri = nextItem.contentUri,
                        filePath = nextItem.filePath,
                        albumId = nextItem.albumId,
                        contentDescription = null,
                        shape = RoundedCornerShape(28.dp),
                        songId = nextItem.trackId,
                        lastModifiedMs = nextItem.lastModifiedMs,
                        sizeBytes = nextItem.sizeBytes,
                        modifier = Modifier.size(230.dp)
                    )
                }
            }
            ArtStage(item, fwd, 264, shape = RoundedCornerShape(32.dp))
        }
        Spacer(modifier = Modifier.weight(0.5f))
        val csStage = LocalNowPlayingStageContext.current
        NowPlayingInfoBlock(
            item = item,
            meta = meta,
            cb = cb,
            designId = NowPlayingDesignId.CARD_STACK.id,
            personalState = csStage.personalState,
            genre = csStage.genre,
            composer = csStage.composer,
            albumArtist = csStage.albumArtist,
            trackNumber = csStage.trackNumber,
            discNumber = csStage.discNumber,
            onSetRatingHalfStars = cb.onSetRatingHalfStars,
            onOpenGenre = cb.onOpenGenre
        )
        Spacer(modifier = Modifier.height(16.dp))
        SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
        Spacer(modifier = Modifier.height(12.dp))
        TransportControls(playback, cb, widePlayPill = false)
        Spacer(modifier = Modifier.height(14.dp))
        UtilityActionStrip(playback, cb, hasLyrics)
    }
}

// 7. Big typography
@Composable
private fun BigTypographyDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        TopHeader("Big typography", item, cb)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ArtStage(item, fwd, 96, shape = RoundedCornerShape(22.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.artist.ifBlank { "Unknown artist" },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(enabled = item.artist.isNotBlank()) { cb.onOpenArtist(item.artist) }
                    )
                    item.year?.takeIf { it > 0 }?.let {
                        Text("$it · ${item.formatExtension.uppercase()}", style = MaterialTheme.typography.labelLarge.copy(fontFamily = SonoraMonoFont), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val btStage = LocalNowPlayingStageContext.current
            NowPlayingInfoBlock(
                item = item,
                meta = meta,
                cb = cb,
                designId = NowPlayingDesignId.BIG_TYPOGRAPHY.id,
                personalState = btStage.personalState,
                genre = btStage.genre,
                composer = btStage.composer,
                albumArtist = btStage.albumArtist,
                trackNumber = btStage.trackNumber,
                discNumber = btStage.discNumber,
                onSetRatingHalfStars = cb.onSetRatingHalfStars,
                onOpenGenre = cb.onOpenGenre,
                overrideAlignment = com.example.core.library.sorting.InfoAlignment.START
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
            TransportControls(playback, cb, widePlayPill = false)
            UtilityActionStrip(playback, cb, hasLyrics)
        }
    }
}

// 8. Lyrics first
@Composable
private fun LyricsFirstDesign(playback: PlaybackUiState, item: QueueItem, lyricSnippet: String?, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = cb.onCollapse, modifier = Modifier.testTag("np_collapse_button")) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Collapse") }
            LyricsFirstMiniArtwork(item = item)
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.artist.ifBlank { "Unknown artist" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable(enabled = item.artist.isNotBlank()) { cb.onOpenArtist(item.artist) })
            }
            IconButton(onClick = cb.onOpenDesignPicker, modifier = Modifier.testTag("np_design_brush_button")) {
                Icon(Icons.Rounded.Brush, contentDescription = "Choose Now Playing design")
            }
            IconButton(onClick = cb.onOpenSongInfo, modifier = Modifier.testTag("np_info_button")) { Icon(Icons.Rounded.Info, contentDescription = "Info") }
        }
        GlassSurface(
            shape = RoundedCornerShape(28.dp),
            tintColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp).clickable { cb.onOpenLyrics() }
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = lyricSnippet?.takeIf { it.isNotBlank() } ?: "Tap to open full synced lyrics, translations, and LRC editor for ${item.title}.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
        val lfStage = LocalNowPlayingStageContext.current
        NowPlayingInfoBlock(
            item = item,
            meta = meta,
            cb = cb,
            designId = NowPlayingDesignId.LYRICS_FIRST.id,
            personalState = lfStage.personalState,
            genre = lfStage.genre,
            composer = lfStage.composer,
            albumArtist = lfStage.albumArtist,
            trackNumber = lfStage.trackNumber,
            discNumber = lfStage.discNumber,
            onSetRatingHalfStars = cb.onSetRatingHalfStars,
            onOpenGenre = cb.onOpenGenre,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
            TransportControls(playback, cb, widePlayPill = false)
            UtilityActionStrip(playback, cb, hasLyrics)
        }
    }
}

@Composable
private fun LyricsFirstMiniArtwork(item: QueueItem) {
    val stageCtx = LocalNowPlayingStageContext.current
    GestureAwareArtworkBox(
        item = item,
        shape = RoundedCornerShape(14.dp),
        flipMode = CoverFlipMode.NONE,
        lyricSnippet = stageCtx.lyricSnippet,
        genre = stageCtx.genre,
        controlsEnabled = stageCtx.controlsEnabled,
        onAction = stageCtx.onArtAction,
        heartBurstCounter = stageCtx.heartBurstCounter,
        rippleCounter = stageCtx.rippleCounter,
        enableHorizontalSwipe = false,
        enableFlip = false,
        modifier = Modifier.size(44.dp)
    ) {
        SonoraArtwork(
            contentUri = item.contentUri,
            filePath = item.filePath,
            albumId = item.albumId,
            contentDescription = item.title,
            shape = RoundedCornerShape(14.dp),
            songId = item.trackId,
            lastModifiedMs = item.lastModifiedMs,
            sizeBytes = item.sizeBytes,
            modifier = Modifier.fillMaxSize()
        )
    }
}

// 9. Gesture only
@Composable
private fun GestureOnlyDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    val g = SonoraTheme.tokens.themeConfig.gestures
    val stageCtx = LocalNowPlayingStageContext.current
    var dragAccum by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(stageCtx.controlsEnabled) {
                if (!stageCtx.controlsEnabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -90f) cb.onNext()
                        else if (dragAccum > 90f) cb.onPrevious()
                    },
                    onHorizontalDrag = { _, drag -> dragAccum += drag }
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TopHeader("Gesture", item, cb)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ArtStage(item, fwd, 290)
                NowPlayingInfoBlock(
                    item = item,
                    meta = meta,
                    cb = cb,
                    designId = NowPlayingDesignId.GESTURE_ONLY.id,
                    personalState = stageCtx.personalState,
                    genre = stageCtx.genre,
                    composer = stageCtx.composer,
                    albumArtist = stageCtx.albumArtist,
                    trackNumber = stageCtx.trackNumber,
                    discNumber = stageCtx.discNumber,
                    onSetRatingHalfStars = cb.onSetRatingHalfStars,
                    onOpenGenre = cb.onOpenGenre
                )
                Text(
                    "Tap: ${g.singleTap.label} · Double: ${g.doubleTap.label} · Hold: ${g.longPress.label} · Swipe track",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
                UtilityActionStrip(playback, cb, hasLyrics)
            }
        }
    }
}

// 10. Split controls (one-handed)
@Composable
private fun SplitControlsDesign(playback: PlaybackUiState, item: QueueItem, fwd: Boolean, meta: NowPlayingMetaPreview, hasLyrics: Boolean, cb: NowPlayingCallbacks, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        TopHeader("One-handed", item, cb)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ArtStage(item, fwd, 148)
            val scStage = LocalNowPlayingStageContext.current
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NowPlayingInfoBlock(
                    item = item,
                    meta = meta,
                    cb = cb,
                    designId = NowPlayingDesignId.SPLIT_CONTROLS.id,
                    personalState = scStage.personalState,
                    genre = scStage.genre,
                    composer = scStage.composer,
                    albumArtist = scStage.albumArtist,
                    trackNumber = scStage.trackNumber,
                    discNumber = scStage.discNumber,
                    onSetRatingHalfStars = cb.onSetRatingHalfStars,
                    onOpenGenre = cb.onOpenGenre,
                    overrideAlignment = com.example.core.library.sorting.InfoAlignment.START
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        GlassSurface(shape = RoundedCornerShape(30.dp), tintColor = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SeekBarBlock(playback, cb.onSeekTo, displayedItem = item)
                TransportControls(playback, cb, widePlayPill = false)
                UtilityActionStrip(playback, cb, hasLyrics)
            }
        }
    }
}
