package com.yorushika.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.yorushika.player.core.LyricsData
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.yorushika.player.R
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.LyricsParser
import com.yorushika.player.core.MoonChapters
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.components.SquareCoverArtwork
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 对齐 PC 端 inkflow-scene.ts 的自然错落纵坐标与高频意象字库
private val INK_STAGGER_OFFSETS = listOf(0.dp, 26.dp, 10.dp, 34.dp, 16.dp)
private val INK_FOCAL_KANJI = setOf(
    '花', '春', '風', '雲', '雨', '海', '夏', '夜', '月', '空', '星', '雪',
    '火', '心', '声', '夢', '恋', '嘘', '忘', '逃', '影', '光', '燈', '灯',
    '詩', '歌', '君', '僕', '青', '藍', '白', '黒', '涙', '傷', '命',
)

private fun Context.findActivity(): Activity? {
    var cur = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

/**
 * 全屏横屏沉浸场景：进入时自动锁定横屏并隐藏系统栏，退出时恢复。
 * 对齐 PC 端 5 大场景：深夜电车、胶片放映机、墨流、月夜漫步、451°F 焚书。
 */
@Composable
fun ImmersiveScreen(state: PlayerUiState, controller: PlayerController) {
    val strings = LocalAppStrings.current
    val s = strings.studio
    val context = LocalContext.current
    val view = LocalView.current

    // 进入沉浸场景时锁定横屏并开启全屏沉浸模式，离开时恢复默认方向与系统栏
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        insetsController?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = prevOrientation
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    var scene by remember {
        mutableIntStateOf(
            when (state.themePreset) {
                ThemePreset.MAKEINU -> 1
                ThemePreset.MANUSCRIPT -> 2
                ThemePreset.TSUKI -> 3
                ThemePreset.FIRE_451 -> if (state.theme451Unlocked) 4 else 0
                else -> 0
            },
        )
    }
    var showHud by remember { mutableStateOf(true) }
    var hudInteractTick by remember { mutableIntStateOf(0) }
    // 沉浸场景默认 3.5 秒无操作后自动柔和隐身顶栏与底部进度条，轻触屏幕随时唤出/隐藏
    LaunchedEffect(showHud, hudInteractTick, scene) {
        if (showHud) {
            delay(3_500L)
            showHud = false
        }
    }
    var windowVideo by remember { mutableStateOf(false) }
    var fireworksEnabled by remember { mutableStateOf(true) }
    var filmDarkroom by remember { mutableStateOf(true) } // true=暗房深色，false=相纸浅色
    var filmAutoAdvance by remember { mutableStateOf(true) }
    var fireShowTranslation by remember { mutableStateOf(true) }
    var picture by remember { mutableIntStateOf(0) }
    var bursts by remember { mutableIntStateOf(0) }
    var showChapters by remember { mutableStateOf(false) }

    val linked = state.mvItems.firstOrNull { it.linkedTrackId == state.currentTrackId }
    val entries = state.creative.filmPhotos
    val moonChapters = MoonChapters.titles
    val chapter = moonChapters.firstOrNull { CatalogData.sameSongTitle(state.currentTrack?.title.orEmpty(), it) }
    val chapterIndex = chapter?.let { moonChapters.indexOf(it) } ?: -1

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        controller.updateCreative { it.copy(filmPhotos = (it.filmPhotos + uris.map { uri -> uri.toString() }).distinct().take(18)) }
    }

    // 胶片放映机自动轮播（对齐 PC 端 12 秒）
    LaunchedEffect(scene, filmAutoAdvance, entries.size) {
        if (scene == 1 && filmAutoAdvance && entries.size > 1) {
            while (true) {
                delay(12_000)
                picture = (picture + 1) % entries.size
            }
        }
    }

    // 播放月夜章节曲目时自动点亮对应绘本足迹
    LaunchedEffect(chapter, state.isPlaying, scene) {
        if (chapter != null && state.isPlaying && scene == 3) {
            controller.updateCreative { it.copy(moonWalked = it.moonWalked + chapter) }
        }
    }

    val lyrics = state.currentLyrics
    val activeIdx = lyrics?.let { LyricsParser.activeLineIndex(it.lines, state.positionMs, it.offsetMs) } ?: -1
    val activeLine = if (lyrics != null && activeIdx >= 0) lyrics.lines.getOrNull(activeIdx)?.text.orEmpty() else ""
    val activeTranslation = if (lyrics != null && activeIdx >= 0 && state.showTranslation) {
        val lineTime = lyrics.lines.getOrNull(activeIdx)?.timeMs
        LyricsParser.findMatchedText(lyrics.translationLines, lineTime, activeIdx).orEmpty()
    } else ""

    val motion = state.themeEffectsEnabled && !state.creative.reduceMotion && android.animation.ValueAnimator.areAnimatorsEnabled()
    val phase = if (motion) {
        val transition = rememberInfiniteTransition(label = "immersive_motion")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing)),
            label = "scene_phase",
        )
        value
    } else 0.4f
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f

    if (showChapters) {
        AlertDialog(
            onDismissRequest = { showChapters = false },
            title = { Text("${s.moon} · ${state.creative.moonWalked.size}/15") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    moonChapters.forEachIndexed { index, title ->
                        val walked = title in state.creative.moonWalked
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "%02d · %s".format(index + 1, title),
                                color = if (walked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (walked) Text("●", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showChapters = false }) { Text(strings.close) } },
        )
    }

    val isLightCanvas = (scene == 2) || (scene == 1 && !filmDarkroom)
    val hudFg = if (isLightCanvas) Color(0xFF2B241E) else Color.White
    val hudBg = if (isLightCanvas) Color(0xCCF3EDE3) else Color(0x9912161C)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E131B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (scene == 0) bursts++
                showHud = !showHud
            },
    ) {
        // 1. 场景底层动态画布
        when (scene) {
            0 -> TrainSceneContent(
                phase = phase,
                bursts = bursts,
                fireworksEnabled = fireworksEnabled,
                linkedMvUri = if (windowVideo) linked?.uri else null,
                state = state,
                activeLine = activeLine,
                activeTranslation = activeTranslation,
                progress = progress,
            )
            1 -> FilmProjectorSceneContent(
                phase = phase,
                motion = motion,
                darkroom = filmDarkroom,
                entries = entries,
                currentIndex = if (entries.isEmpty()) 0 else picture % entries.size,
                activeLine = activeLine,
                activeTranslation = activeTranslation,
                trackTitle = state.currentTrack?.title.orEmpty(),
            )
            2 -> InkflowWebViewSceneContent(
                phase = phase,
                motion = motion,
                trackId = state.currentTrackId.orEmpty(),
                lyrics = lyrics,
                activeIdx = activeIdx,
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                isPlaying = state.isPlaying,
                trackTitle = state.currentTrack?.title.orEmpty(),
                artist = state.currentTrack?.artist.orEmpty(),
                onSeekTo = { ms -> controller.seekTo(ms) },
                onToggleHud = { showHud = !showHud },
            )
            3 -> TsukiSceneContent(
                phase = phase,
                motion = motion,
                lyrics = lyrics,
                activeIdx = activeIdx,
                walkedCount = state.creative.moonWalked.size,
                activeLine = activeLine,
                activeTranslation = activeTranslation,
                trackTitle = state.currentTrack?.title.orEmpty(),
            )
            else -> Fire451SceneContent(
                phase = phase,
                activeLine = activeLine.ifBlank { state.currentTrack?.title.orEmpty() },
                activeTranslation = if (fireShowTranslation) activeTranslation else "",
            )
        }

        // 2. 顶部悬浮半透明控制栏（点击屏幕随时显隐）
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(hudBg, Color.Transparent),
                        ),
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { controller.openSecondary(null) },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = hudFg,
                        )
                    }
                    val sceneLabels = buildList {
                        add(s.window)
                        add(s.film)
                        add(s.ink)
                        add(s.moon)
                        if (state.theme451Unlocked) add(s.fire)
                    }
                    sceneLabels.forEachIndexed { idx, label ->
                        val selected = scene == idx
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else hudFg.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { scene = idx },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else hudFg,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // 当前场景专属快捷操作
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (scene) {
                        0 -> {
                            if (linked != null) {
                                HudChipButton(
                                    text = if (windowVideo) "窗内 MV：开" else "窗内 MV",
                                    fg = hudFg,
                                    active = windowVideo,
                                    onClick = { windowVideo = !windowVideo },
                                )
                            }
                            HudChipButton(
                                text = if (fireworksEnabled) "烟花：开" else "烟花：关",
                                fg = hudFg,
                                active = fireworksEnabled,
                                onClick = { fireworksEnabled = !fireworksEnabled },
                            )
                        }
                        1 -> {
                            HudChipButton(
                                text = if (filmDarkroom) "暗房" else "相纸",
                                fg = hudFg,
                                active = false,
                                onClick = { filmDarkroom = !filmDarkroom },
                            )
                            HudChipButton(
                                text = if (filmAutoAdvance) "轮播 开" else "轮播 关",
                                fg = hudFg,
                                active = filmAutoAdvance,
                                onClick = { filmAutoAdvance = !filmAutoAdvance },
                            )
                            IconButton(
                                onClick = { picker.launch(arrayOf("image/*")) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = s.illustration, tint = hudFg, modifier = Modifier.size(18.dp))
                            }
                            if (entries.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        val cur = entries[picture % entries.size]
                                        controller.updateCreative { it.copy(filmPhotos = it.filmPhotos - cur) }
                                        picture = 0
                                    },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = hudFg, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        3 -> {
                            HudChipButton(
                                text = "绘本 ${state.creative.moonWalked.size}/15",
                                fg = hudFg,
                                active = false,
                                onClick = { showChapters = true },
                            )
                        }
                        4 -> {
                            HudChipButton(
                                text = if (fireShowTranslation) "译文 开" else "译文 关",
                                fg = hudFg,
                                active = fireShowTranslation,
                                onClick = { fireShowTranslation = !fireShowTranslation },
                            )
                        }
                    }
                }
            }
        }

        // 3. 底部悬浮极简播控条
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, hudBg),
                        ),
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // 可拖拽/点击跳转的进度条 + 当前/总时长显示
                var isSeeking by remember { mutableStateOf(false) }
                var seekDraft by remember { mutableFloatStateOf(progress) }
                val displayProgress = if (isSeeking) seekDraft else progress
                val shownPosMs = if (isSeeking && state.durationMs > 0) (seekDraft * state.durationMs).toLong() else state.positionMs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = LyricsParser.formatTimestamp(shownPosMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = hudFg.copy(alpha = 0.78f),
                    )
                    com.yorushika.player.ui.components.YorushikaSeekSlider(
                        value = displayProgress,
                        onValueChange = { value ->
                            isSeeking = true
                            seekDraft = value.coerceIn(0f, 1f)
                        },
                        onValueChangeFinished = {
                            if (state.durationMs > 0) {
                                controller.seekTo((seekDraft * state.durationMs).toLong())
                            }
                            isSeeking = false
                        },
                        valueRange = 0f..1f,
                        thumbPreset = com.yorushika.player.core.SeekThumbPreset.DEFAULT_DOT,
                        playedColorHex = "",
                        remainingColorHex = "",
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp),
                    )
                    Text(
                        text = LyricsParser.formatTimestamp(state.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = hudFg.copy(alpha = 0.78f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentTrack?.title.orEmpty().ifBlank { "Yorushika Player" },
                            style = MaterialTheme.typography.titleSmall,
                            color = hudFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.currentTrack?.artist.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = hudFg.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (scene == 1 && entries.size > 1) {
                            IconButton(
                                onClick = { picture = (picture - 1 + entries.size) % entries.size },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = hudFg)
                            }
                            Text(
                                "${(picture % entries.size) + 1}/${entries.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = hudFg.copy(alpha = 0.8f),
                            )
                            IconButton(
                                onClick = { picture = (picture + 1) % entries.size },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = hudFg)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        IconButton(
                            onClick = { controller.togglePlayPause() },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) strings.pause else strings.play,
                                tint = hudFg,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudChipButton(
    text: String,
    fg: Color,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.9f) else fg.copy(alpha = 0.14f),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.onPrimary else fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

// 对齐 PC 端 window-train-scenery.ts 的 5 套离线烘焙 660~760 粒子烟花精灵图册配置
private data class HanabiSpriteMeta(
    val assetPath: String,
    val glowColor: Color,
    val durationSec: Float,
)

private val HANABI_SPRITES = listOf(
    HanabiSpriteMeta("hanabi/hanabi-kamuro.webp", Color(0xFFFFCC60), 2.75f),
    HanabiSpriteMeta("hanabi/hanabi-sakura.webp", Color(0xFFFF6C92), 2.55f),
    HanabiSpriteMeta("hanabi/hanabi-cyan.webp", Color(0xFF48D4FF), 2.55f),
    HanabiSpriteMeta("hanabi/hanabi-rainbow.webp", Color(0xFFFFA2CC), 2.65f),
    HanabiSpriteMeta("hanabi/hanabi-emerald.webp", Color(0xFF5CECA4), 2.55f),
)

private const val HANABI_COLS = 8
private const val HANABI_FRAMES = 48
private const val HANABI_CELL = 128

private data class HanabiShot(
    val nx: Float,
    val ny: Float,
    val spriteIdx: Int,
    val ageSec: Float,
    val scale: Float,
)

private data class TrainAssets(
    val sprites: List<ImageBitmap>,
    val cloudFar: ImageBitmap?,
    val cloudNear: ImageBitmap?,
)

/** 场景 0：深夜电车（复用 PC 端 5 套离线烘焙烟花精灵图册 + 双层体积云 + 海面色温倒影） */
@Composable
private fun TrainSceneContent(
    phase: Float,
    bursts: Int,
    fireworksEnabled: Boolean,
    linkedMvUri: String?,
    state: PlayerUiState,
    activeLine: String,
    activeTranslation: String,
    progress: Float,
) {
    val context = LocalContext.current
    val targetFps = com.yorushika.player.ui.theme.LocalTargetFps.current
    var assets by remember { mutableStateOf<TrainAssets?>(null) }
    var shots by remember { mutableStateOf<List<HanabiShot>>(emptyList()) }
    var autoShot by remember { mutableIntStateOf(0) }

    // 异步一次性解码 PC 端 5 套烟花图册与 2 层体积云（禁用自动密度缩放，确保 128×128 切片坐标精准）
    LaunchedEffect(Unit) {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val opts = android.graphics.BitmapFactory.Options().apply { inScaled = false }
            fun loadAsset(path: String): ImageBitmap? = runCatching {
                context.assets.open(path).use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
            TrainAssets(
                sprites = HANABI_SPRITES.mapNotNull { loadAsset(it.assetPath) },
                cloudFar = loadAsset("hanabi/night-clouds-far.webp"),
                cloudNear = loadAsset("hanabi/night-clouds-near.webp"),
            )
        }
        assets = loaded
    }

    // 开关开启时自动循环在窗外夜空随机绽放烟花
    LaunchedEffect(fireworksEnabled, assets != null) {
        if (!fireworksEnabled || assets == null) return@LaunchedEffect
        val rng = java.util.Random()
        while (true) {
            autoShot++
            delay(1_450L + rng.nextInt(950).toLong())
        }
    }

    // 手动点击或定时器触发时追加一朵高清精灵图册烟花（定位在三扇车窗黄金视野中段，避免被上窗框裁切）
    LaunchedEffect(bursts, autoShot) {
        if (bursts <= 0 && autoShot <= 0) return@LaunchedEffect
        val curAssets = assets ?: return@LaunchedEffect
        if (curAssets.sprites.isEmpty()) return@LaunchedEffect
        val rng = java.util.Random()
        val shot = HanabiShot(
            nx = 0.20f + rng.nextFloat() * 0.60f,
            ny = 0.29f + rng.nextFloat() * 0.14f,
            spriteIdx = rng.nextInt(curAssets.sprites.size),
            ageSec = 0f,
            scale = 0.85f + rng.nextFloat() * 0.35f,
        )
        shots = (shots + shot).takeLast(7)
    }

    // 按用户选定的 45/60/120fps 档位推进图册动画（120fps 零节流跑满）
    LaunchedEffect(shots.isNotEmpty(), targetFps) {
        if (shots.isEmpty()) return@LaunchedEffect
        val minFrameNs = if (targetFps >= 120) 0L else (1_000_000_000L / targetFps)
        var lastNs = 0L
        while (shots.isNotEmpty()) {
            androidx.compose.runtime.withFrameNanos { nowNs ->
                if (lastNs != 0L && nowNs - lastNs < minFrameNs) return@withFrameNanos
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                shots = shots.mapNotNull { s ->
                    val next = s.ageSec + dt
                    val dur = HANABI_SPRITES[s.spriteIdx % HANABI_SPRITES.size].durationSec
                    if (next >= dur) null else s.copy(ageSec = next)
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // 窗外通透蓝调夏夜海面 + PC 同款双层体积云 + 高清精灵图册烟花 + 海面倒影
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.62f

            // 1. 深邃蓝调时刻夜空渐变 + 地平线柔和暮光带
            drawRect(
                Brush.verticalGradient(
                    0.0f to Color(0xFF06101E),
                    0.36f to Color(0xFF0F233D),
                    0.56f to Color(0xFF1E3C5C),
                    0.62f to Color(0xFF2B4F6D),
                    0.621f to Color(0xFF0A1A2D),
                    1.0f to Color(0xFF040A12),
                ),
            )

            // 2. 稀疏微闪星辰
            for (s in 0..36) {
                val sx = ((s * 73 + 17) % 101) / 101f * w
                val sy = ((s * 41 + 9) % 48) / 100f * h
                val twinkle = 0.25f + 0.55f * (0.5f + 0.5f * sin(phase * 2 * PI + s * 0.9).toFloat())
                drawCircle(
                    color = Color(0xFFDCEBFF).copy(alpha = twinkle * 0.72f),
                    radius = if (s % 6 == 0) 1.8f else 1.0f,
                    center = Offset(sx, sy),
                )
            }

            // 3. 复用 PC 双层无缝横向滚动体积云（远景 + 近景）
            val loaded = assets
            if (loaded?.cloudFar != null) {
                val cf = loaded.cloudFar
                val ch = (h * 0.24f).toInt().coerceAtLeast(1)
                val cw = (ch * cf.width.toFloat() / cf.height.toFloat()).toInt().coerceAtLeast(1)
                val scrollX = ((phase * 0.5f) % 1f) * cw
                val y = (horizonY - ch * 0.86f).toInt()
                var x = -scrollX.toInt()
                while (x < w) {
                    drawImage(
                        image = cf,
                        dstOffset = IntOffset(x, y),
                        dstSize = IntSize(cw, ch),
                        alpha = 0.68f,
                    )
                    x += cw
                }
            }
            if (loaded?.cloudNear != null) {
                val cn = loaded.cloudNear
                val ch = (h * 0.20f).toInt().coerceAtLeast(1)
                val cw = (ch * cn.width.toFloat() / cn.height.toFloat()).toInt().coerceAtLeast(1)
                val scrollX = ((phase * 0.95f) % 1f) * cw
                val y = (horizonY - ch * 0.76f).toInt()
                var x = -scrollX.toInt()
                while (x < w) {
                    drawImage(
                        image = cn,
                        dstOffset = IntOffset(x, y),
                        dstSize = IntSize(cw, ch),
                        alpha = 0.74f,
                    )
                    x += cw
                }
            }

            // 4. 海平线极细微光 + 细腻水波纹
            drawLine(
                color = Color(0xFF8AB4D6).copy(alpha = 0.22f),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 1f,
            )
            for (i in 0..22) {
                val ry = horizonY + h * (0.025f + (i % 7) * 0.045f)
                val rx = (((i * 0.13f - phase * (0.28f + (i % 3) * 0.08f)) % 1f) + 1f) % 1f * w
                val rw = w * (0.04f + (i % 4) * 0.025f)
                drawLine(
                    color = Color(0xFF7CA7C9).copy(alpha = (0.12f - (i % 7) * 0.012f).coerceAtLeast(0.03f)),
                    start = Offset(rx, ry),
                    end = Offset(rx + rw, ry),
                    strokeWidth = 1.2f,
                )
            }

            // 5. PC 同款 48 帧离线烘焙烟花精灵图册（BlendMode.Plus 加法混合 + 天际微光 + 海面倒影）
            if (loaded != null && loaded.sprites.isNotEmpty()) {
                for (shot in shots) {
                    val meta = HANABI_SPRITES[shot.spriteIdx % HANABI_SPRITES.size]
                    val sprite = loaded.sprites[shot.spriteIdx % loaded.sprites.size]
                    val norm = (shot.ageSec / meta.durationSec).coerceIn(0f, 0.999f)
                    val frameIdx = (norm * HANABI_FRAMES).toInt().coerceIn(0, HANABI_FRAMES - 1)
                    val col = frameIdx % HANABI_COLS
                    val row = frameIdx / HANABI_COLS

                    val drawSize = (h * 0.36f * shot.scale).toInt().coerceAtLeast(64)
                    val cx = shot.nx * w
                    val cy = shot.ny * h
                    val dstX = (cx - drawSize * 0.5f).toInt()
                    val dstY = (cy - drawSize * 0.42f).toInt()

                    // 柔和天际爆裂光晕
                    val glowAlpha = ((1f - norm) * 0.26f).coerceIn(0f, 0.26f)
                    if (glowAlpha > 0.01f) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(meta.glowColor.copy(alpha = glowAlpha), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = drawSize * 0.72f,
                            ),
                            radius = drawSize * 0.72f,
                            center = Offset(cx, cy),
                        )
                    }

                    // 主烟花（加法混合自动消除黑底，双层柔和叠加提升星芒亮度与通透度）
                    val frameAlpha = (1f - (norm - 0.76f).coerceAtLeast(0f) / 0.24f).coerceIn(0f, 1f)
                    drawImage(
                        image = sprite,
                        srcOffset = IntOffset(col * HANABI_CELL, row * HANABI_CELL),
                        srcSize = IntSize(HANABI_CELL, HANABI_CELL),
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(drawSize, drawSize),
                        alpha = frameAlpha,
                        blendMode = BlendMode.Plus,
                    )
                    drawImage(
                        image = sprite,
                        srcOffset = IntOffset(col * HANABI_CELL, row * HANABI_CELL),
                        srcSize = IntSize(HANABI_CELL, HANABI_CELL),
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(drawSize, drawSize),
                        alpha = frameAlpha * 0.55f,
                        blendMode = BlendMode.Plus,
                    )

                    // 海面对应位置柔和色温倒影
                    val reflY = horizonY + (horizonY - cy) * 0.36f
                    if (reflY < h * 0.98f) {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(meta.glowColor.copy(alpha = glowAlpha * 0.45f), Color.Transparent),
                                center = Offset(cx, reflY),
                                radius = drawSize * 0.5f,
                            ),
                            radius = drawSize * 0.5f,
                            center = Offset(cx, reflY),
                        )
                    }
                }
            }

            // 《春泥棒》尾声落樱彩蛋
            if (CatalogData.sameSongTitle(state.currentTrack?.title.orEmpty(), "春泥棒") && progress > 0.78f) {
                for (j in 0..28) {
                    val sx = ((j * 0.17f + phase * 0.35f) % 1f) * w
                    val sy = ((j * 0.13f + phase) % 1f) * h
                    drawOval(Color(0xFFF4C2CC).copy(alpha = 0.72f), Offset(sx, sy), Size(11f, 6f))
                }
            }
        }
        if (linkedMvUri != null) {
            TrainWindowVideo(linkedMvUri, state, Modifier.fillMaxSize())
        }
        // 车厢行驶动态：对齐 PC 端铁轨微颠簸 + 接缝顿挫 + 吊环惯性摆动 + 掠过路灯光影 + 烟花漫反射映光
        val trainMotion = rememberInfiniteTransition(label = "train_ride_motion")
        val ridePhase by trainMotion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4_800, easing = LinearEasing)),
            label = "train_ride_phase",
        )
        val railJolt = run {
            // 周期性双节铁轨接缝“咚-咚”微震脉冲
            val p = (ridePhase * 2f) % 1f
            if (p < 0.06f) sin(p / 0.06f * PI).toFloat() * 1.4f
            else if (p in 0.10f..0.16f) sin((p - 0.10f) / 0.06f * PI).toFloat() * 0.9f
            else 0f
        }
        val carShiftY = (sin(ridePhase * 6.0 * PI).toFloat() * 1.2f) + railJolt
        val carShiftX = cos(ridePhase * 4.0 * PI).toFloat() * 0.9f
        val carTilt = sin(ridePhase * 2.0 * PI).toFloat() * 0.16f
        val gripSway = sin((ridePhase * 4.0 + 0.25) * PI).toFloat() * 1.6f + railJolt * 0.45f

        // 车厢主体（稍微放大 1.03 倍，避免晃动时边缘露出黑边）
        Image(
            painter = painterResource(R.drawable.scene_train),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.03f
                    scaleY = 1.03f
                    translationX = carShiftX.dp.toPx()
                    translationY = carShiftY.dp.toPx()
                    rotationZ = carTilt
                },
        )
        // 掠过车厢的微弱暖黄路灯光影（增强夜行电车速度感）
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sweepX = (((ridePhase * 2.0f) % 1.4f) - 0.2f) * size.width
            drawRect(
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFFD89B).copy(alpha = 0.045f), Color.Transparent),
                    startX = sweepX - size.width * 0.14f,
                    endX = sweepX + size.width * 0.14f,
                ),
            )
            // 随最新绽放烟花同步泛起的车厢内部漫反射氛围映光
            val newest = shots.lastOrNull()
            if (newest != null) {
                val meta = HANABI_SPRITES[newest.spriteIdx % HANABI_SPRITES.size]
                val norm = (newest.ageSec / meta.durationSec).coerceIn(0f, 1f)
                val glowA = ((1f - norm) * 0.08f).coerceIn(0f, 0.08f)
                if (glowA > 0.005f) {
                    drawRect(
                        Brush.verticalGradient(
                            colors = listOf(meta.glowColor.copy(alpha = glowA), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.72f,
                        ),
                    )
                }
            }
        }
        // 顶部拉环（以顶部挂杆为轴心产生柔和惯性摆动）
        Image(
            painter = painterResource(R.drawable.scene_train_grips),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    scaleX = 1.03f
                    scaleY = 1.03f
                    translationX = (carShiftX * 1.15f).dp.toPx()
                    translationY = (carShiftY * 0.9f).dp.toPx()
                    rotationZ = gripSway * 0.45f
                },
        )
        // 底部居中悬浮歌词
        if (activeLine.isNotBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp, start = 48.dp, end = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = activeLine,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                if (activeTranslation.isNotBlank()) {
                    Text(
                        text = activeTranslation,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 场景 1：胶片放映机（精确复刻 PC 端 film-projector-scene.ts 与 theme.css）
 * - 居中摄影画册构图：上方 4:3 无齿孔片门 + 下方宽留白居中细明朝体歌词
 * - 3 步离散阶梯片门微颤（260ms 周期，±0.35dp，无连续晃动与旋转）
 * - 2 步离散灯泡微呼吸（220ms 周期，opacity 0.965~1.0）
 * - 暗房漂浮微尘 + 15fps 偶发竖向划痕 + 1 帧尘点 + 暗角
 */
@Composable
private fun FilmProjectorSceneContent(
    phase: Float,
    motion: Boolean,
    darkroom: Boolean,
    entries: List<String>,
    currentIndex: Int,
    activeLine: String,
    activeTranslation: String,
    trackTitle: String,
) {
    val bg = if (darkroom) Color(0xFF121010) else Color(0xFFF2ECE2)
    val ink = if (darkroom) Color(0xFFEBE2D4) else Color(0xFF231C17)
    val subInk = if (darkroom) Color(0xFFEBE2D4).copy(alpha = 0.72f) else Color(0xFF42362C).copy(alpha = 0.76f)
    val faintInk = if (darkroom) Color(0xFFD8C6AC).copy(alpha = 0.44f) else Color(0xFF6E6054).copy(alpha = 0.56f)

    // 精确复刻 PC CSS：filmGateJitter .26s steps(3) infinite（phase 周期 18000ms）
    var gateStep by remember { mutableIntStateOf(0) }
    var lampStep by remember { mutableIntStateOf(0) }
    var fxTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(motion) {
        if (!motion) return@LaunchedEffect
        var elapsed = 0L
        while (true) {
            delay(66L) // ~15fps 物理胶片帧率
            elapsed += 66L
            fxTick++
            gateStep = ((elapsed / 87L) % 3L).toInt()
            lampStep = ((elapsed / 110L) % 2L).toInt()
        }
    }

    val gateOffsetX = if (!motion) 0f else when (gateStep) { 1 -> 0.35f; 2 -> -0.25f; else -> 0f }
    val gateOffsetY = if (!motion) 0f else when (gateStep) { 1 -> -0.25f; 2 -> 0.3f; else -> 0f }
    val lampAlpha = if (!motion) 1f else if (lampStep == 0) 0.965f else 1f

    Box(
        Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // 1. 外围暗房极轻漂浮微尘（对齐 PC film-dust-canvas）
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dustAlphaScale = if (darkroom) 0.72f else 0.28f
            val dustColor = if (darkroom) Color(0xFFFFECCA) else Color(0xFF4A3D32)
            for (i in 0 until 18) {
                val seed = i * 1.37f
                val dx = (((i * 0.173f) + sin(phase * 2 * PI + seed).toFloat() * 0.04f) % 1f + 1f) % 1f * w
                val dy = (((i * 0.291f) - phase * (0.35f + (i % 4) * 0.1f)) % 1f + 1f) % 1f * h
                val r = 0.8f + (i % 3) * 0.55f
                val a = (0.12f + (i % 5) * 0.04f) * dustAlphaScale
                drawCircle(dustColor.copy(alpha = a), radius = r, center = Offset(dx, dy))
            }
        }

        // 2. 居中摄影画册式主舞台
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // 4:3 Super 8 片门（3 步阶梯微颤 + 灯泡呼吸 + 暗角 + 15fps 划痕/尘点）
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxHeight(0.72f)
                    .aspectRatio(4f / 3f)
                    .graphicsLayer {
                        translationX = gateOffsetX.dp.toPx()
                        translationY = gateOffsetY.dp.toPx()
                        shadowElevation = 24.dp.toPx()
                    }
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color(0xFF0A0909)),
                contentAlignment = Alignment.Center,
            ) {
                if (entries.isNotEmpty()) {
                    SquareCoverArtwork(
                        entries[currentIndex],
                        null,
                        null,
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = lampAlpha },
                        maxSizePx = 1024,
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .border(1.dp, Color(0xFFD8C39E).copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "8mm",
                                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                                color = Color(0xFFD8C39E).copy(alpha = 0.85f),
                            )
                        }
                        Text(
                            text = "胶片片门已就绪 · 点击右上角「+」装入回忆",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEBE2D4).copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // 片门暗角 + 15fps 偶发竖向细划痕与 1 帧尘点（对齐 PC film-s8-vignette + fxCanvas）
                Canvas(Modifier.fillMaxSize()) {
                    val fw = size.width
                    val fh = size.height
                    drawRect(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                            center = Offset(fw / 2f, fh / 2f),
                            radius = maxOf(fw, fh) * 0.68f,
                        ),
                    )
                    if (motion && entries.isNotEmpty()) {
                        // 偶发竖向细划痕
                        val sBucket = (fxTick * 37) % 100
                        if (sBucket < 22) {
                            val sx = (((fxTick * 73) % 84) + 8) / 100f * fw
                            val isDark = sBucket % 3 == 0
                            drawLine(
                                color = if (isDark) Color(0xFF120E0C).copy(alpha = 0.16f) else Color(0xFFFFF4DE).copy(alpha = 0.18f),
                                start = Offset(sx, 0f),
                                end = Offset(sx + ((fxTick % 5) - 2) * 0.8f, fh),
                                strokeWidth = 0.9f,
                            )
                        }
                        // 1 帧灰尘斑点
                        if ((fxTick * 29) % 100 < 18) {
                            val px = (((fxTick * 53) % 84) + 8) / 100f * fw
                            val py = (((fxTick * 91) % 84) + 8) / 100f * fh
                            drawCircle(
                                color = if (fxTick % 2 == 0) Color(0xFFFFF6E2).copy(alpha = 0.34f) else Color(0xFF0F0C0A).copy(alpha = 0.36f),
                                radius = 1.2f,
                                center = Offset(px, py),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 正下方居中横排细明朝体歌词（摄影展级留白）
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = activeLine.ifBlank { trackTitle },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        letterSpacing = 1.2.sp,
                        lineHeight = 26.sp,
                    ),
                    color = ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                if (activeTranslation.isNotBlank()) {
                    Text(
                        text = activeTranslation,
                        style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.6.sp),
                        color = subInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }

        // 左下角低存在感片号角标（避开底部进度条时间戳）
        Text(
            text = if (entries.isNotEmpty()) "SUPER 8 · %02d / %02d".format(currentIndex + 1, entries.size) else "SUPER 8 · 00 / 00",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
            color = faintInk,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 92.dp),
        )
    }
}

/**
 * 场景 2：原稿墨流（纯原生 Compose 60fps 精雕复刻 PC 端 inkflow-scene.ts）
 * 包含：暖宣纸与方格稿纸、右侧大号竖排歌名、底部微垂细电线、从右向左 5 列自然错落竖排、
 * 逐字落笔缩放、焦点意象字水彩墨团晕染与墨滴、点击诗句跳播、以及歌曲尾声大字落款。
 */
@Composable
private fun InkflowSceneContent(
    phase: Float,
    motion: Boolean,
    lyrics: LyricsData?,
    activeIdx: Int,
    positionMs: Long,
    durationMs: Long,
    trackTitle: String,
    artist: String,
    onSeekTo: (Long) -> Unit,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val inkColor = MaterialTheme.colorScheme.onBackground
    val accentColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.outline

    val lines = lyrics?.lines.orEmpty()
    val hasTimedLyrics = lines.any { it.timeMs != null }
    val cleanTitle = remember(trackTitle) {
        trackTitle
            .substringAfter(" - ", trackTitle)
            .substringBefore(" (")
            .substringBefore("（")
            .trim()
            .ifBlank { "Yorushika" }
    }

    val currentLine = if (activeIdx >= 0) lines.getOrNull(activeIdx) else null
    val nextLine = if (activeIdx >= 0) lines.getOrNull(activeIdx + 1) else null
    val adjPos = positionMs - (lyrics?.offsetMs ?: 0L)

    // 计算当前句 0..1 落笔进度
    val charProgress = remember(currentLine, nextLine, adjPos) {
        val start = currentLine?.timeMs
        if (start == null) 1f
        else {
            val end = nextLine?.timeMs ?: (start + 4200L)
            val span = (end - start).coerceIn(1100L, 6500L).toFloat()
            ((adjPos - start) / (span * 0.85f)).coerceIn(0f, 1f)
        }
    }

    // 尾声结算判定：唱完最后一句且超过 4.5 秒，或播放进度 >= 97%
    val lastTimeMs = lines.lastOrNull { it.timeMs != null }?.timeMs
    val isFinale = hasTimedLyrics && (
        (durationMs > 0 && positionMs >= (durationMs * 0.965f).toLong()) ||
            (lastTimeMs != null && activeIdx == lines.lastIndex && adjPos - lastTimeMs > 4600L)
        )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        val drift = if (motion) sin(phase * 2 * PI).toFloat() else 0f
        val drift2 = if (motion) cos(phase * 2 * PI).toFloat() else 0f
        val hasFocal = currentLine?.text?.any { it in INK_FOCAL_KANJI } == true
        val bloomScale = if (hasFocal) (0.96f + 0.34f * charProgress) else (0.88f + 0.10f * drift)
        val bloomAlpha = if (hasFocal) (0.20f + 0.16f * charProgress) else 0.14f

        // 0. 宣纸纤维纹理底图（平铺叠加，告别死板纯色）
        Image(
            painter = painterResource(R.drawable.inkflow_paper_tile),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize(),
        )

        // 0.5 不规则毛边水彩墨团贴图（主色 + 淡墨双层呼吸叠印，替代生硬正圆渐变）
        Image(
            painter = painterResource(R.drawable.inkflow_wash_blot),
            contentDescription = null,
            colorFilter = ColorFilter.tint(accentColor),
            alpha = bloomAlpha,
            modifier = Modifier
                .align(Alignment.Center)
                .size(460.dp)
                .graphicsLayer {
                    translationX = size.width * 0.22f
                    translationY = -size.height * 0.12f + drift * 18f
                    scaleX = bloomScale
                    scaleY = bloomScale * 0.94f
                    rotationZ = drift * 6f
                },
        )
        Image(
            painter = painterResource(R.drawable.inkflow_wash_blot),
            contentDescription = null,
            colorFilter = ColorFilter.tint(inkColor),
            alpha = 0.08f,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .size(380.dp)
                .graphicsLayer {
                    translationX = -size.width * 0.10f
                    translationY = size.height * 0.12f + drift2 * 14f
                    scaleX = 0.92f + 0.06f * drift2
                    scaleY = 0.96f - 0.04f * drift
                    rotationZ = 128f + drift2 * 5f
                },
        )

        // 1. 宣纸边缘暗角 + 极淡竖向原稿栏线 + 重力墨滴 + 底部微垂细电线
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 轻微宣纸暗角
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                    center = Offset(w * 0.48f, h * 0.46f),
                    radius = maxOf(w, h) * 0.65f,
                ),
            )

            // 极淡竖向原稿栏线
            val colStep = w / 16f
            for (i in 1..15) {
                drawLine(
                    color = lineColor.copy(alpha = 0.18f),
                    start = Offset(i * colStep, 0f),
                    end = Offset(i * colStep, h),
                    strokeWidth = 0.8f,
                )
            }

            // 极细下坠重力墨滴
            if (hasFocal && motion) {
                val dropX = w * 0.635f
                val dropY = h * (0.28f + 0.45f * charProgress)
                drawOval(
                    color = accentColor.copy(alpha = (0.32f * (1f - charProgress)).coerceIn(0f, 0.32f)),
                    topLeft = Offset(dropX, dropY),
                    size = Size(5f, 12f),
                )
            }

            // 对齐 PC 端底部微垂细电线（inkflow-wire）
            val wirePath = Path().apply {
                moveTo(0f, h * 0.87f)
                quadraticTo(w * 0.5f, h * 0.91f, w, h * 0.86f)
            }
            drawPath(
                path = wirePath,
                color = inkColor.copy(alpha = 0.14f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.1f),
            )
        }

        // 2. 右侧定海神针大号竖排歌名（对齐 PC 端 .inkflow-title-pillar）
        Text(
            text = cleanTitle.take(12).toCharArray().joinToString("\n"),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = inkColor.copy(alpha = if (isFinale) 0f else 0.72f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp, end = 28.dp),
        )

        // 3. 主画幅：从右向左最多 5 列自然错落竖排（尾声时柔和退远）
        if (!hasTimedLyrics) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = inkColor.copy(alpha = 0.88f),
                )
                Text(
                    text = "当前曲目暂无带时间轴的歌词，无法展开原稿落笔。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = inkColor.copy(alpha = 0.58f),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val end = (if (activeIdx >= 0) activeIdx else 0).coerceAtMost(lines.lastIndex)
            val start = (end - 4).coerceAtLeast(0)
            val visibleCols = lines.subList(start, end + 1)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 36.dp, end = 88.dp, top = 56.dp, bottom = 74.dp)
                    .graphicsLayer {
                        alpha = if (isFinale) 0.14f else 1f
                        val sc = if (isFinale) 0.96f else 1f
                        scaleX = sc
                        scaleY = sc
                    },
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top,
            ) {
                // 从右向左排列：最新一句列在最右侧
                visibleCols.reversed().forEachIndexed { colIdx, lyricLine ->
                    val isCurrent = colIdx == 0
                    val stagger = INK_STAGGER_OFFSETS[colIdx % INK_STAGGER_OFFSETS.size]
                    val chars = lyricLine.text.take(15).toList()
                    val exactReveal = if (isCurrent) chars.size * charProgress else chars.size.toFloat()

                    Column(
                        modifier = Modifier
                            .padding(top = stagger)
                            .clickable(enabled = lyricLine.timeMs != null) {
                                lyricLine.timeMs?.let { onSeekTo(it) }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        chars.forEachIndexed { cIdx, ch ->
                            val isFocal = isCurrent && ch in INK_FOCAL_KANJI
                            val revealDelta = (exactReveal - cIdx).coerceIn(0f, 1f)
                            val shown = revealDelta > 0.05f
                            val charAlpha = when {
                                !isCurrent -> (0.58f - colIdx * 0.10f).coerceAtLeast(0.18f)
                                else -> 0.07f + 0.89f * revealDelta
                            }
                            val charScale = if (isCurrent && shown) 1.16f - 0.16f * revealDelta else 1f

                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 34.dp else 24.dp)
                                    .border(
                                        width = 0.5.dp,
                                        color = lineColor.copy(alpha = if (isCurrent) 0.30f else 0.12f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                // 焦点意象字背后的微型水彩墨印
                                if (isFocal && shown) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.22f * revealDelta)),
                                    )
                                }
                                Text(
                                    text = ch.toString(),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = when {
                                            isFocal && shown -> 24.sp
                                            isCurrent -> 20.sp
                                            else -> 14.5.sp
                                        },
                                        fontWeight = if (isCurrent && (shown || isFocal)) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = (if (isFocal && shown) accentColor else inkColor).copy(alpha = charAlpha),
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = charScale
                                        scaleY = charScale
                                    },
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // 尾声大字落款（对齐 PC 端 .inkflow-finale）
            AnimatedVisibility(
                visible = isFinale,
                enter = fadeIn(tween(600)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = cleanTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            letterSpacing = 6.sp,
                        ),
                        color = inkColor,
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(1.dp)
                            .background(accentColor.copy(alpha = 0.6f)),
                    )
                    Text(
                        text = "${artist.ifBlank { "ヨルシカ" }}  ·  FIN",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                        color = inkColor.copy(alpha = 0.7f),
                    )
                }
            }
        }
    }
}

