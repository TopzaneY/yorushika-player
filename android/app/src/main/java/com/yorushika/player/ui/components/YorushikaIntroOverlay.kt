package com.yorushika.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 复用 PC 端 official-mark.ts / index.html 同源官方眼睛时钟矢量路径 (viewBox: 0 0 206.27 138.26)
private const val MARK_W = 206.27f
private const val MARK_H = 138.26f
private const val MARK_SPLIT_Y = 80f

private const val PATH_RING =
    "M103.14,0c-36.23,0-65.7,31-65.7,69.13s29.47,69.13,65.7,69.13,65.7-31,65.7-69.13S139.36,0,103.14,0Zm0,134.66C68.9,134.66,41,105.27,41,69.13S68.89,3.61,103.14,3.61s62.1,29.39,62.1,65.52S137.37,134.66,103.14,134.66Z"
private const val PATH_EYE_RIGHT =
    "M193.88,51.43a161.47,161.47,0,0,0-13-13.79,143.28,143.28,0,0,0-16.1-13.06,72.33,72.33,0,0,1,0,88,142.18,142.18,0,0,0,16.1-13.06,161.08,161.08,0,0,0,13-13.77,146.16,146.16,0,0,0,12.41-17.16A143.4,143.4,0,0,0,193.88,51.43Z"
private const val PATH_EYE_LEFT =
    "M41.77,24.21c-1.11.77-2.24,1.56-3.36,2.4a143.35,143.35,0,0,0-13,10.87,160.47,160.47,0,0,0-13,13.84A144.38,144.38,0,0,0,0,68.57,144.89,144.89,0,0,0,12.4,85.8a160.85,160.85,0,0,0,13,13.86,142.24,142.24,0,0,0,13,10.87c1.1.84,2.22,1.63,3.34,2.39a72.42,72.42,0,0,1,0-88.71Z"
private const val PATH_HAND =
    "M109.27,22a78.54,78.54,0,0,0-2-7.89,57.33,57.33,0,0,0-2.34-6.51c-.14-.34-.3-.69-.45-1l-.06-.15-.1-.2-.39-.57-.79-1.14-.88,1.23-.32.48-.09.2-.07.16c-.15.33-.31.68-.45,1A57.49,57.49,0,0,0,99,14.07,76.34,76.34,0,0,0,97,22a87.13,87.13,0,0,0-1.15,31.13l0,.37a83.51,83.51,0,0,0,2.84,15.76,44.55,44.55,0,0,1,1.6,15.58,47.49,47.49,0,0,1-2,9,64.34,64.34,0,0,0-1.68,6.7,32.42,32.42,0,0,0-.4,7.93,69.4,69.4,0,0,0,.79,7.88,52.26,52.26,0,0,0,4.2,14.42c.16.35.33.69.5,1l.07.14.1.22.14.24.28.43.73,1,0,0,0,0,.82-1.08.22-.37.13-.24a2,2,0,0,0,.1-.21l.08-.15c.17-.34.33-.68.5-1a52.6,52.6,0,0,0,4.2-14.42,72.19,72.19,0,0,0,.79-7.89,32.31,32.31,0,0,0-.4-7.92,66.72,66.72,0,0,0-1.67-6.69,46.68,46.68,0,0,1-2-9,44.86,44.86,0,0,1,1.59-15.59,84.34,84.34,0,0,0,2.85-15.76l0-.39a103.65,103.65,0,0,0,.84-15.35A103.07,103.07,0,0,0,109.27,22Z"

/**
 * 复刻 PC 端 `intro.ts` 开场动画：
 * 官方眼睛时钟标志（分针/时针共用 12:1 角速度比例顺时针转动，汇合于狭腰 y=80）+
 * 手写体 Yorushika 艺术字淡入 + 主题自适应背景 + 轻触任意处或「跳过」即时退场。
 */
@Composable
fun YorushikaIntroOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val primary = MaterialTheme.colorScheme.primary
    val isDark = bg.luminance() < 0.4f

    val ringPath = remember { PathParser().parsePathString(PATH_RING).toPath() }
    val eyeLeftPath = remember { PathParser().parsePathString(PATH_EYE_LEFT).toPath() }
    val eyeRightPath = remember { PathParser().parsePathString(PATH_EYE_RIGHT).toPath() }
    val handPath = remember { PathParser().parsePathString(PATH_HAND).toPath() }

    val clockProgress = remember { Animatable(0f) }
    val markAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkShift = remember { Animatable(14f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val clockEase = CubicBezierEasing(0.28f, 0.08f, 0.22f, 1.0f)
        launch {
            markAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        launch {
            clockProgress.animateTo(1f, tween(1450, easing = clockEase))
        }
        launch {
            delay(300)
            wordmarkAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            delay(300)
            wordmarkShift.animateTo(0f, tween(650, easing = FastOutSlowInEasing))
        }
        delay(1750)
        launch {
            exitScale.animateTo(1.06f, tween(380, easing = FastOutSlowInEasing))
        }
        exitAlpha.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        // 极其柔和的中心光晕，增强景深与仪式感
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = if (isDark) 0.14f else 0.07f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = size.minDimension * 0.65f,
                ),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // 官方眼睛时钟（12:1 角速度比例顺时针转动）
            Canvas(
                modifier = Modifier
                    .width(142.dp)
                    .aspectRatio(MARK_W / MARK_H)
                    .graphicsLayer { alpha = markAlpha.value },
            ) {
                val sx = size.width / MARK_W
                val sy = size.height / MARK_H
                val pivot = Offset(MARK_W / 2f, MARK_SPLIT_Y)
                val minuteDeg = -360f * (1f - clockProgress.value)
                val hourDeg = -30f * (1f - clockProgress.value)

                withTransform({ scale(scaleX = sx, scaleY = sy, pivot = Offset.Zero) }) {
                    drawPath(ringPath, color = ink)
                    drawPath(eyeLeftPath, color = ink)
                    drawPath(eyeRightPath, color = ink)

                    // 分针（上半部分，旋转 360°）
                    rotate(degrees = minuteDeg, pivot = pivot) {
                        clipRect(left = 0f, top = 0f, right = MARK_W, bottom = MARK_SPLIT_Y) {
                            drawPath(handPath, color = ink)
                        }
                    }
                    // 时针（下半部分，旋转 30°，保持 12:1 比例）
                    rotate(degrees = hourDeg, pivot = pivot) {
                        clipRect(left = 0f, top = MARK_SPLIT_Y, right = MARK_W, bottom = MARK_H) {
                            drawPath(handPath, color = ink)
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // 官方手写体 Yorushika 艺术字（主题自适应深/浅墨）
            Image(
                painter = painterResource(
                    if (isDark) R.drawable.wordmark_yorushika_light else R.drawable.wordmark_yorushika_ink,
                ),
                contentDescription = "Yorushika",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(168.dp)
                    .height(52.dp)
                    .graphicsLayer {
                        alpha = wordmarkAlpha.value
                        translationY = wordmarkShift.value.dp.toPx()
                    },
            )
        }

        // 右下角极轻的无框「跳过」提示
        Text(
            text = "跳过",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
            color = ink.copy(alpha = 0.45f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 28.dp, bottom = 32.dp),
        )
    }
}
