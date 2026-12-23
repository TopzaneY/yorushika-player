package com.yorushika.player.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import com.yorushika.player.ui.components.pressBounce
import com.yorushika.player.ui.components.rememberTogglePopScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yorushika.player.core.GalleryItem
import com.yorushika.player.core.GalleryRoom
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.ui.components.SquareCoverArtwork

// 清洗画廊标题：去除【配信】/ Digital Single / 【Blu-ray & DVD】等冗长前缀，优先提取书名号内的干净作品名
private fun cleanGalleryCaption(raw: String): String {
    val bracketed = Regex("「([^」]+)」").find(raw)?.groupValues?.getOrNull(1)?.trim()
    if (!bracketed.isNullOrBlank()) return bracketed
    return raw
        .replace(Regex("^【[^】]+】\\s*"), "")
        .replace(Regex("^(Digital Single|LIVE|Album|Single|EP)\\s*", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifBlank { raw }
}

private fun cleanGalleryTag(rawTitle: String, rawCredit: String): String {
    return when {
        rawTitle.contains("Blu-ray", ignoreCase = true) || rawTitle.contains("DVD", ignoreCase = true) || rawTitle.contains("LIVE", ignoreCase = true) -> "LIVE"
        rawTitle.contains("Digital Single", ignoreCase = true) || rawTitle.contains("配信") -> "Single"
        rawCredit.contains("yorushika.com", ignoreCase = true) -> ""
        else -> rawCredit.trim()
    }
}

@Composable
fun GalleryScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onImportImage: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameImage: (String, String) -> Unit = { _, _ -> },
    onDeleteImage: (String) -> Unit = {},
    onOpenRelease: (String) -> Unit,
    onPlaySong: (String, String?) -> Unit = { _, _ -> },
    onTogglePlayPause: () -> Unit = {},
    onSkipNext: () -> Unit = {},
) {
    val strings = LocalAppStrings.current
    var activeRoom by remember { mutableStateOf(GalleryRoom.OFFICIAL_COVERS) }
    var lightboxItemId by remember { mutableStateOf<String?>(null) }
    var renamingItem by remember { mutableStateOf<GalleryItem?>(null) }
    var deletingItem by remember { mutableStateOf<GalleryItem?>(null) }

    val visibleItems = remember(state.galleryItems, activeRoom) {
        when (activeRoom) {
            GalleryRoom.FAVORITES -> state.galleryItems.filter { it.favorite }
            GalleryRoom.FANART -> state.galleryItems.filter { it.room == GalleryRoom.FANART || !it.imageUri.isNullOrBlank() }
            else -> state.galleryItems.filter { it.room == activeRoom }
        }
    }

    fun roomCount(room: GalleryRoom): Int = when (room) {
        GalleryRoom.FAVORITES -> state.galleryItems.count { it.favorite }
        GalleryRoom.FANART -> state.galleryItems.count { it.room == GalleryRoom.FANART || !it.imageUri.isNullOrBlank() }
        else -> state.galleryItems.count { it.room == room }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部收口区：统一 headlineMedium 大标题 + 紧凑「+ 添加」按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("gallery_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.galleryTitle, style = MaterialTheme.typography.headlineMedium)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onImportImage)
                    .testTag("gallery_import_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    Text(
                        strings.galleryAddImage,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }

        // 无边框下划线分类 Tab（告别椭圆气泡框）
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(GalleryRoom.entries) { room ->
                val selected = activeRoom == room
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { activeRoom = room }
                        .testTag(
                            if (room == GalleryRoom.FAVORITES) "gallery_filter_favorites" else "gallery_room_${room.name}",
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "${strings.galleryRoomLabel(room)} ${roomCount(room)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    Box(
                        modifier = Modifier
                            .width(if (selected) 22.dp else 0.dp)
                            .height(2.dp)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                RoundedCornerShape(1.dp),
                            ),
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

        // 小红书风格双列瀑布流画廊：画作主体优先 + 错落高宽比 + 悬浮收藏圆钮 + 极简底部文字
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen_gallery"),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 12.dp,
        ) {
            if (visibleItems.isEmpty()) {
                item(span = StaggeredGridItemSpan.FullLine) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.galleryEmptyRoomHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            } else {
                // 自然错落的比例节奏，营造小红书 / 画展瀑布流呼吸感
                val ratios = listOf(1.0f, 0.84f, 1.12f, 0.94f, 1.0f, 0.88f)
                itemsIndexed(visibleItems, key = { _, it -> it.id }) { idx, item ->
                    val isUserPhoto = item.room == GalleryRoom.FANART || !item.imageUri.isNullOrBlank()
                    val ratio = ratios[idx % ratios.size]
                    val favScale = rememberTogglePopScale(item.favorite)
                    val cardInteraction = remember { MutableInteractionSource() }
                    val cleanTitle = remember(item.title) { cleanGalleryCaption(item.title) }
                    val cleanTag = remember(item.title, item.credit, item.subtitle) {
                        cleanGalleryTag(item.title, item.credit.ifBlank { item.subtitle })
                    }

                    // 无灰底框极简画册排版：圆角阴影图片 + 底部干净标题与轻量标签
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(cardInteraction, pressedScale = 0.97f)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                            ) { lightboxItemId = item.id }
                            .testTag("gallery_item_${item.id}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio)
                                .shadow(elevation = 3.dp, shape = RoundedCornerShape(10.dp))
                                .clip(RoundedCornerShape(10.dp)),
                        ) {
                            SquareCoverArtwork(
                                coverUrl = item.imageUri?.takeIf { it.isNotBlank() } ?: item.remoteUrl,
                                fallbackCoverKey = item.coverKey,
                                contentDescription = cleanTitle,
                                modifier = Modifier.fillMaxSize(),
                                maxSizePx = 512,
                                contentScale = ContentScale.Crop,
                            )
                            // 右上角悬浮半透明收藏圆钮
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (item.favorite) MaterialTheme.colorScheme.primary
                                        else Color(0x88182026),
                                    )
                                    .clickable { onToggleFavorite(item.id) }
                                    .testTag("gallery_fav_${item.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = strings.galleryFavorites,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .graphicsLayer { scaleX = favScale; scaleY = favScale },
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = cleanTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (cleanTag.isNotBlank() && !isUserPhoto) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = cleanTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                    maxLines = 1,
                                )
                            }
                            if (isUserPhoto) {
                                Row {
                                    IconButton(
                                        onClick = { renamingItem = item },
                                        modifier = Modifier.size(24.dp).testTag("gallery_rename_${item.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = strings.galleryRenameTitle, modifier = Modifier.size(13.dp))
                                    }
                                    IconButton(
                                        onClick = { deletingItem = item },
                                        modifier = Modifier.size(24.dp).testTag("gallery_delete_${item.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.galleryDeleteAction, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // L06 & L08: Dark Fullscreen Gaze Lightbox with inline music playback (listen without exiting!)
    val currentLightboxIdx = lightboxItemId?.let { id -> visibleItems.indexOfFirst { it.id == id } } ?: -1
    if (currentLightboxIdx in visibleItems.indices) {
        val currentItem = visibleItems[currentLightboxIdx]
        val isUserPhoto = currentItem.room == GalleryRoom.FANART || !currentItem.imageUri.isNullOrBlank()
        val playableSongTitle = currentItem.linkedTrackTitle.ifBlank {
            if (currentItem.releaseId != null) currentItem.title else ""
        }
        Dialog(
            onDismissRequest = { lightboxItemId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF50B0D10))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("gallery_lightbox"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${currentLightboxIdx + 1} / ${visibleItems.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFBDC5CC),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFavorite(currentItem.id) }) {
                            Icon(
                                imageVector = if (currentItem.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = strings.galleryFavorites,
                                tint = if (currentItem.favorite) Color(0xFFE66A73) else Color.White,
                            )
                        }
                        if (isUserPhoto) {
                            IconButton(onClick = { renamingItem = currentItem }) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.galleryRenameTitle, tint = Color.White)
                            }
                            IconButton(onClick = { deletingItem = currentItem }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.galleryDeleteAction, tint = Color.White)
                            }
                        }
                        IconButton(
                            onClick = { lightboxItemId = null },
                            modifier = Modifier.testTag("gallery_lightbox_close"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val motion = currentItem.room == GalleryRoom.FANART && state.themeEffectsEnabled &&
                        !state.creative.reduceMotion && android.animation.ValueAnimator.areAnimatorsEnabled()
                    val drift = if (motion) {
                        val transition = rememberInfiniteTransition(label = "gallery drift")
                        val value by transition.animateFloat(-1f, 1f,
                            infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Reverse), label = "pan")
                        value
                    } else 0f
                    SquareCoverArtwork(
                        coverUrl = currentItem.imageUri?.takeIf { it.isNotBlank() } ?: currentItem.remoteUrl,
                        fallbackCoverKey = currentItem.coverKey,
                        contentDescription = currentItem.title,
                        modifier = Modifier.fillMaxSize().clipToBounds().graphicsLayer {
                            scaleX = if (motion) 1.06f else 1f
                            scaleY = scaleX
                            translationX = size.width * 0.025f * drift
                        },
                        maxSizePx = 1440,
                        contentScale = ContentScale.Fit,
                    )
                    if (visibleItems.size > 1) {
                        IconButton(
                            onClick = {
                                val prev = (currentLightboxIdx - 1).mod(visibleItems.size)
                                lightboxItemId = visibleItems[prev].id
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                .testTag("gallery_lightbox_prev"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.previous, tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                val next = (currentLightboxIdx + 1).mod(visibleItems.size)
                                lightboxItemId = visibleItems[next].id
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                .testTag("gallery_lightbox_next"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = strings.next, tint = Color.White)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = currentItem.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (currentItem.credit.isNotBlank() || currentItem.subtitle.isNotBlank()) {
                    Text(
                        text = currentItem.credit.ifBlank { currentItem.subtitle },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFB5BFC8),
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (playableSongTitle.isNotBlank()) {
                        Button(
                            onClick = { onPlaySong(playableSongTitle, currentItem.releaseId) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gallery_lightbox_play_track"),
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.galleryPlayTrackHere, maxLines = 1)
                        }
                    }
                    if (currentItem.releaseId != null) {
                        OutlinedButton(
                            onClick = {
                                val rid = currentItem.releaseId
                                lightboxItemId = null
                                onOpenRelease(rid)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.galleryViewRelease, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                // L08: Inline now-playing strip inside Lightbox so playback can be controlled without exiting
                state.currentTrack?.let { playingTrack ->
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1A1E24),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playingTrack.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = playingTrack.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFAEB7C0),
                                    maxLines = 1,
                                )
                            }
                            IconButton(onClick = onTogglePlayPause) {
                                Icon(
                                    if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.isPlaying) strings.pause else strings.play,
                                    tint = Color.White,
                                )
                            }
                            IconButton(onClick = onSkipNext) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = strings.next, tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    // L05: Rename fanart photo
    renamingItem?.let { item ->
        var titleInput by remember(item.id) { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            title = { Text(strings.galleryRenameTitle) },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameImage(item.id, titleInput)
                        renamingItem = null
                    },
                ) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { renamingItem = null }) { Text(strings.cancel) }
            },
        )
    }

    // L05: Delete fanart photo confirmation
    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text(strings.galleryDeleteAction) },
            text = { Text(item.title) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (lightboxItemId == item.id) lightboxItemId = null
                        onDeleteImage(item.id)
                        deletingItem = null
                    },
                ) { Text(strings.confirmDelete) }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) { Text(strings.cancel) }
            },
        )
    }
}