// 对齐 PC 端 tsuki-scene.ts 的 7 种童话世界与意图提示
private data class TsukiWorldMeta(val kind: String, val hint: String)

private fun resolveTsukiWorld(rawTitle: String): TsukiWorldMeta {
    val clean = rawTitle.substringAfter(" - ", rawTitle).substringBefore(" (").substringBefore("（").trim()
    return when {
        Regex("カエルのはなし|花の咲いたカエル|青蛙的故事").containsMatchIn(clean) ->
            TsukiWorldMeta("kaeru", "初回限定绘本 · 『花の咲いたカエル（帰る）』")
        Regex("花|桜|春|桃|茜").containsMatchIn(clean) && !Regex("落陽|夕").containsMatchIn(clean) ->
            TsukiWorldMeta("petals", "窗内：春风落瓣与月面流云")
        Regex("雪|冬|氷|白").containsMatchIn(clean) ->
            TsukiWorldMeta("snow", "窗内：静雪与清冷暮空")
        Regex("夕|落陽|茜|黄昏").containsMatchIn(clean) ->
            TsukiWorldMeta("sunset", "窗内：暮色余晖与流云")
        Regex("雨|海|水|湖|川|涙").containsMatchIn(clean) ->
            TsukiWorldMeta("kaeru", "窗内：水面微光涟漪")
        Regex("夜|星|群青|藍|弦").containsMatchIn(clean) ->
            TsukiWorldMeta("cello", "窗内：群青星夜与琴弦微颤")
        Regex("月|空|雲|風").containsMatchIn(clean) ->
            TsukiWorldMeta("moonsea", "窗内：月海流云")
        else ->
            TsukiWorldMeta("clouds", "窗内：原版月面流云")
    }
}

