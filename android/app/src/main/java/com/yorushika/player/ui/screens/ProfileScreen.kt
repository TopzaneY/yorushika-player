package com.yorushika.player.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorushika.player.R
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.CollectionProgress
import com.yorushika.player.core.CollectionScope
import com.yorushika.player.core.HomeCarouselTools
import com.yorushika.player.core.LibraryTools
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.SecondaryDestination
import com.yorushika.player.ui.components.SquareCoverArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProfileScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onPickAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onSetDisplayName: (String) -> Unit,
    onToggleCarousel: (Boolean) -> Unit,
    onToggleOfficialCover: (String) -> Unit,
    onPickCustomHomeCovers: () -> Unit,
    onMoveCustomHomeCover: (String, Int) -> Unit,
    onRemoveCustomHomeCover: (String) -> Unit,
    onResetHomeCovers: () -> Unit,
    onOpenSecondary: (SecondaryDestination) -> Unit,
) {
    val s = LocalAppStrings.current
    var editingName by remember { mutableStateOf(false) }
    val bandProgress by produceState<CollectionProgress?>(
        null,
        state.tracks,
        state.missingTrackIds,
        state.manualCatalogAssignments,
        state.catalogExclusions,
    ) {
        value = withContext(Dispatchers.Default) {
            LibraryTools.collectionProgress(
                state.tracks,
                CollectionScope.BAND,
                state.missingTrackIds,
                state.manualCatalogAssignments,
                state.catalogExclusions,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_profile"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                }
                Text(s.profileTitle, style = MaterialTheme.typography.titleLarge)
            }
        }

        // User avatar + nickname header card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPickAvatar)
                                .testTag("profile_avatar"),
                        ) {
                            if (state.userAvatarUri.isNotBlank()) {
                                SquareCoverArtwork(
                                    coverUrl = state.userAvatarUri,
                                    fallbackCoverKey = null,
                                    contentDescription = state.userDisplayName,
                                    modifier = Modifier.fillMaxSize(),
                                    maxSizePx = 256,
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.ic_elma),
                                    contentDescription = state.userDisplayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = state.userDisplayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                IconButton(
                                    onClick = { editingName = true },
                                    modifier = Modifier.testTag("profile_edit_name"),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = s.editNicknameTitle, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "${state.tracks.size} ${s.statTracks} · ${state.likedTracks.size} ${s.favorites} · ${state.playlists.size} ${s.statPlaylists}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickAvatar, modifier = Modifier.testTag("profile_change_avatar")) {
                            Text(s.changeAvatarAction)
                        }
                        if (state.userAvatarUri.isNotBlank()) {
                            OutlinedButton(onClick = onResetAvatar, modifier = Modifier.testTag("profile_reset_avatar")) {
                                Text(s.resetAvatarAction)
                            }
                        }
                    }
                }
            }
        }

        // Personal statistics & quick links
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ProfileStatBox(
                            label = s.collectionScopeBand,
                            value = bandProgress?.let { "${it.collected}/${it.total}" } ?: "...",
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatBox(
                            label = s.storyTimeline,
                            value = "${state.unlockedChapterIds.size}/10",
                            modifier = Modifier.weight(1f),
                        )
                        ProfileStatBox(
                            label = s.bookmarksTitle,
                            value = "${state.bookmarks.size}",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onOpenSecondary(SecondaryDestination.BOOKMARKS) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(s.bookmarksTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onOpenSecondary(SecondaryDestination.ONLINE) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("${s.onlineLinksTitle} (${state.savedOnlineLinks.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 首页封面轮播管理（默认收起成一行摘要，点击后再展开详细列表，不再喧宾夺主）
        item {
            var carouselExpanded by remember { mutableStateOf(false) }
            val officialShownCount = HomeCarouselTools.officialFeaturedReleaseIds.count { it !in state.hiddenHomeCoverIds }
            val totalCarouselCount = officialShownCount + state.customHomeCovers.size
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_carousel_section"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { carouselExpanded = !carouselExpanded }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.homeCarouselTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "已选 $totalCarouselCount 张 · ${if (carouselExpanded) "点击收起" else "点击管理封面"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = state.homeCoverCarouselEnabled,
                            onCheckedChange = onToggleCarousel,
                            modifier = Modifier.testTag("profile_carousel_switch"),
                        )
                        val chevronRotation by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (carouselExpanded) 180f else 0f,
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 260,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing,
                            ),
                            label = "carousel_chevron",
                        )
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .size(22.dp)
                                .graphicsLayer { rotationZ = chevronRotation },
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = carouselExpanded,
                        enter = androidx.compose.animation.expandVertically(
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 300,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing,
                            ),
                            expandFrom = Alignment.Top,
                        ) + androidx.compose.animation.fadeIn(
                            animationSpec = androidx.compose.animation.core.tween(220),
                        ),
                        exit = androidx.compose.animation.shrinkVertically(
                            animationSpec = androidx.compose.animation.core.tween(
                                durationMillis = 240,
                                easing = androidx.compose.animation.core.FastOutSlowInEasing,
                            ),
                            shrinkTowards = Alignment.Top,
                        ) + androidx.compose.animation.fadeOut(
                            animationSpec = androidx.compose.animation.core.tween(160),
                        ),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onPickCustomHomeCovers,
                                    enabled = state.customHomeCovers.size < HomeCarouselTools.MAX_CUSTOM_COVERS,
                                    modifier = Modifier.testTag("profile_add_custom_cover"),
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.homeCarouselAddPhoto)
                                }
                                OutlinedButton(
                                    onClick = onResetHomeCovers,
                                    modifier = Modifier.testTag("profile_reset_carousel"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.homeCarouselReset)
                                }
                            }

                            if (state.customHomeCovers.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                                state.customHomeCovers.forEachIndexed { idx, cover ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        SquareCoverArtwork(
                                            coverUrl = cover.imageUri,
                                            fallbackCoverKey = null,
                                            contentDescription = cover.title,
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                                            maxSizePx = 192,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = cover.title.ifBlank { s.customCoverLabel(idx + 1) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onMoveCustomHomeCover(cover.id, -1) },
                                            enabled = idx > 0,
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = s.moveUp, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveCustomHomeCover(cover.id, 1) },
                                            enabled = idx < state.customHomeCovers.lastIndex,
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = s.moveDown, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onRemoveCustomHomeCover(cover.id) },
                                            modifier = Modifier.testTag("profile_remove_cover_${cover.id}"),
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = s.delete, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                            HomeCarouselTools.officialFeaturedReleaseIds.forEach { releaseId ->
                                val rel = CatalogData.releases.firstOrNull { it.id == releaseId } ?: return@forEach
                                val shown = releaseId !in state.hiddenHomeCoverIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleOfficialCover(releaseId) }
                                        .padding(vertical = 4.dp, horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SquareCoverArtwork(
                                        coverUrl = rel.coverUrl,
                                        fallbackCoverKey = rel.coverKey,
                                        contentDescription = rel.title,
                                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                                        maxSizePx = 192,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rel.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${rel.releaseDate} · ${s.officialCoverTag}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Checkbox(checked = shown, onCheckedChange = { onToggleOfficialCover(releaseId) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingName) {
        var draft by remember { mutableStateOf(state.userDisplayName) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable { editingName = false },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(s.editNicknameTitle, style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { editingName = false }) { Text(s.cancel) }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = {
                            onSetDisplayName(draft)
                            editingName = false
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.testTag("profile_name_save"),
                    ) { Text(s.saveAction) }
                }
            }
        }
    }
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
