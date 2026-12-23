package com.yorushika.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yorushika.player.core.SeekThumbPreset
import com.yorushika.player.ui.theme.parseHexColorOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YorushikaSeekSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    thumbPreset: SeekThumbPreset,
    playedColorHex: String,
    remainingColorHex: String,
    modifier: Modifier = Modifier,
) {
    val activeColor = parseHexColorOrNull(playedColorHex) ?: MaterialTheme.colorScheme.primary
    val inactiveColor = parseHexColorOrNull(remainingColorHex) ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val thumbTint = MaterialTheme.colorScheme.onBackground

    // 对齐参考图：纤细圆角 4dp 连续轨道（去除 Material 3 默认 16dp 粗轨与末端小圆点）+ 干净实心圆滑块
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = activeColor,
            activeTrackColor = activeColor,
            inactiveTrackColor = inactiveColor,
        ),
        thumb = {
            SeekThumbBadge(
                preset = thumbPreset,
                activeColor = activeColor,
                markTint = thumbTint,
                size = if (thumbPreset == SeekThumbPreset.DEFAULT_DOT) 14.dp else 22.dp,
            )
        },
        track = { sliderState ->
            val fraction = ((sliderState.value - sliderState.valueRange.start) /
                (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f))
                .coerceIn(0f, 1f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            ) {
                val trackH = size.height
                val r = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    color = inactiveColor.copy(alpha = 0.55f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, trackH),
                    cornerRadius = r,
                )
                val activeW = (size.width * fraction).coerceIn(0f, size.width)
                if (activeW > 0f) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset.Zero,
                        size = Size(activeW, trackH),
                        cornerRadius = r,
                    )
                }
            }
        },
    )
}

@Composable
fun SeekThumbBadge(
    preset: SeekThumbPreset,
    activeColor: Color,
    markTint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        drawSeekThumbPreset(preset, activeColor, markTint)
    }
}

@Composable
fun SeekAppearancePreviewBar(
    preset: SeekThumbPreset,
    playedColorHex: String,
    remainingColorHex: String,
    modifier: Modifier = Modifier,
) {
    val activeColor = parseHexColorOrNull(playedColorHex) ?: MaterialTheme.colorScheme.primary
    val inactiveColor = parseHexColorOrNull(remainingColorHex) ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val markTint = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        ) {
            val midY = size.height / 2f
            val trackH = 5.dp.toPx()
            val progressX = size.width * 0.56f
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, midY - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, midY - trackH / 2f),
                size = Size(progressX, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            val thumbSize = 22.dp.toPx()
            val left = progressX - thumbSize / 2f
            val top = midY - thumbSize / 2f
            drawSeekThumbPresetAt(preset, activeColor, markTint, Offset(left, top), Size(thumbSize, thumbSize))
        }
    }
}

private fun DrawScope.drawSeekThumbPreset(
    preset: SeekThumbPreset,
    activeColor: Color,
    markTint: Color,
) {
    drawSeekThumbPresetAt(preset, activeColor, markTint, Offset.Zero, size)
}

private fun DrawScope.drawSeekThumbPresetAt(
    preset: SeekThumbPreset,
    activeColor: Color,
    markTint: Color,
    origin: Offset,
    box: Size,
) {
    val cx = origin.x + box.width / 2f
    val cy = origin.y + box.height / 2f
    val r = minOf(box.width, box.height) * 0.44f

    when (preset) {
        SeekThumbPreset.DEFAULT_DOT -> {
            drawCircle(color = activeColor, radius = r * 0.85f, center = Offset(cx, cy))
        }
        SeekThumbPreset.YORUSHIKA_MARK -> {
            // Official Yorushika crescent-eye motif
            val eyeW = box.width * 0.92f
            val eyeH = box.height * 0.62f
            val left = cx - eyeW / 2f
            val right = cx + eyeW / 2f
            val path = Path().apply {
                moveTo(left, cy)
                quadraticTo(cx, cy - eyeH * 0.88f, right, cy)
                quadraticTo(cx, cy + eyeH * 0.88f, left, cy)
                close()
            }
            drawPath(path, color = markTint, style = Stroke(width = 2.dp.toPx()))
            drawCircle(color = markTint, radius = r * 0.56f, center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
            drawOval(
                color = markTint,
                topLeft = Offset(cx - r * 0.14f, cy - r * 0.55f),
                size = Size(r * 0.28f, r * 1.1f),
            )
        }
        SeekThumbPreset.SAKURA_PETAL -> {
            val path = Path().apply {
                moveTo(cx, origin.y + box.height * 0.08f)
                cubicTo(
                    origin.x + box.width * 0.92f, origin.y + box.height * 0.30f,
                    origin.x + box.width * 0.82f, origin.y + box.height * 0.84f,
                    cx, origin.y + box.height * 0.92f,
                )
                cubicTo(
                    origin.x + box.width * 0.18f, origin.y + box.height * 0.84f,
                    origin.x + box.width * 0.08f, origin.y + box.height * 0.30f,
                    cx, origin.y + box.height * 0.08f,
                )
                close()
            }
            drawPath(path, color = Color(0xFFE7A6B4))
            drawPath(path, color = Color(0xFFB86B7D), style = Stroke(width = 1.4.dp.toPx()))
            drawCircle(color = Color(0xFFFDF5F7), radius = r * 0.22f, center = Offset(cx, origin.y + box.height * 0.24f))
        }
        SeekThumbPreset.CRESCENT_MOON -> {
            drawCircle(color = Color(0xFFE9CF89), radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF8A6D3B), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.3.dp.toPx()))
            drawCircle(color = Color(0xFF192630).copy(alpha = 0.78f), radius = r * 0.76f, center = Offset(cx + r * 0.38f, cy - r * 0.18f))
        }
        SeekThumbPreset.VINYL -> {
            drawCircle(color = Color(0xFF232220), radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF4C4842), radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
            drawCircle(color = Color(0xFFC95B54), radius = r * 0.36f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFF7F4EF), radius = r * 0.11f, center = Offset(cx, cy))
        }
    }
}