/** 竖排手写歌词列（1:1 复刻 PC tsuki-scene.ts renderHandwrittenColumn 确定性微偏摆呼吸感）。 */
@Composable
private fun TsukiHandwrittenColumn(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    maxChars: Int = 18,
) {
    val chars = remember(text, maxChars) {
        text.trim().take(maxChars).map { ch ->
            when (ch) {
                'ー', '-', '—' -> '丨'
                '（', '(' -> '︵'
                '）', ')' -> '︶'
                '「' -> '﹁'
                '」' -> '﹂'
                else -> ch
            }
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        chars.forEachIndexed { idx, ch ->
            val seed = ch.code * 17 + idx * 31
            val dx = ((seed % 7) - 3) * 0.52f
            val rot = (((seed shr 2) % 9) - 4) * 0.42f
            Text(
                text = ch.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = FontWeight.Normal,
                ),
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    translationX = dx.dp.toPx()
                    rotationZ = rot
                },
            )
        }
    }
}

/**
 * 场景 3：月步绘本（源码级 1:1 对齐 PC 版 `tsuki-scene.ts`）
 * - 官方 No.734 深群青 (#072C87) 与奶油月白 (#FEF3D5)
 * - 少女赤脚行走剪影作为 Offscreen 镂空窗，腿部/裙摆区域透出随曲目切换的 7 种流动童话世界
 * - PC 官方手写签名图 scene_moon_nbuna + 世界提示 + 绘本足迹
 * - 确定性微偏摆竖排手写歌词列（当前句高亮、前后句退淡、左侧中文翻译）
 * - 最右侧极细竖线与《月を歩いている》竖排题字
 */
