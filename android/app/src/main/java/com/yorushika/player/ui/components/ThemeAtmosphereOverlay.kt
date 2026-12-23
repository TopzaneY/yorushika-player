package com.yorushika.player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import com.yorushika.player.core.PlaybackScene
import com.yorushika.player.core.ThemePreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 极克制的主题背景氛围层：
 * 动态演出已集中留给横屏「沉浸场景」，日常浏览页不再绘制斜线雨丝/花瓣/漂浮粒子等干扰元素，
 * 仅保留极低对比度的静态色调晕染，保证各主题文字清晰可读。
 */
@Composable
fun ThemeAtmosphereOverlay(
    preset: ThemePreset,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    val primary = MaterialTheme.colorScheme.primary
    val bg = MaterialTheme.colorScheme.background

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("theme_atmosphere_${preset.name}"),
    ) {
        // 仅铺设极柔和的顶部径向光晕，不干扰阅读
        val glowColor = when (preset) {
            ThemePreset.TSUKI -> Color(0xFFF3E4A2)
            ThemePreset.MOONLIGHT_DARK -> Color(0xFF9ACCE8)
            ThemePreset.SAKURA_SPRING -> Color(0xFFE795AA)
            ThemePreset.FIRE_451 -> Color(0xFFE64A4F)
            else -> primary
        }
        val glowAlpha = when (preset) {
            ThemePreset.TSUKI,
            ThemePreset.MOONLIGHT_DARK,
            ThemePreset.CHARCOAL_DARK,
            ThemePreset.FIRE_451 -> 0.08f
            else -> 0.045f
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = glowAlpha), bg.copy(alpha = 0f)),
                center = Offset(size.width * 0.82f, size.height * 0.06f),
                radius = size.width * 0.9f,
            ),
        )
    }
}

@Composable
fun PlaybackSceneBackdrop(
    scene: PlaybackScene,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    if (scene == PlaybackScene.MINIMAL) return

    val transition = rememberInfiniteTransition(label = "playback_scene")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (scene == PlaybackScene.SPECTRUM) 2_400 else 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "scene_phase",
    )
    val primary = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("playback_scene_${scene.name}"),
    ) {
        when (scene) {
            PlaybackScene.MINIMAL -> Unit
            PlaybackScene.RAIN -> drawRainMist(phase, primary, intensity = 1.4f)
            PlaybackScene.SAKURA -> drawSakuraPetals(phase, Color(0xFFE2859C), intensity = 1.4f)
            PlaybackScene.MOONLIGHT -> drawMoonlightDust(phase, Color(0xFF9ACCE8), intensity = 1.4f)
            PlaybackScene.SPECTRUM -> drawAudioSpectrum(phase, primary, isPlaying)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRainMist(
    phase: Float,
    tint: Color,
    intensity: Float = 1f,
) {
    // Subtle top warm condensation halo
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(tint.copy(alpha = 0.05f * intensity), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.45f,
        ),
    )
    val count = (22 * intensity).toInt()
    for (i in 0 until count) {
        val seed = (i * 73 + 19) % 100
        val speed = 1f + (i % 3) * 0.45f
        val xBase = (seed / 100f) * size.width
        val yProgress = ((phase * speed) + (i * 0.137f)) % 1f
        val y = yProgress * (size.height + 120f) - 60f
        val length = 26f + (i % 4) * 12f
        val drift = -10f
        drawLine(
            color = tint.copy(alpha = 0.10f + (i % 3) * 0.03f),
            start = Offset(xBase, y),
            end = Offset(xBase + drift, y + length),
            strokeWidth = 1.6f,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSakuraPetals(
    phase: Float,
    petalColor: Color,
    intensity: Float = 1f,
) {
    val count = (16 * intensity).toInt()
    for (i in 0 until count) {
        val t = (phase + i * 0.173f) % 1f
        val startX = ((i * 59 + 11) % 100) / 100f * size.width
        val sway = sin((t * 2f * PI + i).toDouble()).toFloat() * 34f
        val x = (startX + sway + size.width) % size.width
        val y = t * (size.height + 80f) - 40f
        val angle = (t * 360f + i * 45f) % 360f
        val w = 10f + (i % 3) * 3.5f
        val h = 6f + (i % 2) * 2.5f
        rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(
                color = petalColor.copy(alpha = 0.28f + (i % 3) * 0.08f),
                topLeft = Offset(x - w / 2f, y - h / 2f),
                size = Size(w, h),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMoonlightDust(
    phase: Float,
    moonColor: Color,
    intensity: Float = 1f,
) {
    // Soft lunar halo in top-right corner
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(moonColor.copy(alpha = 0.16f * intensity), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.12f),
            radius = size.width * 0.55f,
        ),
        center = Offset(size.width * 0.85f, size.height * 0.12f),
        radius = size.width * 0.55f,
    )
    val count = (26 * intensity).toInt()
    for (i in 0 until count) {
        val x = ((i * 41 + 7) % 100) / 100f * size.width
        val y = ((i * 67 + 23) % 100) / 100f * size.height
        val twinkle = (0.5f + 0.5f * sin((phase * 2f * PI * 2 + i * 1.1).toDouble()).toFloat())
        val radius = 1.6f + (i % 3) * 1.1f
        drawCircle(
            color = moonColor.copy(alpha = 0.12f + twinkle * 0.28f),
            radius = radius,
            center = Offset(x, y),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaperInkMotes(
    phase: Float,
    inkColor: Color,
) {
    for (i in 0 until 14) {
        val xBase = ((i * 61 + 17) % 100) / 100f * size.width
        val yBase = ((i * 37 + 29) % 100) / 100f * size.height
        val dx = cos((phase * 2f * PI + i).toDouble()).toFloat() * 14f
        val dy = sin((phase * 2f * PI + i * 0.8).toDouble()).toFloat() * 14f
        drawCircle(
            color = inkColor.copy(alpha = 0.08f + (i % 3) * 0.02f),
            radius = 2f + (i % 3) * 1.2f,
            center = Offset(xBase + dx, yBase + dy),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAudioSpectrum(
    phase: Float,
    barColor: Color,
    isPlaying: Boolean,
) {
    val bars = 24
    val spacing = 6f
    val totalWidth = size.width * 0.84f
    val startX = (size.width - totalWidth) / 2f
    val barWidth = (totalWidth - spacing * (bars - 1)) / bars
    val baseY = size.height * 0.94f
    val maxBarHeight = size.height * 0.14f

    for (i in 0 until bars) {
        val wave = if (isPlaying) {
            val v1 = sin((phase * 2f * PI * 2 + i * 0.55).toDouble()).toFloat()
            val v2 = cos((phase * 2f * PI * 3 + i * 0.9).toDouble()).toFloat()
            ((v1 * 0.55f + v2 * 0.45f) * 0.5f + 0.5f).coerceIn(0.12f, 1f)
        } else {
            0.14f
        }
        val h = maxBarHeight * wave
        drawRoundRect(
            color = barColor.copy(alpha = 0.22f + wave * 0.16f),
            topLeft = Offset(startX + i * (barWidth + spacing), baseY - h),
            size = Size(barWidth, h),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}
