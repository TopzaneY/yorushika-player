package com.yorushika.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.CatalogViewMode
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.ReleaseCategory
import com.yorushika.player.core.YorushikaRelease
import com.yorushika.player.ui.components.SquareCoverArtwork
import com.yorushika.player.ui.components.pressBounce
import com.yorushika.player.ui.components.rememberTogglePopScale

@Composable
fun CatalogScreen(
    state: PlayerUiState,
    onSelectCategory: (ReleaseCategory) -> Unit,
    onSelectViewMode: (CatalogViewMode) -> Unit = {},
    onSelectRelease: (String?) -> Unit,
    onPlayTrack: (String) -> Unit,
    onToggleFavoriteRelease: (String) -> Unit = {},
    onToggleCatalogFavoritesOnly: () -> Unit = {},
    onPlayCatalogRelease: (YorushikaRelease, Int) -> Unit = { _, _ -> },
    onPlayCatalogTrackOnline: (YorushikaRelease, String) -> Unit = { _, _ -> },
    onAddReleaseToPlaylist: (String, String) -> Unit = { _, _ -> },
    onAssignTrackToCatalog: (String, String, String) -> Unit = { _, _, _ -> },
    onExcludeTrackFromCatalog: (String, String, String) -> Unit = { _, _, _ -> },
    onRestoreAutoMatch: (String) -> Unit = {},
    onBindCatalogTrackMv: (String, String, String?) -> Unit = { _, _, _ -> },
    onOpenMv: (String) -> Unit = {},
) {
    val selected = state.selectedReleaseId?.let { id -> CatalogData.releases.firstOrNull { it.id == id } }

    // 目录与详情页之间使用平滑淡入 + 轻微横向滑入过渡
    AnimatedContent(
        targetState = selected,
        transitionSpec = {
            if (targetState != null) {
                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 10 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { -it / 16 })
            } else {
                (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 16 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { it / 10 })
            }
        },
        label = "catalog_detail_transition",
    ) { activeRelease ->
        if (activeRelease != null) {
            ReleaseDetailView(
                release = activeRelease,
                state = state,
                onBack = { onSelectRelease(null) },
                onPlayTrack = onPlayTrack,
                onToggleFavoriteRelease = { onToggleFavoriteRelease(activeRelease.id) },
                onPlayAlbum = { startIdx -> onPlayCatalogRelease(activeRelease, startIdx) },
                onListenOnline = { title -> onPlayCatalogTrackOnline(activeRelease, title) },
                onAddReleaseToPlaylist = { plId -> onAddReleaseToPlaylist(activeRelease.id, plId) },
                onExcludeMatch = { trackId, slot -> onExcludeTrackFromCatalog(trackId, activeRelease.id, slot) },
                onRestoreAutoMatch = onRestoreAutoMatch,
                onBindMv = { slot, mvId -> onBindCatalogTrackMv(activeRelease.id, slot, mvId) },
                onOpenMv = onOpenMv,
            )
        } else {
            CatalogOverviewContent(
                state = state,
                onSelectCategory = onSelectCategory,
                onSelectViewMode = onSelectViewMode,
                onSelectRelease = onSelectRelease,
                onToggleFavoriteRelease = onToggleFavoriteRelease,
                onToggleCatalogFavoritesOnly = onToggleCatalogFavoritesOnly,
                onAssignTrackToCatalog = onAssignTrackToCatalog,
            )
        }
    }
}

