package com.yorushika.player.ui.screens

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.R
import com.yorushika.player.core.LyricsData
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 对齐 PC 端 inkflow-scene.ts 的自然错落纵坐标与高频意象字库
private val NATIVE_INK_STAGGER = listOf(0.dp, 28.dp, 12.dp, 36.dp, 18.dp)
private val NATIVE_INK_FOCAL = setOf(
    '花', '春', '風', '雲', '雨', '海', '夏', '夜', '月', '空', '星', '雪',
    '火', '心', '声', '夢', '恋', '嘘', '忘', '逃', '影', '光', '燈', '灯',
    '詩', '歌', '君', '僕', '青', '藍', '白', '黒', '涙', '傷', '命',
)

// 1:1 移植 PC 端 inkflow-wash.ts 的 4 套夜鹿代表作专属水墨色板
private val PALETTE_TOUSAKU = listOf(
    Color(0xFF8F0A2E), // 深绯红
    Color(0xFF33177A), // 深靛紫
    Color(0xFF1C33B8), // 深钴蓝
    Color(0xFF610D47), // 暗酒红紫
)
private val PALETTE_SAKURA = listOf(
    Color(0xFFBD5770), // 樱灰粉
    Color(0xFF7A5752), // 淡茶墨
    Color(0xFF47709E), // 浅花青
    Color(0xFFA36B7A), // 柔樱
)
private val PALETTE_BLUE = listOf(
    Color(0xFF1A42AD), // 深群青
    Color(0xFF2961D6), // 亮钴蓝
    Color(0xFF3D2E8F), // 靛紫墨
    Color(0xFF247ABD), // 花浅葱
)
private val PALETTE_MOON = listOf(
    Color(0xFF1A337A), // 月夜深靛
    Color(0xFF2E4D8F), // 灰青墨
    Color(0xFF7A5742), // 暖灯赭
    Color(0xFF475C8A), // 淡月蓝
)

private fun matchInkPalette(title: String, fallbackAccent: Color): List<Color> = when {
    Regex("盗作|思想犯|花人局|昼鳶|昼鸢").containsMatchIn(title) -> PALETTE_TOUSAKU
    Regex("春泥棒|桜|花|風を食む|晴る").containsMatchIn(title) -> PALETTE_SAKURA
    Regex("藍二乗|蓝二乘|ただ君に晴れ|ヒッチコック|言って|雲と幽霊|8/31|8I31|だから僕は音楽を辞めた").containsMatchIn(title) -> PALETTE_BLUE
    Regex("月|エルマ|エイミー|心に穴|靴の花火|アルジャーノン|斜陽|アポリア|幻燈|451|都落ち").containsMatchIn(title) -> PALETTE_MOON
    else -> listOf(fallbackAccent, PALETTE_BLUE[0], PALETTE_BLUE[2], PALETTE_BLUE[3])
}

// 轻量高速 AGSL 宣纸渗墨 + Coffee-Ring 干水痕着色器（2 层 FBM + 共享噪点场）
// 注意：所有声明的 uniform 必须在 main() 中实际使用，且 smoothstep 严格保持 edge0 < edge1，兼容真机 Mali/Adreno 驱动
private const val INKFLOW_AGSL_SHADER = """
uniform float2 uRes;
uniform float uTime;
uniform float uProgress;
uniform float uDark;
uniform float3 uColA;
uniform float3 uColB;

float hash21(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + float2(1.0, 0.0));
    float c = hash21(i + float2(0.0, 1.0));
    float d = hash21(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm2(float2 p) {
    return 0.62 * noise(p) + 0.38 * noise(p * 2.13 + float2(9.2, 5.7));
}

half4 main(float2 fragCoord) {
    float2 safeRes = max(uRes, float2(1.0, 1.0));
    float2 uv = fragCoord / safeRes;
    float aspect = safeRes.x / safeRes.y;
    float n = fbm2(float2(uv.x * aspect, uv.y) * 3.2 + float2(uTime * 0.04, -uTime * 0.025));
    float sway = sin(uTime * 0.25) * 0.028;
    float reach = 0.28 + 0.14 * uProgress;

    float2 d1 = uv - float2(0.70 + sway, 0.34 - sway * 0.5);
    d1.x *= aspect;
    float e1 = max(reach * (0.76 + 0.46 * n), 0.01);
    float dist1 = length(d1);
    float body1 = 1.0 - smoothstep(e1 * 0.30, e1, dist1);
    float ring1 = (1.0 - smoothstep(e1 * 0.88, e1 * 1.03, dist1)) * smoothstep(e1 * 0.68, e1 * 0.88, dist1);
    float a1 = (body1 * 0.60 + ring1 * 0.40) * mix(0.26, 0.36, uDark);

    float2 d2 = uv - float2(0.26 - sway * 0.7, 0.68 + sway * 0.4);
    d2.x *= aspect;
    float e2 = max(reach * 0.90 * (0.74 + 0.48 * n), 0.01);
    float dist2 = length(d2);
    float body2 = 1.0 - smoothstep(e2 * 0.30, e2, dist2);
    float ring2 = (1.0 - smoothstep(e2 * 0.88, e2 * 1.03, dist2)) * smoothstep(e2 * 0.68, e2 * 0.88, dist2);
    float a2 = (body2 * 0.58 + ring2 * 0.38) * mix(0.20, 0.30, uDark);

    float3 rgb = uColA * a1 + uColB * a2 * (1.0 - a1);
    float a = clamp(a1 + a2, 0.0, 0.60);
    return half4(half3(rgb), half(a));
}
"""

