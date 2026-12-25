/*
 * Poster skin concept inspired by Mochy Music by @realidkroo
 * (https://github.com/realidkroo/Mochy-Music, GPL-3.0).
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.LikeStatus
import com.music.bitchord.data.NerdStats
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource

private val PosterSlate = Color(0xFF12191D)
private val PosterFallbackBg = Color(0xFF1E3340)
private val PosterAccentFallback = Color(0xFFB7D9F4)
private val PosterInk = Color(0xFFF4F7FA)

private enum class PosterPanel { NONE, LYRICS, OUTPUTS, QUEUE }

/**
 * The ReChord-style Poster now-playing screen: full-bleed artwork, a curved
 * progress rim, large expressive synced lyrics, a circular transport rail and
 * the track facts underneath. Shown only while Beta Design's "Now Playing
 * screen" setting is Poster, and only on phone-shaped windows.
 */
@Composable
internal fun PosterNowPlayingScreen(
    song: Song,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    durationMs: Long,
    lyrics: List<LyricLine>?,
    lyricsUnavailable: Boolean,
    queue: List<Song>,
    queueIndex: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    likeStatus: LikeStatus,
    repeatMode: Int,
    shuffleEnabled: Boolean,
    onToggleLike: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenMenu: () -> Unit,
    onJumpTo: (Int) -> Unit,
    onDismissPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artworkUrl = rememberRemoteArtworkUrl(song)
    val palette = rememberArtworkColors(artworkUrl)
    val background = remember(palette) { posterBackground(palette) }
    val accent = remember(palette) { posterAccent(palette) }
    val reduceMotion by PlayerSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceBlur by PlayerSettings.reduceDynamicBlur.collectAsStateWithLifecycle()

    var panel by remember(song.videoId) { mutableStateOf(PosterPanel.NONE) }

    val positionMs by rememberUpdatedState(position.positionMs)
    val fraction = if (durationMs > 0L) (position.positionMs / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val elapsed = remember(position.positionMs) { posterClock(position.positionMs) }
    val remaining = remember(position.positionMs, durationMs) {
        "-" + posterClock((durationMs - position.positionMs).coerceAtLeast(0L))
    }

    BoxWithConstraints(modifier.fillMaxSize().background(background)) {
        val widthDp = maxWidth
        val heightDp = maxHeight
        val artworkHeight = heightDp * 0.50f
        val titleSize = with(LocalDensity.current) { posterBaseSp(widthDp.value, heightDp.value).sp }

        // Hero artwork fading into the page colour.
        Box(Modifier.fillMaxWidth().height(artworkHeight)) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.32f),
                        0.52f to Color.Transparent,
                        0.78f to background.copy(alpha = 0.82f),
                        1f to background,
                    ),
                ),
            )
            PosterCircleButton(
                icon = Icons.Rounded.Close,
                label = "Close player",
                onClick = onDismissPlayer,
                accent = accent,
                filled = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 14.dp, top = 10.dp),
            )
        }

        Column(Modifier.fillMaxSize().padding(top = artworkHeight)) {
            PosterProgressRim(
                progress = fraction,
                elapsedLabel = elapsed,
                remainingLabel = remaining,
                onSeekFraction = onSeekFraction,
            )

            Box(Modifier.fillMaxWidth().weight(1f)) {
                Box(
                    Modifier.fillMaxSize().padding(start = 22.dp, end = 84.dp, top = 4.dp, bottom = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    PosterLyricBlock(
                        song = song,
                        lyrics = lyrics,
                        lyricsUnavailable = lyricsUnavailable,
                        isPlaying = isPlaying,
                        isLoading = isLoading,
                        position = position,
                        baseSize = titleSize,
                        accent = accent,
                        reduceMotion = reduceMotion,
                        reduceBlur = reduceBlur,
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PosterCircleButton(
                        icon = Icons.Rounded.Shuffle,
                        label = "Shuffle",
                        onClick = onToggleShuffle,
                        accent = accent,
                        active = shuffleEnabled,
                    )
                    PosterCircleButton(
                        icon = Icons.Rounded.MoreHoriz,
                        label = stringResource(Res.string.more),
                        onClick = onOpenMenu,
                        accent = accent,
                    )
                    PosterCircleButton(
                        icon = if (likeStatus == LikeStatus.LIKE) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = stringResource(if (likeStatus == LikeStatus.LIKE) Res.string.remove_from_liked else Res.string.like),
                        onClick = onToggleLike,
                        accent = accent,
                        active = likeStatus == LikeStatus.LIKE,
                    )
                    PosterCircleButton(
                        icon = Icons.Rounded.SkipPrevious,
                        label = "Previous",
                        onClick = onPrevious,
                        accent = accent,
                        enabled = hasPrevious,
                    )
                    PosterCircleButton(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        label = if (isPlaying) "Pause" else "Play",
                        onClick = onPlayPause,
                        accent = accent,
                        primary = true,
                    )
                    PosterCircleButton(
                        icon = Icons.Rounded.SkipNext,
                        label = "Next",
                        onClick = onNext,
                        accent = accent,
                        enabled = hasNext,
                    )
                }
            }

            PosterTrackFacts(
                song = song,
                accent = accent,
                lyricsLabel = stringResource(Res.string.open_lyrics),
                queueLabel = stringResource(Res.string.queue),
                onOpenLyrics = { panel = PosterPanel.LYRICS },
                onOpenOutputs = { panel = PosterPanel.OUTPUTS },
                onOpenQueue = { panel = PosterPanel.QUEUE },
            )
        }

        if (panel != PosterPanel.NONE) {
            PosterPanelOverlay(
                panel = panel,
                accent = accent,
                background = background,
                lyrics = lyrics,
                outputs = rememberAudioOutputs(),
                queue = queue,
                queueIndex = queueIndex,
                durationMs = durationMs,
                onDismiss = { panel = PosterPanel.NONE },
                onSeekFraction = { f ->
                    onSeekFraction(f)
                    panel = PosterPanel.NONE
                },
                onSelectOutput = { id ->
                    PlayerPlatform.host.selectAudioOutput(id)
                    panel = PosterPanel.NONE
                },
                onJumpTo = { index ->
                    onJumpTo(index)
                    panel = PosterPanel.NONE
                },
            )
        }
    }
}