@Composable
private fun CatalogOverviewContent(
    state: PlayerUiState,
    onSelectCategory: (ReleaseCategory) -> Unit,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    onSelectRelease: (String?) -> Unit,
    onToggleFavoriteRelease: (String) -> Unit,
    onToggleCatalogFavoritesOnly: () -> Unit,
    onAssignTrackToCatalog: (String, String, String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val baseReleases = remember(state.catalogCategory) {
        CatalogData.releasesByCategory(state.catalogCategory)
    }
    val visibleReleases = remember(baseReleases, state.catalogFavoritesOnly, state.favoriteReleaseIds) {
        if (!state.catalogFavoritesOnly) baseReleases
        else baseReleases.filter { it.id in state.favoriteReleaseIds }
    }
    // 仅在切换到「其他」分类时于后台线程计算未匹配曲目，避免每次点进作品页阻塞主线程
    val unmatchedTracks by produceState(
        initialValue = emptyList<MediaTrack>(),
        state.catalogCategory,
        state.tracks,
        state.manualCatalogAssignments,
        state.catalogExclusions,
    ) {
        value = if (state.catalogCategory == ReleaseCategory.OTHER) {
            withContext(Dispatchers.Default) {
                CatalogData.unmatchedLocalTracks(state.tracks, state.manualCatalogAssignments, state.catalogExclusions)
            }
        } else {
            emptyList()
        }
    }
    // 后台一次性预计算可见作品的本地匹配数，避免 LazyColumn 项在 500ms 播放进度刷新时反复在主线程计算
    val matchedCounts by produceState(
        initialValue = emptyMap<String, Int>(),
        visibleReleases,
        state.tracks,
        state.manualCatalogAssignments,
        state.catalogExclusions,
    ) {
        value = if (state.tracks.isEmpty() || visibleReleases.isEmpty()) {
            emptyMap()
        } else {
            withContext(Dispatchers.Default) {
                visibleReleases.associate { rel ->
                    rel.id to CatalogData.matchedReleaseTrackCount(
                        state.tracks,
                        rel,
                        state.manualCatalogAssignments,
                        state.catalogExclusions,
                    )
                }
            }
        }
    }
    val shelves = remember(visibleReleases) { visibleReleases.chunked(3) }
    val chronological = remember(visibleReleases) { CatalogData.releasesChronological(visibleReleases) }
    val gridRows = remember(visibleReleases) { visibleReleases.chunked(2) }
    var assigningTrack by remember { mutableStateOf<MediaTrack?>(null) }

    // 对齐桌面端 catalog-view.ts 的分类标题与档案导语
    val (categoryHeading, categorySubtitle) = when (state.catalogCategory) {
        ReleaseCategory.BAND -> "ヨルシカ" to "由创作者 n-buna 与主唱 suis 组成的日本乐队。以音乐与故事，描绘记忆、夏天和那些难以言说的心绪。"
        ReleaseCategory.NBUNA -> "n-buna" to "ヨルシカ的吉他手与创作者，曾以 Vocaloid 音乐人的身份发表作品，也持续参与音乐创作。"
        ReleaseCategory.SUIS -> "suis" to "ヨルシカ的主唱。除了乐队作品，也以个人身份演唱及参与不同音乐人的创作。"
        ReleaseCategory.COLLAB_N -> "n-buna · 合作作品" to "收录 n-buna 与其他音乐人共同创作、制作或参与的作品。"
        ReleaseCategory.COLLAB_S -> "suis · 合作作品" to "收录 suis 与其他音乐人合作，以及作为客座歌手参与的作品。"
        ReleaseCategory.OTHER -> strings.categoryLabel(ReleaseCategory.OTHER) to strings.otherPoolSubtitle
        ReleaseCategory.ALL -> strings.catalogTitle to "完整收录乐队专辑、个人创作与合作作品。"
    }

    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // 极简顶部：大标题 + 右侧轻量图标（视图切换 & 收藏筛选）+ 一句导语 + 无边框下划线分类 Tab
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // 主标题独占一行，避免与右上角功能图标挤在一起
                AnimatedContent(
                    targetState = categoryHeading,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "catalog_heading_fade",
                ) { heading ->
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 24.sp,
                                letterSpacing = (-0.5).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${visibleReleases.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
                // 仅在具体子分类下展示简洁导语，默认「全部」目录页保持纯净留白
                if (state.catalogCategory != ReleaseCategory.ALL) {
                    Spacer(Modifier.height(4.dp))
                    AnimatedContent(
                        targetState = categorySubtitle,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
                        label = "catalog_subtitle_fade",
                    ) { subtitle ->
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // 独立工具行：左侧无边框下划线分类 Tab，右侧轻量视图切换与收藏筛选
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(ReleaseCategory.entries) { category ->
                            val selected = state.catalogCategory == category
                            Column(
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { onSelectCategory(category) }
                                    .testTag("catalog_cat_${category.name}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = strings.categoryLabel(category),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (selected) 16.sp else 15.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    },
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(if (selected) 20.dp else 0.dp)
                                        .height(2.dp)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = RoundedCornerShape(1.dp),
                                        ),
                                )
                            }
                        }
                    }

                    val nextViewMode = when (state.catalogViewMode) {
                        CatalogViewMode.LIST -> CatalogViewMode.BOOKSHELF
                        CatalogViewMode.BOOKSHELF -> CatalogViewMode.TIMELINE
                        CatalogViewMode.TIMELINE -> CatalogViewMode.LIST
                    }
                    val viewIcon = when (state.catalogViewMode) {
                        CatalogViewMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
                        CatalogViewMode.BOOKSHELF -> Icons.Rounded.AutoStories
                        CatalogViewMode.TIMELINE -> Icons.Rounded.Timeline
                    }
                    IconButton(
                        onClick = { onSelectViewMode(nextViewMode) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag(
                                when (state.catalogViewMode) {
                                    CatalogViewMode.LIST -> "catalog_view_list"
                                    CatalogViewMode.BOOKSHELF -> "catalog_view_bookshelf"
                                    CatalogViewMode.TIMELINE -> "catalog_view_timeline"
                                },
                            ),
                    ) {
                        Icon(
                            imageVector = viewIcon,
                            contentDescription = strings.viewList,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    val favFilterScale = rememberTogglePopScale(state.catalogFavoritesOnly)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleCatalogFavoritesOnly() }
                            .padding(horizontal = 5.dp, vertical = 6.dp)
                            .testTag("catalog_favorites_filter"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            if (state.catalogFavoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = strings.favoriteReleasesOnly,
                            tint = if (state.catalogFavoritesOnly) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { scaleX = favFilterScale; scaleY = favFilterScale },
                        )
                        Text(
                            text = "${state.favoriteReleaseIds.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (state.catalogFavoritesOnly) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (state.catalogFavoritesOnly) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                )
            }
        }

        // 仅在切换 列表 / 书架 / 时间线 / 其他 布局形态时做淡入淡出；
        // 切换分类 Tab（如 乐队 → n-buna / suis）时复用同一 LazyColumn，避免双倍重建与封面重复解码造成真机卡顿
        AnimatedContent(
            targetState = Pair(state.catalogCategory == ReleaseCategory.OTHER, state.catalogViewMode),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "catalog_view_mode_transition",
            modifier = Modifier.weight(1f),
        ) { (isOther, viewMode) ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("screen_catalog"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (viewMode == CatalogViewMode.LIST && !isOther) 0.dp else 12.dp),
            ) {
                if (isOther) {
                    item {
                        Text(
                            text = if (unmatchedTracks.isEmpty()) strings.otherPoolEmptyHint else strings.otherPoolSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(unmatchedTracks, key = { it.id }) { track ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { assigningTrack = track }
                                .testTag("catalog_other_track_${track.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { assigningTrack = track }) {
                                    Text(strings.assignToCatalogAction)
                                }
                            }
                        }
                    }
                } else if (viewMode == CatalogViewMode.BOOKSHELF) {
                    itemsIndexed(
                        items = shelves,
                        key = { idx, shelf -> "shelf_${shelf.firstOrNull()?.id ?: idx}" },
                    ) { shelfIndex, shelfReleases ->
                        BookshelfRow(
                            shelfIndex = shelfIndex,
                            releases = shelfReleases,
                            matchedCounts = matchedCounts,
                            onSelectRelease = onSelectRelease,
                        )
                    }
                } else if (viewMode == CatalogViewMode.TIMELINE) {
                    items(chronological, key = { "tl_${it.id}" }) { release ->
                        val matchedCount = matchedCounts[release.id] ?: 0
                        val isFav = release.id in state.favoriteReleaseIds
                        val favScale = rememberTogglePopScale(isFav)
                        val interaction = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounce(interaction)
                                .clickable(interactionSource = interaction, indication = null) { onSelectRelease(release.id) }
                                .testTag("catalog_timeline_item_${release.id}"),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(64.dp),
                            ) {
                                Text(
                                    text = release.releaseDate.take(7),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height(66.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                )
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SquareCoverArtwork(
                                        coverUrl = release.coverUrl,
                                        fallbackCoverKey = release.coverKey,
                                        contentDescription = release.title,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        maxSizePx = 256,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = release.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${release.releaseDate} · ${release.tracks.size} ${strings.unitTracksShort}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (matchedCount > 0) {
                                            Text(
                                                text = strings.formatMatchedLocalCount(matchedCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onToggleFavoriteRelease(release.id) },
                                        modifier = Modifier.testTag("catalog_fav_${release.id}"),
                                    ) {
                                        Icon(
                                            if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = strings.favoriteReleasesOnly,
                                            tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .size(20.dp)
                                                .graphicsLayer { scaleX = favScale; scaleY = favScale },
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 对齐桌面端 catalog-grid：纯净双列封面网格（无卡片框、右上角悬浮收藏圆钮、底部仅两行）
                    itemsIndexed(gridRows, key = { rowIdx, row -> "grid_${rowIdx}_${row.firstOrNull()?.id}" }) { _, pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            pair.forEach { release ->
                                val matchedCount = matchedCounts[release.id] ?: 0
                                val isFav = release.id in state.favoriteReleaseIds
                                val favScale = rememberTogglePopScale(isFav)
                                val interaction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .pressBounce(interaction, pressedScale = 0.96f)
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = androidx.compose.material3.ripple(),
                                        ) {
                                            onSelectRelease(release.id)
                                        }
                                        .testTag("catalog_release_${release.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .shadow(elevation = 4.dp, shape = RoundedCornerShape(10.dp))
                                            .clip(RoundedCornerShape(10.dp)),
                                    ) {
                                        SquareCoverArtwork(
                                            coverUrl = release.coverUrl,
                                            fallbackCoverKey = release.coverKey,
                                            contentDescription = release.title,
                                            modifier = Modifier.fillMaxSize(),
                                            maxSizePx = 512,
                                        )
                                        // 已匹配本地曲目角标
                                        if (matchedCount > 0) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp),
                                            ) {
                                                Text(
                                                    text = "$matchedCount/${release.tracks.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        // 对齐桌面端封面右上角半透明收藏圆钮
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isFav) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        Color(0xB318242B)
                                                    },
                                                )
                                                .clickable { onToggleFavoriteRelease(release.id) }
                                                .testTag("catalog_fav_${release.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                contentDescription = strings.favoriteReleasesOnly,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .size(17.dp)
                                                    .graphicsLayer { scaleX = favScale; scaleY = favScale },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = release.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            letterSpacing = (-0.2).sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${release.releaseDate} · ${release.kind}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // C07: Assign unmatched local track to a release & track slot
    assigningTrack?.let { targetTrack ->
        var chosenRelease by remember { mutableStateOf<YorushikaRelease?>(null) }
        AlertDialog(
            onDismissRequest = { assigningTrack = null },
            title = { Text(chosenRelease?.title ?: "${strings.assignToCatalogAction}: ${targetTrack.title}") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    val activeRel = chosenRelease
                    if (activeRel == null) {
                        items(CatalogData.releases, key = { it.id }) { rel ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (rel.tracks.size == 1) {
                                            onAssignTrackToCatalog(targetTrack.id, rel.id, rel.tracks.first())
                                            assigningTrack = null
                                        } else {
                                            chosenRelease = rel
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(rel.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(rel.year, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    } else {
                        itemsIndexed(activeRel.tracks) { idx, slot ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAssignTrackToCatalog(targetTrack.id, activeRel.id, slot)
                                        assigningTrack = null
                                    }
                                    .padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = "${"%02d".format(idx + 1)}  ${CatalogData.displayCatalogTitle(slot)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                if (chosenRelease != null) {
                    TextButton(onClick = { chosenRelease = null }) { Text(strings.back) }
                } else {
                    TextButton(onClick = { assigningTrack = null }) { Text(strings.cancel) }
                }
            },
        )
    }
}

/**
 * 作品目录顶部视图切换分段项。
 */
@Composable
private fun CatalogViewSegment(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.background else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BookshelfRow(
    shelfIndex: Int,
    releases: List<YorushikaRelease>,
    matchedCounts: Map<String, Int>,
    onSelectRelease: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .testTag("catalog_bookshelf_row_$shelfIndex"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            releases.forEach { release ->
                val matchedCount = matchedCounts[release.id] ?: 0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectRelease(release.id) }
                        .testTag("catalog_shelf_item_${release.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .shadow(elevation = 4.dp, shape = RectangleShape),
                    ) {
                        SquareCoverArtwork(
                            coverUrl = release.coverUrl,
                            fallbackCoverKey = release.coverKey,
                            contentDescription = release.title,
                            modifier = Modifier.fillMaxSize(),
                            maxSizePx = 256,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Color.Black.copy(alpha = 0.18f),
                                        0.06f to Color.White.copy(alpha = 0.14f),
                                        0.12f to Color.Transparent,
                                    ),
                                ),
                        )
                        if (matchedCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp),
                            ) {
                                Text(
                                    text = "$matchedCount",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = release.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = release.year,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            repeat(3 - releases.size) {
                Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.36f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        ),
                    ),
                    shape = RoundedCornerShape(3.dp),
                ),
        )
    }
}

@Composable
private fun ReleaseDetailView(
    release: YorushikaRelease,
    state: PlayerUiState,
    onBack: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onToggleFavoriteRelease: () -> Unit,
    onPlayAlbum: (Int) -> Unit,
    onListenOnline: (String) -> Unit,
    onAddReleaseToPlaylist: (String) -> Unit,
    onExcludeMatch: (String, String) -> Unit,
    onRestoreAutoMatch: (String) -> Unit,
    onBindMv: (String, String?) -> Unit,
    onOpenMv: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val isFav = release.id in state.favoriteReleaseIds
    var showAddToPlaylistDialog by remember { mutableStateOf(false) }
    var versionPickerSlot by remember { mutableStateOf<Pair<String, List<MediaTrack>>?>(null) }
    var mvBindSlot by remember { mutableStateOf<String?>(null) }

    // 简洁杂志风作品详情：去除每行重复提示文字与冗余大按钮，突出封面与曲目可读性
    val totalMatched = remember(state.tracks, release, state.manualCatalogAssignments, state.catalogExclusions) {
        CatalogData.matchedReleaseTrackCount(state.tracks, release, state.manualCatalogAssignments, state.catalogExclusions)
    }
    val favScale = rememberTogglePopScale(isFav)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_catalog_detail"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("catalog_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                    Text(
                        strings.releaseDetailTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onToggleFavoriteRelease,
                    modifier = Modifier.testTag("catalog_detail_fav"),
                ) {
                    Icon(
                        if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = strings.favoriteReleasesOnly,
                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { scaleX = favScale; scaleY = favScale },
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .shadow(elevation = 6.dp, shape = RoundedCornerShape(4.dp))
                        .clip(RoundedCornerShape(4.dp)),
                ) {
                    SquareCoverArtwork(
                        coverUrl = release.coverUrl,
                        fallbackCoverKey = release.coverKey,
                        contentDescription = release.title,
                        modifier = Modifier.fillMaxSize(),
                        maxSizePx = 512,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        release.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.4).sp,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (release.romaji != release.title) {
                        Text(
                            text = release.romaji,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${release.releaseDate} · ${release.kind} · ${release.tracks.size} ${strings.unitTracksShort}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (release.credit.isNotBlank()) {
                        Text(
                            text = release.credit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (release.description.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = release.description,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onPlayAlbum(0) },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("catalog_play_album"),
                    shape = RoundedCornerShape(10.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.playAlbum)
                }
                OutlinedButton(
                    onClick = { showAddToPlaylistDialog = true },
                    modifier = Modifier
                        .height(42.dp)
                        .testTag("catalog_add_album_to_playlist"),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = strings.addAlbumToPlaylist, modifier = Modifier.size(20.dp))
                }
            }
            // 只在头部给一次轻提示，不再每行重复 20 遍「未在本地曲库中找到」
            if (totalMatched == 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${strings.releaseNotInLibrary} · ${strings.listenOnline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                )
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        }

        itemsIndexed(release.tracks) { index, rawTrackTitle ->
            val displayTitle = CatalogData.displayCatalogTitle(rawTrackTitle)
            val matches = CatalogData.matchingTracks(
                tracks = state.tracks,
                release = release,
                trackTitle = rawTrackTitle,
                manualAssignments = state.manualCatalogAssignments,
                exclusions = state.catalogExclusions,
            )
            val hasOfficialMv = CatalogData.hasVerifiedOfficialVideo(rawTrackTitle)
            val customMvId = state.catalogTrackMvLinks[CatalogData.assignmentKey(release.id, rawTrackTitle)]
            val customMv = customMvId?.let { id -> state.mvItems.firstOrNull { it.id == id } }
            var rowMenuExpanded by remember { mutableStateOf(false) }
            val rowInteraction = remember { MutableInteractionSource() }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressBounce(rowInteraction, pressedScale = 0.985f)
                        .clickable(
                            interactionSource = rowInteraction,
                            indication = androidx.compose.material3.ripple(),
                        ) {
                            when {
                                matches.size == 1 -> onPlayTrack(matches.first().id)
                                matches.size > 1 -> versionPickerSlot = displayTitle to matches
                                else -> onListenOnline(rawTrackTitle)
                            }
                        }
                        .padding(vertical = 11.dp)
                        .testTag("catalog_track_row_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "%02d".format(index + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (matches.isNotEmpty()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.width(30.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                                fontWeight = if (matches.isNotEmpty()) FontWeight.Medium else FontWeight.Normal,
                                color = if (matches.isNotEmpty()) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (hasOfficialMv) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.testTag("official_mv_badge_$index"),
                                ) {
                                    Text(
                                        text = "MV",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        // 仅在多版本本地文件或单曲已匹配且有多个版本时显示副标，彻底去掉冗余重复文字
                        if (matches.size > 1) {
                            Text(
                                text = strings.formatVersionsCount(matches.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (customMv != null) {
                        IconButton(
                            onClick = { onOpenMv(customMv.id) },
                            modifier = Modifier.size(34.dp).testTag("catalog_open_custom_mv_$index"),
                        ) {
                            Icon(
                                Icons.Rounded.Movie,
                                contentDescription = strings.playLinkedMv,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (matches.isEmpty()) {
                        IconButton(
                            onClick = { onListenOnline(rawTrackTitle) },
                            modifier = Modifier.size(34.dp).testTag("catalog_listen_online_$index"),
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = strings.listenOnline,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    } else {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = strings.play,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp).size(20.dp),
                        )
                    }
                    Box {
                        IconButton(onClick = { rowMenuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = strings.moreActions, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = rowMenuExpanded, onDismissRequest = { rowMenuExpanded = false }) {
                            if (matches.size > 1) {
                                DropdownMenuItem(
                                    text = { Text(strings.chooseLocalVersion) },
                                    onClick = {
                                        rowMenuExpanded = false
                                        versionPickerSlot = displayTitle to matches
                                    },
                                )
                            }
                            if (matches.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text(strings.excludeMatchAction) },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onExcludeMatch(matches.first().id, rawTrackTitle)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.restoreAutoMatchAction) },
                                    onClick = {
                                        rowMenuExpanded = false
                                        onRestoreAutoMatch(matches.first().id)
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.listenOnline) },
                                onClick = {
                                    rowMenuExpanded = false
                                    onListenOnline(rawTrackTitle)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (customMv != null) strings.unbindCustomMvAction else strings.bindCustomMvAction) },
                                onClick = {
                                    rowMenuExpanded = false
                                    if (customMv != null) onBindMv(rawTrackTitle, null) else mvBindSlot = rawTrackTitle
                                },
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        }
    }

    // C06: Multi-version local file selector
    versionPickerSlot?.let { (slotTitle, candidates) ->
        AlertDialog(
            onDismissRequest = { versionPickerSlot = null },
            title = { Text("${strings.chooseLocalVersion} · $slotTitle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    candidates.forEach { candidate ->
                        OutlinedButton(
                            onClick = {
                                versionPickerSlot = null
                                onPlayTrack(candidate.id)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${candidate.title} · ${candidate.artist}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { versionPickerSlot = null }) { Text(strings.cancel) } },
        )
    }

    // C10: Add entire release's matched local tracks to playlist
    if (showAddToPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showAddToPlaylistDialog = false },
            title = { Text(strings.addAlbumToPlaylist) },
            text = {
                if (state.playlists.isEmpty()) {
                    Text(strings.playlistsEmptyTitle)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.playlists.forEach { pl ->
                            OutlinedButton(
                                onClick = {
                                    showAddToPlaylistDialog = false
                                    onAddReleaseToPlaylist(pl.id)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${pl.name} (${pl.trackIds.size})")
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddToPlaylistDialog = false }) { Text(strings.cancel) } },
        )
    }

    // C12: Bind custom local MV to catalog track
    mvBindSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { mvBindSlot = null },
            title = { Text("${strings.bindCustomMvAction} · ${CatalogData.displayCatalogTitle(slot)}") },
            text = {
                if (state.mvItems.isEmpty()) {
                    Text(strings.mvEmptyTitle)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.mvItems.forEach { mv ->
                            OutlinedButton(
                                onClick = {
                                    mvBindSlot = null
                                    onBindMv(slot, mv.id)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(mv.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { mvBindSlot = null }) { Text(strings.cancel) } },
        )
    }
}