@Composable
private fun TsukiSceneContent(
    phase: Float,
    motion: Boolean,
    lyrics: LyricsData?,
    activeIdx: Int,
    walkedCount: Int,
    activeLine: String,
    activeTranslation: String,
    trackTitle: String,
) {
    val lines = lyrics?.lines.orEmpty()
    val prevLine = if (activeIdx > 0) lines.getOrNull(activeIdx - 1)?.text.orEmpty() else ""
    val nextLine = if (activeIdx >= 0 && activeIdx < lines.lastIndex) lines.getOrNull(activeIdx + 1)?.text.orEmpty() else ""
    val currentDisplay = activeLine.ifBlank { trackTitle }

    val bgDeepBlue = Color(0xFF072C87)
    val cream = Color(0xFFFEF3D5)
    // 独立的轻量流动相位（6s 一周期），确保镂空窗内流云/花瓣/白雪/涟漪肉眼可见地连续流动
    val worldPhase = if (motion) {
        val t = rememberInfiniteTransition(label = "tsuki_world_motion")
        val v by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6_000, easing = LinearEasing)),
            label = "tsuki_world_phase",
        )
        v
    } else 0.35f
    val girlDriftY = if (motion) sin(worldPhase * 2 * PI).toFloat() * 4.5f else 0f
    val world = remember(trackTitle) { resolveTsukiWorld(trackTitle) }
    val cleanTitle = remember(trackTitle) {
        trackTitle.substringAfter(" - ", trackTitle).substringBefore(" (").substringBefore("（").trim()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(bgDeepBlue),
    ) {
        // 1. 左侧：官方少女剪影 + 离屏镂空窗内连续流动童话世界（SrcAtop 直接染在剪影腿部/裙摆内部）
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 108.dp, top = 8.dp)
                .fillMaxHeight(0.76f)
                .graphicsLayer {
                    translationY = girlDriftY
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    val h = size.height
                    // 仅在剪影下半身（腿部与裙摆）叠加连续流动的童话世界纹样
                    val windowTop = h * 0.62f
                    val winH = h - windowTop
                    when (world.kind) {
                        "petals" -> {
                            for (i in 0..16) {
                                val px = ((i * 37f + worldPhase * w * 1.6f) % (w + 40f)) - 20f
                                val py = windowTop + ((i * 23f + worldPhase * winH * 1.8f) % (winH + 20f))
                                drawOval(Color(0xFFF5B6C8).copy(alpha = 0.68f), Offset(px, py), Size(16f, 8f), blendMode = BlendMode.SrcAtop)
                            }
                        }
                        "snow" -> {
                            for (i in 0..22) {
                                val px = (((i * 29f + sin(worldPhase * 2 * PI + i).toFloat() * 18f) % w) + w) % w
                                val py = windowTop + ((i * 19f + worldPhase * winH * 2.0f) % winH)
                                drawCircle(Color(0xFFEAF4FF).copy(alpha = 0.72f), if (i % 3 == 0) 5f else 3f, Offset(px, py), blendMode = BlendMode.SrcAtop)
                            }
                        }
                        "sunset" -> {
                            val glowShift = sin(worldPhase * 2 * PI).toFloat() * winH * 0.14f
                            drawRect(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFE69F7C).copy(alpha = 0.0f), Color(0xFFD97D64).copy(alpha = 0.56f), Color(0xFF8C4A68).copy(alpha = 0.66f)),
                                    startY = windowTop + glowShift,
                                    endY = h,
                                ),
                                topLeft = Offset(0f, windowTop),
                                size = Size(w, winH),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                        "cello" -> {
                            for (i in 0..3) {
                                val sx = w * (0.28f + i * 0.14f)
                                val wave = if (motion) sin(worldPhase * 12 * PI + i * 1.4).toFloat() * 5.5f else 0f
                                drawLine(
                                    Color(0xFF6B98EE).copy(alpha = 0.62f),
                                    Offset(sx + wave, windowTop),
                                    Offset(sx - wave, h),
                                    strokeWidth = 3f,
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        }
                        "kaeru" -> {
                            for (r in 0..3) {
                                val rp = (worldPhase + r * 0.25f) % 1f
                                val ry = windowTop + winH * (0.20f + rp * 0.72f)
                                val rw = w * (0.24f + rp * 0.62f)
                                drawOval(
                                    Color(0xFF5A8BE0).copy(alpha = (1f - rp) * 0.68f),
                                    Offset((w - rw) / 2f, ry),
                                    Size(rw, 11f),
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        }
                        else -> {
                            // 原版月面流云 / 月海：柔和双层云带从左向右连续无缝飘过少女双腿
                            for (row in 0..4) {
                                val ry = windowTop + row * (winH / 4.2f)
                                val bandH = winH * 0.13f
                                val speed = 1f + (row % 2) * 0.35f
                                val scroll = (worldPhase * w * speed) % w
                                for (copy in -1..1) {
                                    val baseX = scroll + copy * w
                                    val p = Path().apply {
                                        moveTo(baseX - 10f, ry + bandH)
                                        val steps = 8
                                        for (seg in 0..steps) {
                                            val frac = seg.toFloat() / steps
                                            val sx = baseX + frac * (w + 20f)
                                            val cy = ry + sin(frac * 2 * PI + row * 1.3 + worldPhase * 2 * PI).toFloat() * 8f
                                            lineTo(sx, cy)
                                        }
                                        lineTo(baseX + w + 10f, ry + bandH)
                                        close()
                                    }
                                    drawPath(
                                        path = p,
                                        color = Color(0xFF6B8FD1).copy(alpha = 0.56f),
                                        blendMode = BlendMode.SrcAtop,
                                    )
                                }
                            }
                        }
                    }
                },
        ) {
            Image(
                painterResource(R.drawable.scene_moon_girl),
                null,
                Modifier.fillMaxHeight(),
                contentScale = ContentScale.Fit,
            )
        }

        // 2. 左下角：PC 官方手写签名图 nbuna-sign.png + 歌名 + 窗内世界提示 + 绘本足迹
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 34.dp, bottom = 64.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Image(
                painterResource(R.drawable.scene_moon_nbuna),
                contentDescription = "n-buna",
                modifier = Modifier
                    .width(74.dp)
                    .height(34.dp)
                    .padding(bottom = 6.dp),
                contentScale = ContentScale.Fit,
                alpha = 0.90f,
            )
            if (cleanTitle.isNotBlank()) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = cream.copy(alpha = 0.84f),
                    maxLines = 1,
                )
            }
            Text(
                text = world.hint,
                style = MaterialTheme.typography.labelSmall,
                color = cream.copy(alpha = 0.52f),
                maxLines = 1,
            )
            Text(
                text = "绘本足迹 $walkedCount/15",
                style = MaterialTheme.typography.labelSmall,
                color = cream.copy(alpha = 0.64f),
            )
        }

        // 3. 右侧偏中：带确定性微偏摆的竖排手写歌词列（从右向左：下一句淡、当前句亮、翻译柔和）
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 148.dp, bottom = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.Top,
        ) {
            if (activeTranslation.isNotBlank()) {
                TsukiHandwrittenColumn(
                    text = activeTranslation,
                    color = cream.copy(alpha = 0.72f),
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxChars = 18,
                )
            }
            if (prevLine.isNotBlank()) {
                TsukiHandwrittenColumn(
                    text = prevLine,
                    color = cream.copy(alpha = 0.28f),
                    fontSize = 11.5.sp,
                    lineHeight = 14.5.sp,
                    maxChars = 16,
                )
            }
            if (currentDisplay.isNotBlank()) {
                TsukiHandwrittenColumn(
                    text = currentDisplay,
                    color = cream.copy(alpha = 0.96f),
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    maxChars = 16,
                )
            }
            if (nextLine.isNotBlank()) {
                TsukiHandwrittenColumn(
                    text = nextLine,
                    color = cream.copy(alpha = 0.30f),
                    fontSize = 11.5.sp,
                    lineHeight = 14.5.sp,
                    maxChars = 16,
                )
            }
        }

        // 4. 最右侧边缘：《月を歩いている》竖排手写题字 + 极细竖线
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painterResource(R.drawable.scene_moon_title),
                null,
                Modifier
                    .width(42.dp)
                    .height(172.dp),
                contentScale = ContentScale.Fit,
                alpha = 0.90f,
            )
            Box(
                modifier = Modifier
                    .width(0.6.dp)
                    .height(190.dp)
                    .background(cream.copy(alpha = 0.24f)),
            )
        }
    }
}