/**
 * 1:1 移植 PC 端 `inkflow-scene.ts` + `inkflow-layout.ts` + `inkflow-wash.ts` 的纯原生场景：
 * - Android 13+ 实时运行 3 层 FBM + Coffee-Ring 干水痕 AGSL 着色器；低版本平滑回退不规则水墨贴图
 * - 4 套夜鹿专属代表作水墨色板（按歌名自动切换）
 * - 平滑跟笔推镜镜头、5 列自然错落竖排、点击诗句跳播、焦点意象字落笔墨滴、歌曲尾声落款
 */
@Composable
internal fun InkflowNativeSceneContent(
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
    val isDark = bgColor.luminance() < 0.4f

    val cleanTitle = remember(trackTitle) {
        trackTitle
            .substringAfter(" - ", trackTitle)
            .substringBefore(" (")
            .substringBefore("（")
            .trim()
            .ifBlank { "Yorushika" }
    }
    val palette = remember(cleanTitle, accentColor) { matchInkPalette(cleanTitle, accentColor) }

    val lines = lyrics?.lines.orEmpty()
    val hasTimedLyrics = lines.any { it.timeMs != null }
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

    // 尾声结算判定（对齐 inkflow-layout.ts 的 shouldShowInkFinale）
    val lastTimeMs = lines.lastOrNull { it.timeMs != null }?.timeMs
    val isFinale = hasTimedLyrics && (
        (durationMs > 0 && positionMs >= (durationMs * 0.965f).toLong()) ||
            (lastTimeMs != null && activeIdx == lines.lastIndex && adjPos - lastTimeMs > 4600L)
        )

    // 1:1 移植 inkflow-layout.ts 镜头跟随平滑度（切换当前组时轻轻推镜）
    val bandIndex = if (activeIdx >= 0) activeIdx / 5 else 0
    val cameraDriftY by animateFloatAsState(
        targetValue = (bandIndex % 2) * 14f,
        animationSpec = tween(durationMillis = 900),
        label = "ink_camera_y",
    )

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(INKFLOW_AGSL_SHADER) }.getOrNull()
        } else null
    }
    var shaderFailed by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        // 0. 宣纸纤维底纹（平铺融入主题底色）
        Image(
            painter = painterResource(R.drawable.inkflow_paper_tile),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (isDark) 0.22f else 0.52f,
            modifier = Modifier.fillMaxSize(),
        )

        // 1. AGSL 轻量化实时渗墨层（Android 13+）/ 低版本或驱动异常时自动平滑回退水墨贴图，杜绝真机闪退
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null && !shaderFailed) {
            val shaderBrush = remember(agslShader) { ShaderBrush(agslShader) }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val uTime = if (motion) phase * 24f else 2f
                val ok = runCatching {
                    agslShader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    agslShader.setFloatUniform("uTime", uTime)
                    agslShader.setFloatUniform("uProgress", charProgress)
                    agslShader.setFloatUniform("uDark", if (isDark) 1f else 0f)
                    agslShader.setFloatUniform("uColA", palette[0].red, palette[0].green, palette[0].blue)
                    agslShader.setFloatUniform("uColB", palette[1].red, palette[1].green, palette[1].blue)
                }.isSuccess
                if (ok) {
                    drawRect(brush = shaderBrush)
                } else {
                    shaderFailed = true
                }
            }
        } else {
            val drift = if (motion) sin(phase * 2 * PI).toFloat() else 0f
            val drift2 = if (motion) cos(phase * 2 * PI).toFloat() else 0f
            Image(
                painter = painterResource(R.drawable.inkflow_wash_blot),
                contentDescription = null,
                colorFilter = ColorFilter.tint(palette[0]),
                alpha = 0.24f + 0.14f * charProgress,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(440.dp)
                    .graphicsLayer {
                        translationX = 60f
                        translationY = -40f + drift * 18f
                        scaleX = 0.96f + 0.28f * charProgress
                        scaleY = 0.92f + 0.22f * charProgress
                        rotationZ = drift * 6f
                    },
            )
            Image(
                painter = painterResource(R.drawable.inkflow_wash_blot),
                contentDescription = null,
                colorFilter = ColorFilter.tint(palette[1]),
                alpha = 0.18f,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(380.dp)
                    .graphicsLayer {
                        translationX = -40f
                        translationY = 40f + drift2 * 14f
                        rotationZ = 128f + drift2 * 5f
                    },
            )
        }

        // 2. 宣纸边缘暗角 + 极淡原稿栏线 + 重力墨滴 + 底部微垂细电线
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                    center = Offset(w * 0.48f, h * 0.46f),
                    radius = maxOf(w, h) * 0.68f,
                ),
            )
            val colStep = w / 16f
            for (i in 1..15) {
                drawLine(
                    color = lineColor.copy(alpha = 0.16f),
                    start = Offset(i * colStep, 0f),
                    end = Offset(i * colStep, h),
                    strokeWidth = 0.8f,
                )
            }
            val hasFocal = currentLine?.text?.any { it in NATIVE_INK_FOCAL } == true
            if (hasFocal && motion) {
                val dropX = w * 0.635f
                val dropY = h * (0.28f + 0.45f * charProgress)
                drawOval(
                    color = palette[0].copy(alpha = (0.36f * (1f - charProgress)).coerceIn(0f, 0.36f)),
                    topLeft = Offset(dropX, dropY),
                    size = Size(5f, 12f),
                )
            }
            val wirePath = Path().apply {
                moveTo(0f, h * 0.87f)
                quadraticTo(w * 0.5f, h * 0.91f, w, h * 0.86f)
            }
            drawPath(
                path = wirePath,
                color = inkColor.copy(alpha = 0.14f),
                style = Stroke(width = 1.1f),
            )
        }

        // 3. 右侧定海神针大号竖排歌名
        Text(
            text = cleanTitle.take(12).toCharArray().joinToString("\n"),
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = inkColor.copy(alpha = if (isFinale) 0f else 0.74f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 56.dp, end = 28.dp),
        )

        // 4. 主画幅：从右向左 5 列自然错落竖排（跟随镜头平滑微移）
        if (!hasTimedLyrics) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(horizontal = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(cleanTitle, style = MaterialTheme.typography.headlineMedium, color = inkColor.copy(alpha = 0.88f))
                Text(
                    text = if (lines.isEmpty()) "导入或匹配 LRC 歌词后，原稿墨流将逐字晕染铺开" else "当前为纯文本歌词，无时间轴",
                    style = MaterialTheme.typography.bodySmall,
                    color = inkColor.copy(alpha = 0.56f),
                )
            }
        } else {
            val bandStart = (bandIndex * 5).coerceAtLeast(0)
            val bandLines = lines.drop(bandStart).take(5)
            // 从右向左排布：最新句靠左推进，老句向右柔和沉淀
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(end = 96.dp, start = 48.dp, top = 42.dp, bottom = 74.dp)
                    .graphicsLayer {
                        translationY = cameraDriftY
                        alpha = if (isFinale) 0.14f else 1f
                    },
                horizontalArrangement = Arrangement.spacedBy(38.dp),
                verticalAlignment = Alignment.Top,
            ) {
                bandLines.reversed().forEachIndexed { revIdx, line ->
                    val realIdx = bandStart + (bandLines.lastIndex - revIdx)
                    val isCurrent = realIdx == activeIdx
                    val isPast = realIdx < activeIdx
                    val colOffset = NATIVE_INK_STAGGER[realIdx % NATIVE_INK_STAGGER.size]
                    val chars = remember(line.text) { line.text.trim().take(16).toCharArray() }
                    val visibleChars = when {
                        isPast -> chars.size
                        isCurrent -> (chars.size * (0.18f + 0.82f * charProgress)).toInt().coerceIn(1, chars.size)
                        else -> 0
                    }

                    Column(
                        modifier = Modifier
                            .offset(y = colOffset)
                            .clickable(enabled = line.timeMs != null) { line.timeMs?.let(onSeekTo) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        chars.forEachIndexed { cIdx, ch ->
                            val isFocal = ch in NATIVE_INK_FOCAL && (isCurrent || isPast)
                            val shown = cIdx < visibleChars
                            val charAlpha = when {
                                !shown -> 0f
                                isCurrent -> 0.96f
                                isPast -> 0.44f
                                else -> 0f
                            }
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (isFocal) 25.sp else 19.sp,
                                    lineHeight = if (isFocal) 29.sp else 23.sp,
                                    fontWeight = if (isFocal) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isFocal && isCurrent) palette[0] else inkColor,
                                modifier = Modifier.graphicsLayer {
                                    alpha = charAlpha
                                    val s = if (isFocal && isCurrent) 1.06f else 1f
                                    scaleX = s
                                    scaleY = s
                                },
                            )
                        }
                    }
                }
            }
        }

        // 5. 歌曲尾声大字落款（对齐 PC 端 FIN）
        if (isFinale) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp, letterSpacing = 6.sp),
                    color = inkColor,
                )
                Box(modifier = Modifier.width(120.dp).height(1.dp).background(palette[0].copy(alpha = 0.65f)))
                Text(
                    text = "${artist.ifBlank { "ヨルシカ" }}  ·  FIN",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp),
                    color = inkColor.copy(alpha = 0.72f),
                )
            }
        }
    }
}
