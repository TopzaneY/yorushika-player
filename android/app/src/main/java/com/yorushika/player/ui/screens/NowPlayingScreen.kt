package com.yorushika.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.LyricTrackType
import com.yorushika.player.core.LyricsData
import com.yorushika.player.core.LyricsParser
import com.yorushika.player.core.OnlineLyricCandidate
import com.yorushika.player.core.PlaybackMode
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.ui.components.PlaybackSceneBackdrop
import com.yorushika.player.ui.components.SquareCoverArtwork
import com.yorushika.player.ui.components.YorushikaSeekSlider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onCycleMode: () -> Unit,
    onToggleLike: (String) -> Unit,
    onImportLyrics: (LyricTrackType) -> Unit,
    onAdjustLyricsOffset: (Long) -> Unit,
    onResetLyricsOffset: () -> Unit = {},
    onToggleShowLyrics: () -> Unit = {},
    onToggleShowTranslation: () -> Unit = {},
    onToggleShowRomaji: () -> Unit = {},
    onSetVolume: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    onPlayFromQueue: (String) -> Unit = {},
    onBookmarkActiveLine: (String, Long) -> Unit = { _, _ -> },
    onSearchOnlineLyrics: (String?) -> Unit = {},
    onApplyOnlineLyric: (OnlineLyricCandidate, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onExportLyricCard: (List<String>) -> Unit = {},
    onCyclePlaybackScene: () -> Unit = {},
    onOpenImmersive: () -> Unit = {},
    onOpenLinkedMv: (String) -> Unit = {},
    onSwitchOnlineSource: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    var card by remember { mutableStateOf<CardInput?>(null) }
    val track = state.currentTrack
    val linkedMv = track?.let { t -> state.mvItems.firstOrNull { it.linkedTrackId == t.id } }
    val release = track?.releaseId?.let { id -> CatalogData.releases.firstOrNull { it.id == id } }
    val lyrics = state.currentLyrics
    val activeLineIndex = lyrics?.let {
        LyricsParser.activeLineIndex(it.lines, state.positionMs, it.offsetMs)
    } ?: -1
    var fullScreenLyrics by remember(state.portraitDefaultPage) {
        mutableStateOf(state.portraitDefaultPage == "歌词")
    }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showVolumeBar by remember { mutableStateOf(false) }
    var showImportTrackDialog by remember { mutableStateOf(false) }
    var showOnlineLyricPanel by remember(track?.id) { mutableStateOf(false) }
    var onlineLyricKeyword by remember(track?.id) { mutableStateOf(track?.title.orEmpty()) }
    var isSeeking by remember(track?.id) { mutableStateOf(false) }
    var dragPositionMs by remember(track?.id) { mutableLongStateOf(state.positionMs) }

    card?.let { CardStudio(it) { card = null } }
    val fullLyricsListState = rememberLazyListState()
    val previewLyricsListState = rememberLazyListState()
    var fullUserScrolling by remember { mutableStateOf(false) }
    var previewUserScrolling by remember { mutableStateOf(false) }

    // G04: detect manual drag on fullscreen lyrics, pause auto-follow and resume after 1.5s
    LaunchedEffect(fullLyricsListState) {
        fullLyricsListState.interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is DragInteraction.Start -> fullUserScrolling = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    delay(1_500L)
                    fullUserScrolling = false
                }
            }
        }
    }
    LaunchedEffect(previewLyricsListState) {
        previewLyricsListState.interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is DragInteraction.Start -> previewUserScrolling = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    delay(1_500L)
                    previewUserScrolling = false
                }
            }
        }
    }
    LaunchedEffect(track?.id, activeLineIndex, fullScreenLyrics, fullUserScrolling, state.showTranslation, state.showRomaji, state.creative.vertical, state.creative.lyricSizes, showVolumeBar, showOnlineLyricPanel) {
        if (fullScreenLyrics && activeLineIndex >= 0 && !fullUserScrolling) {
            fullLyricsListState.centerLyric(activeLineIndex)
        }
    }
    LaunchedEffect(track?.id, activeLineIndex, fullScreenLyrics, previewUserScrolling, state.showLyrics, state.showTranslation, state.showRomaji, state.creative.lyricSizes, showVolumeBar, showOnlineLyricPanel) {
        if (!fullScreenLyrics && state.showLyrics && activeLineIndex >= 0 && !previewUserScrolling) {
            previewLyricsListState.centerLyric(activeLineIndex)
        }
    }

    BackHandler(enabled = fullScreenLyrics) {
        fullScreenLyrics = false
    }
    val previewLyricSize = state.creative.lyricSizes.getOrNull(0)?.sp ?: when (state.lyricFontScale) {
        "紧凑" -> 13.sp
        "较大" -> 17.sp
        else -> 15.sp
    }
    val fullActiveLyricSize = state.creative.lyricSizes.getOrNull(0)?.sp ?: when (state.lyricFontScale) {
        "紧凑" -> 20.sp
        "较大" -> 27.sp
        else -> 23.sp
    }
    val fullIdleLyricSize = state.creative.lyricSizes.getOrNull(0)?.let{(it-4).coerceAtLeast(12).sp} ?: when (state.lyricFontScale) {
        "紧凑" -> 16.sp
        "较大" -> 21.sp
        else -> 18.sp
    }

    fun shareActiveLyrics() {
        val song = track ?: return
        val data = lyrics ?: return
        val start = activeLineIndex.coerceAtLeast(0)
        card = CardInput(song.id, song.title, song.artist,
            data.lines.drop(start).take(5).joinToString("\n") { it.text },
            data.lines.joinToString("\n") { it.text }, song.coverUrl, release?.coverKey,
            if (state.durationMs > 0) state.positionMs.toFloat() / state.durationMs else null,
            translatedExcerpt = data.lines.drop(start).take(5).mapIndexed { offset, line ->
                listOfNotNull(line.text, LyricsParser.findMatchedText(data.translationLines, line.timeMs, start + offset)).joinToString("  /  ")
            }.joinToString("\n"),
            translatedFull = data.lines.mapIndexed { index, line ->
                listOfNotNull(line.text, LyricsParser.findMatchedText(data.translationLines, line.timeMs, index)).joinToString("  /  ")
            }.joinToString("\n"))
    }

    @Composable fun PlayerTools() {
        var expanded by remember { mutableStateOf(false) }
        Box {
            IconButton({ expanded = true }, Modifier.testTag("now_playing_tools")) {
                Icon(Icons.Rounded.MoreVert, strings.studio.playerTools)
            }
            DropdownMenu(expanded, { expanded = false }) {
                if (state.activeOnlinePlatform != null) DropdownMenuItem(
                    text = { Text(strings.switchSourceAction) },
                    onClick = { expanded = false; onSwitchOnlineSource() },
                    modifier = Modifier.testTag("now_playing_switch_source"))
                if (linkedMv != null) DropdownMenuItem(text = { Text(strings.playLinkedMv) },
                    onClick = { expanded = false; onOpenLinkedMv(linkedMv.id) }, modifier = Modifier.testTag("now_playing_open_mv"))
                DropdownMenuItem(text = { Text(strings.switchSceneAction) }, onClick = { expanded = false; onCyclePlaybackScene() },
                    modifier = Modifier.testTag("now_playing_cycle_scene"))
                DropdownMenuItem(text = { Text(strings.studio.scene) }, onClick = { expanded = false; onOpenImmersive() })
                DropdownMenuItem(text = { Text(strings.searchOnlineLyrics) }, enabled = track != null && !state.onlineLyricLoading,
                    onClick = {
                        expanded = false
                        showOnlineLyricPanel = !showOnlineLyricPanel
                        if (showOnlineLyricPanel && state.onlineLyricResults.isEmpty()) onSearchOnlineLyrics(onlineLyricKeyword.ifBlank { null })
                    }, modifier = Modifier.testTag("now_playing_search_online_lyrics"))
                DropdownMenuItem(text = { Text(strings.importLrcLyrics) }, enabled = track != null,
                    onClick = { expanded = false; showImportTrackDialog = true }, modifier = Modifier.testTag("now_playing_import_lyrics"))
            }
        }
    }

    /** 歌词侧栏：留住这句、译、罗、分享卡全部直接露出，调轴收在微调按钮里。 */
    @Composable fun LyricOffsetMenu() {
        var expanded by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { expanded = true },
                modifier = Modifier.size(34.dp).testTag("now_playing_lyric_tools"),
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = strings.studio.lyricTools,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded, { expanded = false }) {
                DropdownMenuItem(text = { Text(strings.formatLyricsOffset((lyrics?.offsetMs ?: 0L) / 1000.0) + " · " + strings.tapResetZero) },
                    onClick = onResetLyricsOffset, modifier = Modifier.testTag("lyrics_offset_reset"))
                listOf(-500L to "lyrics_offset_minus", -100L to "lyrics_offset_minus_fine",
                    100L to "lyrics_offset_plus_fine", 500L to "lyrics_offset_plus").forEach { (offset, tag) ->
                    DropdownMenuItem(text = { Text((if (offset > 0) "+" else "") + (offset / 1000.0) + "s") },
                        onClick = { onAdjustLyricsOffset(offset); expanded = false }, modifier = Modifier.testTag(tag))
                }
            }
        }
    }

    @Composable fun LyricSideActions() {
        val currentLine = lyrics?.lines?.getOrNull(activeLineIndex.coerceAtLeast(0))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(start = 6.dp),
        ) {
            // 直接留在歌词边的「留住这句」按钮
            IconButton(
                onClick = { currentLine?.let { onBookmarkActiveLine(it.text, it.timeMs ?: state.positionMs) } },
                enabled = currentLine != null,
                modifier = Modifier.size(34.dp).testTag("now_playing_bookmark_line"),
            ) {
                Icon(
                    Icons.Rounded.BookmarkAdd,
                    contentDescription = strings.bookmarkThisLine,
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            // 译文快捷开关
            Surface(
                shape = CircleShape,
                color = if (state.showTranslation) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleShowTranslation)
                    .testTag("lyrics_toggle_translation"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.lyricTranslationShort,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (state.showTranslation) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (state.showTranslation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // 罗马音快捷开关
            Surface(
                shape = CircleShape,
                color = if (state.showRomaji) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleShowRomaji)
                    .testTag("lyrics_toggle_romaji"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.lyricRomajiShort,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (state.showRomaji) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (state.showRomaji) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // 分享歌词卡片快捷入口
            IconButton(
                onClick = { shareActiveLyrics() },
                enabled = currentLine != null,
                modifier = Modifier.size(34.dp).testTag("now_playing_share_card"),
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = strings.shareLyricCard,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // 仅保留歌词时间轴偏移微调在下拉菜单里
            LyricOffsetMenu()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_now_playing"),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val coverSize = minOf(maxWidth - 48.dp, (maxHeight * if (state.showLyrics) 0.25f else 0.46f).coerceIn(112.dp, if (state.showLyrics) 190.dp else 340.dp))
            if (state.themeEffectsEnabled && !state.creative.reduceMotion) {
                PlaybackSceneBackdrop(
                    scene = state.playbackScene,
                    isPlaying = state.isPlaying,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (fullScreenLyrics) fullScreenLyrics = false else onCollapse()
                        },
                        modifier = Modifier.testTag("now_playing_collapse"),
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = strings.collapsePlayer)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (fullScreenLyrics) (track?.title ?: strings.lyricsTitle) else strings.nowPlayingHeader,
                            style = if (fullScreenLyrics) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
                            color = if (fullScreenLyrics) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (fullScreenLyrics && track != null) {
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    IconButton(
                        onClick = { fullScreenLyrics = !fullScreenLyrics },
                        modifier = Modifier.testTag("now_playing_toggle_lyrics_view"),
                    ) {
                        Icon(if (fullScreenLyrics) Icons.Rounded.Album else Icons.Rounded.Lyrics,
                            contentDescription = if (fullScreenLyrics) strings.returnToCover else strings.expandLyrics)
                    }
                    // 「更多」按钮统一放在右上角
                    PlayerTools()
                }

            if (showOnlineLyricPanel) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (state.onlineLyricLoading) "正在在线搜索歌词…" else strings.searchOnlineLyrics,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { showOnlineLyricPanel = false },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            ) {
                                Text(strings.close, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            androidx.compose.material3.OutlinedTextField(
                                value = onlineLyricKeyword,
                                onValueChange = { onlineLyricKeyword = it },
                                placeholder = { Text(strings.lyricsSearchKeywordHint) },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Search,
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSearch = {
                                        if (!state.onlineLyricLoading) {
                                            onSearchOnlineLyrics(onlineLyricKeyword.ifBlank { null })
                                        }
                                    },
                                ),
                                modifier = Modifier.weight(1f).testTag("online_lyric_keyword_input"),
                            )
                            TextButton(
                                onClick = { onSearchOnlineLyrics(onlineLyricKeyword.ifBlank { null }) },
                                enabled = !state.onlineLyricLoading,
                                modifier = Modifier.testTag("online_lyric_keyword_search"),
                            ) { Text(if (state.onlineLyricLoading) "搜索中" else strings.search) }
                        }
                        if (state.onlineLyricResults.isNotEmpty()) {
                            Text(strings.onlineLyricsCandidates, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            state.onlineLyricResults.take(4).forEach { candidate ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .testTag("online_lyric_candidate_${candidate.id}"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "${candidate.title} · ${candidate.artist}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = if (candidate.syncedLrc.isNotBlank()) strings.syncedTag else strings.plainTag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (candidate.syncedLrc.isNotBlank() || candidate.plainLyrics.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    onApplyOnlineLyric(candidate, true, false)
                                                    // 应用歌词后自动收起在线搜索面板
                                                    showOnlineLyricPanel = false
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("online_lyric_apply_lrc_${candidate.id}"),
                                            ) { Text(strings.applyLyricsOnlyAction, style = MaterialTheme.typography.labelSmall) }
                                        }
                                        if (candidate.coverUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    onApplyOnlineLyric(candidate, false, true)
                                                    // 应用封面后自动收起在线搜索面板
                                                    showOnlineLyricPanel = false
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("online_lyric_apply_cover_${candidate.id}"),
                                            ) { Text(strings.applyCoverOnlyAction, style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!fullScreenLyrics) {
                // 隐词模式下模仿 Apple Music 手机端：大封面居中呼吸展示
                if (!state.showLyrics) Spacer(Modifier.weight(0.6f)) else Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(coverSize)
                        .shadow(
                            elevation = if (state.showLyrics) 6.dp else 14.dp,
                            shape = RoundedCornerShape(if (state.showLyrics) 10.dp else 14.dp),
                        )
                        .clip(RoundedCornerShape(if (state.showLyrics) 10.dp else 14.dp)),
                ) {
                    SquareCoverArtwork(
                        track?.coverUrl?.ifBlank { release?.coverUrl },
                        release?.coverKey,
                        track?.title ?: "Yorushika",
                        Modifier.fillMaxSize(),
                        maxSizePx = 768,
                    )
                }
                if (!state.showLyrics) Spacer(Modifier.weight(0.8f)) else Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(track?.let { CatalogData.localizedSongTitle(it.title, state.creative.titleLanguage, state.appLanguage) }
                            ?: strings.noTrackSelected, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val metaLine = buildString {
                            append(track?.artist ?: strings.importInLibraryToPlay)
                            val albumTitle = release?.title.orEmpty()
                            if (track != null && albumTitle.isNotBlank()) {
                                append(" · ")
                                append(albumTitle)
                            }
                        }
                        Text(metaLine, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(onToggleShowLyrics, contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.testTag("lyrics_toggle_visibility")) {
                        Text(if (state.showLyrics) strings.lyricToggleHide else strings.lyricToggleShow, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton({ showVolumeBar = !showVolumeBar }, Modifier.testTag("now_playing_volume_toggle")) {
                        Icon(if (state.muted || state.volume <= 0.001f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            strings.volumeLabel)
                    }
                    if (track != null) IconButton({ onToggleLike(track.id) }, Modifier.testTag("now_playing_like")) {
                        Icon(if (track.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (track.liked) strings.unlike else strings.like)
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            if (fullScreenLyrics || state.showLyrics) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f)
                        .then(if (!fullScreenLyrics) Modifier.clickable { fullScreenLyrics = true } else Modifier)
                        .testTag(if (fullScreenLyrics) "screen_fullscreen_lyrics" else "now_playing_lyrics_card"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (lyrics == null || lyrics.lines.isEmpty()) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.noLyricsYet, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (track != null) TextButton({ showImportTrackDialog = true }) { Text(strings.importLocalLrcButton) }
                        }
                    } else {
                        CenteredLyrics(
                            lyrics = lyrics,
                            listState = if (fullScreenLyrics) fullLyricsListState else previewLyricsListState,
                            activeIndex = activeLineIndex, state = state, full = fullScreenLyrics,
                            // 预览与全屏都拉开当前句与非当前句的字号/视觉反差
                            activeSize = if (fullScreenLyrics) fullActiveLyricSize else (previewLyricSize.value + 3.5f).sp,
                            idleSize = if (fullScreenLyrics) fullIdleLyricSize else (previewLyricSize.value - 1f).coerceAtLeast(12f).sp,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onLine = { line -> if (fullScreenLyrics) line?.let(onSeek) else fullScreenLyrics = true },
                        )
                    }
                    if (lyrics != null && lyrics.lines.isNotEmpty()) {
                        LyricSideActions()
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            if (showVolumeBar) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("now_playing_volume_bar"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.testTag("now_playing_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (state.muted || state.volume <= 0.001f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (state.muted) strings.unmuteAction else strings.muteAction,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = state.effectiveVolume,
                            onValueChange = onSetVolume,
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${(state.effectiveVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 6.dp, end = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            val maxDuration = state.durationMs.coerceAtLeast(1L)
            val displayedPos = if (isSeeking) dragPositionMs else state.positionMs
            YorushikaSeekSlider(
                value = displayedPos.coerceIn(0L, maxDuration).toFloat(),
                onValueChange = {
                    isSeeking = true
                    dragPositionMs = it.toLong()
                },
                onValueChangeFinished = {
                    isSeeking = false
                    if (state.durationMs > 0L) {
                        onSeek(dragPositionMs)
                    }
                },
                valueRange = 0f..maxDuration.toFloat(),
                thumbPreset = state.seekThumbPreset,
                playedColorHex = state.seekPlayedColorHex,
                remainingColorHex = state.seekRemainingColorHex,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_slider"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    LyricsParser.formatTimestamp(displayedPos),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    LyricsParser.formatTimestamp(state.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                IconButton(onClick = onCycleMode, modifier = Modifier.testTag("now_playing_mode")) {
                    val icon = when (state.playbackMode) {
                        PlaybackMode.REPEAT_ONE -> Icons.Rounded.RepeatOne
                        PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
                        else -> Icons.Rounded.Repeat
                    }
                    Icon(icon, contentDescription = strings.playbackModeLabel(state.playbackMode))
                }
                IconButton(onClick = onSkipPrevious, modifier = Modifier.testTag("now_playing_prev")) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = strings.previous, modifier = Modifier.size(32.dp))
                }
                FilledIconButton(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("now_playing_play_pause"),
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.isPlaying) strings.pause else strings.play,
                        modifier = Modifier.size(32.dp),
                    )
                }
                IconButton(onClick = onSkipNext, modifier = Modifier.testTag("now_playing_next")) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = strings.next, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.testTag("now_playing_queue_button")) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = strings.playQueueTitle)
                }
            }
            }

            // D03: Current Play Queue Bottom Sheet Modal Dialog (full touch & accessibility isolation)
            if (showQueueSheet) {
                val trackMap = state.tracks.associateBy { it.id }
                val queueTracks = state.queueIds.mapNotNull { trackMap[it] }
                Dialog(
                    onDismissRequest = { showQueueSheet = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { showQueueSheet = false },
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                                )
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                                .testTag("now_playing_queue_sheet"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${strings.playQueueTitle} (${queueTracks.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                TextButton(
                                    onClick = { showQueueSheet = false },
                                    modifier = Modifier.testTag("queue_sheet_close_button"),
                                ) {
                                    Text(strings.close)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            if (queueTracks.isEmpty()) {
                                Text(
                                    text = strings.playQueueEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 24.dp),
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 380.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                ) {
                                    itemsIndexed(queueTracks, key = { idx, item -> "${idx}_${item.id}" }) { idx, qTrack ->
                                        val isCurrent = qTrack.id == state.currentTrackId
                                        Surface(
                                            onClick = {
                                                onPlayFromQueue(qTrack.id)
                                                showQueueSheet = false
                                            },
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("queue_item_${qTrack.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "%02d".format(idx + 1),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.width(28.dp),
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = qTrack.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = qTrack.artist,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                    )
                                                }
                                                if (isCurrent) {
                                                    Icon(
                                                        Icons.Rounded.PlayArrow,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // G01: 3-track lyrics import selector dialog
            if (showImportTrackDialog) {
                AlertDialog(
                    onDismissRequest = { showImportTrackDialog = false },
                    title = { Text(strings.lyricImportDialogTitle) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                LyricTrackType.ORIGINAL to strings.lyricTrackOriginal,
                                LyricTrackType.TRANSLATION to strings.lyricTrackTranslation,
                                LyricTrackType.ROMAJI to strings.lyricTrackRomaji,
                            ).forEach { (type, label) ->
                                OutlinedButton(
                                    onClick = {
                                        showImportTrackDialog = false
                                        onImportLyrics(type)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("import_lyric_track_${type.name}"),
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showImportTrackDialog = false }) { Text(strings.cancel) }
                    },
                    modifier = Modifier.testTag("lyrics_import_track_dialog"),
                )
            }
        }
    }
}

/** Center the actual active item's measured height rather than assuming fixed-height lyric rows. */
private suspend fun LazyListState.centerLyric(index: Int) {
    if (index < 0) return
    snapshotFlow { layoutInfo.totalItemsCount }.first { it > index }
    withFrameNanos { }
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(index)
        withFrameNanos { }
    }
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val delta = item.offset + item.size / 2f - center
    if (kotlin.math.abs(delta) > 1f) animateScrollBy(delta)
}

@Composable
private fun CenteredLyrics(
    lyrics: LyricsData, listState: LazyListState, activeIndex: Int, state: PlayerUiState,
    full: Boolean, activeSize: androidx.compose.ui.unit.TextUnit, idleSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier, onLine: (Long?) -> Unit,
) {
    BoxWithConstraints(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp).testTag("lyrics_centered_viewport"),
            contentPadding = PaddingValues(vertical = maxHeight / 2),
            verticalArrangement = Arrangement.spacedBy(if (full) 16.dp else 9.dp),
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                val active = index == activeIndex
                val translation = if (state.showTranslation) LyricsParser.findMatchedText(lyrics.translationLines, line.timeMs, index) else null
                val romaji = if (state.showRomaji) LyricsParser.findMatchedText(lyrics.romajiLines, line.timeMs, index) else null
                Column(Modifier.fillMaxWidth().clickable(enabled = !full || line.timeMs != null) { onLine(line.timeMs) }.padding(vertical = 4.dp)
                    .testTag("now_playing_lyric_line_$index"),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (state.creative.vertical) line.text.toCharArray().joinToString("\n") else line.text,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = if (active) activeSize else idleSize,
                            lineHeight = ((if (active) activeSize.value else idleSize.value) + 6).sp),
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) com.yorushika.player.ui.theme.parseHexColorOrNull(state.creative.highlight) ?: MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f), textAlign = TextAlign.Center)
                    if (!translation.isNullOrBlank()) Text(translation, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = (state.creative.lyricSizes.getOrNull(1) ?: 14).sp, textAlign = TextAlign.Center)
                    if (!romaji.isNullOrBlank()) Text(romaji, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .75f),
                        fontSize = (state.creative.lyricSizes.getOrNull(2) ?: 12).sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