@Composable
private fun PosterLyricBlock(
    song: Song,
    lyrics: List<LyricLine>?,
    lyricsUnavailable: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    position: PlaybackPosition,
    baseSize: TextUnit,
    accent: Color,
    reduceMotion: Boolean,
    reduceBlur: Boolean,
) {
    val fontFamily = MaterialTheme.typography.headlineLarge.fontFamily
    val lines = lyrics.orEmpty()
    val timed = remember(lines) { lines.any { it.timeMs > 0L } }
    val entries = remember(lines) { if (timed) posterPrepareLines(lines, null, 0.56f) else emptyList() }
    val playhead = rememberLyricPlayhead(position)
    val clock = rememberLyricClock(song.videoId, playhead, isPlaying)

    when {
        isLoading && lines.isEmpty() -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterExpressiveTitle(
                    text = song.title,
                    baseSize = baseSize,
                    color = PosterInk.copy(alpha = 0.9f),
                    fontFamily = fontFamily,
                    reduceMotion = true,
                )
                Text(
                    text = "Loading lyrics…",
                    color = PosterInk.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
        entries.isNotEmpty() -> {
            PosterExpressiveLyrics(
                entries = entries,
                clock = clock,
                color = PosterInk.copy(alpha = 0.9f),
                fontFamily = fontFamily,
                baseSize = baseSize,
                reduceMotion = reduceMotion,
                reduceBlur = reduceBlur,
                modifier = Modifier.fillMaxSize(),
            )
        }
        timed -> {
            PosterExpressiveTitle(
                text = song.title,
                baseSize = baseSize,
                color = PosterInk.copy(alpha = 0.9f),
                fontFamily = fontFamily,
                reduceMotion = reduceMotion,
            )
        }
        lines.isNotEmpty() -> {
            val visible = lines.filter { it.text.isNotBlank() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PosterExpressiveTitle(
                    text = posterLeadLine(visible, song.title),
                    baseSize = baseSize,
                    color = PosterInk.copy(alpha = 0.92f),
                    fontFamily = fontFamily,
                    reduceMotion = reduceMotion,
                )
                visible.drop(1).take(3).forEach { line ->
                    Text(
                        text = line.text,
                        color = PosterInk.copy(alpha = 0.42f),
                        fontSize = (baseSize.value * 0.78f).coerceAtLeast(15f).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PosterExpressiveTitle(
                    text = song.title,
                    baseSize = baseSize,
                    color = PosterInk.copy(alpha = 0.92f),
                    fontFamily = fontFamily,
                    reduceMotion = reduceMotion,
                )
                if (lyricsUnavailable) {
                    Text(
                        text = stringResource(Res.string.lyrics_not_available),
                        color = accent.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterProgressRim(
    progress: Float,
    elapsedLabel: String,
    remainingLabel: String,
    onSeekFraction: (Float) -> Unit,
) {
    val seek by rememberUpdatedState(onSeekFraction)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    seek((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                }
            }
            .semantics {
                contentDescription = "Playback progress"
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            },
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val p0 = Offset(0f, h * 0.88f)
            val p1 = Offset(w * 0.30f, h * 1.0f)
            val p2 = Offset(w * 0.60f, h * 0.20f)
            val p3 = Offset(w, h * 0.12f)
            fun point(t: Float): Offset {
                val u = 1f - t
                val x = u * u * u * p0.x + 3f * u * u * t * p1.x + 3f * u * t * t * p2.x + t * t * t * p3.x
                val y = u * u * u * p0.y + 3f * u * u * t * p1.y + 3f * u * t * t * p2.y + t * t * t * p3.y
                return Offset(x, y)
            }
            val steps = 64
            val full = Path().apply {
                moveTo(p0.x, p0.y)
                for (i in 1..steps) {
                    val q = point(i / steps.toFloat())
                    lineTo(q.x, q.y)
                }
            }
            drawPath(full, PosterInk.copy(alpha = 0.30f), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            val clamped = progress.coerceIn(0f, 1f)
            if (clamped > 0f) {
                val played = Path().apply {
                    moveTo(p0.x, p0.y)
                    for (i in 1..steps) {
                        val t = i / steps.toFloat()
                        if (t > clamped) break
                        val q = point(t)
                        lineTo(q.x, q.y)
                    }
                    val end = point(clamped)
                    lineTo(end.x, end.y)
                }
                drawPath(played, PosterInk.copy(alpha = 0.96f), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(PosterInk, radius = 4.5.dp.toPx(), center = point(clamped))
            }
        }
        Text(
            text = remainingLabel,
            color = PosterInk.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 18.dp),
        )
        Text(
            text = elapsedLabel,
            color = PosterInk.copy(alpha = 0.72f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 4.dp),
        )
    }
}

@Composable
private fun PosterCircleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    primary: Boolean = false,
    filled: Boolean = false,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val background = when {
        primary -> accent.copy(alpha = 0.92f)
        active -> accent.copy(alpha = 0.30f)
        filled -> Color.Black.copy(alpha = 0.28f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    val tint = when {
        primary -> PosterSlate
        active -> accent
        else -> PosterInk.copy(alpha = if (enabled) 0.92f else 0.34f)
    }
    Box(
        modifier = modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(if (primary) 26.dp else 21.dp))
    }
}

@Composable
private fun PosterTrackFacts(
    song: Song,
    accent: Color,
    lyricsLabel: String,
    queueLabel: String,
    onOpenLyrics: () -> Unit,
    onOpenOutputs: () -> Unit,
    onOpenQueue: () -> Unit,
) {
    val snapshot by NerdStats.current.collectAsStateWithLifecycle()
    val formatLine = remember(snapshot) { posterFormatLine(snapshot) }
    val activeOutput = rememberAudioOutputs().firstOrNull { it.isActive }
    val quality by PlayerSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val hideVolume by PlayerSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val volume = remember { PlayerPlatform.host.volume }
    val level by volume.level.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 84.dp)) {
            Text(
                text = song.title,
                color = accent,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = song.artist.uppercase(),
                color = PosterInk.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Playing from ${song.artist}",
                color = PosterInk.copy(alpha = 0.56f),
                fontSize = 11.sp,
            )
        }

        if (formatLine.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatLine,
                color = PosterInk.copy(alpha = 0.82f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        if (!hideVolume) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Volume",
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
                Slider(
                    value = level.coerceIn(0f, 1f),
                    onValueChange = { volume.set(it) },
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    colors = sliderColors(accent),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = PosterInk.copy(alpha = 0.72f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = posterQualityLabel(quality),
                color = PosterInk.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterFooterIcon(Icons.Rounded.ChatBubbleOutline, lyricsLabel, onOpenLyrics)
            PosterFooterIcon(Icons.Rounded.Cast, "Audio output", onOpenOutputs)
            PosterFooterIcon(Icons.AutoMirrored.Rounded.QueueMusic, queueLabel, onOpenQueue)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = activeOutput?.name?.takeIf { it.isNotBlank() } ?: "This device",
            color = PosterInk.copy(alpha = 0.52f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PosterFooterIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = PosterInk.copy(alpha = 0.78f), modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PosterPanelOverlay(
    panel: PosterPanel,
    accent: Color,
    background: Color,
    lyrics: List<LyricLine>?,
    outputs: List<AudioOutputDevice>,
    queue: List<Song>,
    queueIndex: Int,
    durationMs: Long,
    onDismiss: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSelectOutput: (Int?) -> Unit,
    onJumpTo: (Int) -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.66f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(lerp(background, Color.Black, 0.18f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            val heading = when (panel) {
                PosterPanel.LYRICS -> stringResource(Res.string.open_lyrics)
                PosterPanel.OUTPUTS -> "Audio output"
                PosterPanel.QUEUE -> stringResource(Res.string.queue)
                PosterPanel.NONE -> ""
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = heading,
                    color = PosterInk,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Close",
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onDismiss).padding(8.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            when (panel) {
                PosterPanel.LYRICS -> {
                    val lines = lyrics.orEmpty().filter { it.text.isNotBlank() }
                    if (lines.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.lyrics_not_available),
                            color = PosterInk.copy(alpha = 0.7f),
                            fontSize = 14.sp,
                        )
                    } else {
                        LazyColumn(Modifier.fillMaxSize()) {
                            itemsIndexed(lines) { _, line ->
                                val target = if (durationMs > 0L) (line.timeMs / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                Text(
                                    text = line.text,
                                    color = PosterInk.copy(alpha = if (line.timeMs > 0L) 0.9f else 0.62f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSeekFraction(target) }
                                        .padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
                PosterPanel.OUTPUTS -> {
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(outputs) { _, device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectOutput(device.id) }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (device.isActive) accent else PosterInk.copy(alpha = 0.25f)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = device.name.ifBlank { "Audio output" },
                                    color = PosterInk.copy(alpha = if (device.isActive) 1f else 0.8f),
                                    fontSize = 15.sp,
                                    fontWeight = if (device.isActive) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                PosterPanel.QUEUE -> {
                    LazyColumn(Modifier.fillMaxSize()) {
                        itemsIndexed(queue) { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onJumpTo(index) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.title,
                                    color = if (index == queueIndex) accent else PosterInk.copy(alpha = 0.9f),
                                    fontSize = 15.sp,
                                    fontWeight = if (index == queueIndex) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = item.artist,
                                    color = PosterInk.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                PosterPanel.NONE -> Unit
            }
        }
    }
}

@Composable
private fun sliderColors(accent: Color) = androidx.compose.material3.SliderDefaults.colors(
    thumbColor = accent,
    activeTrackColor = accent,
    inactiveTrackColor = PosterInk.copy(alpha = 0.24f),
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

private fun posterBackground(palette: MeshPalette): Color {
    val seed = palette.colors.firstOrNull() ?: PosterFallbackBg
    val mixed = lerp(PosterSlate, seed, 0.42f)
    return Color(
        red = mixed.red * 0.72f,
        green = mixed.green * 0.78f,
        blue = mixed.blue * 0.84f,
        alpha = 1f,
    )
}

private fun posterAccent(palette: MeshPalette): Color {
    val seed = palette.colors.firstOrNull() ?: PosterAccentFallback
    val lifted = lerp(seed, Color(0xFFD7ECFF), 0.55f)
    return Color(
        red = lifted.red * 0.86f,
        green = lifted.green * 0.92f,
        blue = lifted.blue.coerceAtLeast(0.88f),
        alpha = 1f,
    )
}

private fun posterBaseSp(widthDp: Float, heightDp: Float): Float =
    (widthDp / 12.5f).coerceIn(26f, 38f).coerceAtMost(heightDp / 15f)

private fun posterClock(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    val minutes = total / 60L
    val seconds = total % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun posterFormatLine(snapshot: NerdStats.Snapshot?): String {
    if (snapshot == null) return ""
    val parts = ArrayList<String>(4)
    val codec = snapshot.mimeType?.lowercase()?.let { mime ->
        when {
            "opus" in mime -> "Opus"
            "flac" in mime -> "FLAC"
            "webm" in mime -> "Opus"
            "mp4" in mime || "aac" in mime -> "AAC"
            "mpeg" in mime -> "MP3"
            "ogg" in mime || "vorbis" in mime -> "Vorbis"
            else -> mime.substringAfter('/').uppercase()
        }
    }
    if (!codec.isNullOrBlank()) parts += codec
    snapshot.sampleRateHz?.takeIf { it > 0 }?.let { hz ->
        val khz = hz / 1000.0
        parts += if (hz % 1000 == 0) "${khz.toInt()}.0 kHz" else "${"%.1f".format(khz)} kHz"
    }
    snapshot.bitrateKbps?.takeIf { it > 0 }?.let { parts += "$it kbps" }
    snapshot.channels?.let { channels ->
        parts += when (channels) {
            1 -> "Mono"
            2 -> "Stereo"
            else -> "$channels ch"
        }
    }
    return parts.joinToString(" · ")
}

private fun posterQualityLabel(quality: AudioQuality): String = "${quality.label} quality"

/** The first lyric line with words, or the track title when every line is blank. */
fun posterLeadLine(lines: List<LyricLine>, fallback: String): String =
    lines.firstOrNull { it.text.isNotBlank() }?.text ?: fallback