/** 场景 4：451°F 焚书（炭黑舞台 + 斜向激光光束 + 上升余烬火星 + 灼烧显影歌词） */
@Composable
private fun Fire451SceneContent(
    phase: Float,
    activeLine: String,
    activeTranslation: String,
) {
    Box(Modifier.fillMaxSize().background(Color(0xFF0E0809))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 底部暗红炭火辉光
            drawRect(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.55f to Color(0xFF3E1012).copy(alpha = 0.35f),
                    1.0f to Color(0xFF8C1F1D).copy(alpha = 0.55f),
                ),
            )
            // 舞台斜向激光光束
            for (i in 0..3) {
                val bx = w * (0.15f + i * 0.24f) + sin(phase * 2 * PI + i).toFloat() * w * 0.04f
                drawLine(
                    Brush.linearGradient(listOf(Color(0xFFFF5F4D).copy(alpha = 0.24f), Color.Transparent)),
                    Offset(bx, 0f),
                    Offset(bx + w * 0.14f, h),
                    strokeWidth = 36f,
                )
            }
            // 上升余烬火星粒子
            for (j in 0..36) {
                val px = ((j * 59 % 101) * w / 101f) + sin(phase * 4 * PI + j).toFloat() * 14f
                val py = h - (((phase * 1.4f + j * 0.07f) % 1f) * h)
                val r = if (j % 5 == 0) 3.2f else 1.8f
                val col = if (j % 3 == 0) Color(0xFFFFC978) else Color(0xFFFF6E4A)
                drawCircle(col.copy(alpha = (py / h).coerceIn(0.15f, 0.9f)), r, Offset(px, py))
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = activeLine,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color(0xFFFFD6A6),
                textAlign = TextAlign.Center,
                maxLines = 3,
            )
            if (activeTranslation.isNotBlank()) {
                Text(
                    text = activeTranslation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFEBA897).copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun TrainWindowVideo(uri: String, state: PlayerUiState, modifier: Modifier) {
    val context = LocalContext.current
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(player, state.positionMs, state.isPlaying) {
        if (kotlin.math.abs(player.currentPosition - state.positionMs) > 1000) player.seekTo(state.positionMs)
        player.playWhenReady = state.isPlaying
    }
    AndroidView(factory = { ctx -> android.view.TextureView(ctx).also { player.setVideoTextureView(it) } }, modifier = modifier)
}
