package com.yorushika.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yorushika.player.core.BookshelfCategory
import com.yorushika.player.core.BookshelfEntry
import com.yorushika.player.core.BookshelfViewMode
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.StoryData
import com.yorushika.player.ui.components.SquareCoverArtwork
import com.yorushika.player.ui.components.pressBounce

/**
 * 物语时间线 & n-buna 书架：
 * 时间线采用「左轴编年史 + 书信日记排版 + 可展开信笺」设计，区别于作品目录的封面卡片列表。
 */
@Composable
fun StoryScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onToggleSkipLock: () -> Unit,
    onResetProgress: () -> Unit = {},
    onPersonalStories: () -> Unit = {},
    onInterviews: () -> Unit = {},
    onOpenRelease: (String) -> Unit,
    onPlaySong: (String, String?) -> Unit = { _, _ -> },
) {
    val strings = LocalAppStrings.current
    var activeSection by remember { mutableStateOf(0) } // 0 = 物语时间线, 1 = n-buna 书架
    var showResetConfirm by remember { mutableStateOf(false) }
    // 默认展开最新/第一章已解锁章节，支持点击自由展开或收起阅读信笺
    var expandedIds by remember {
        mutableStateOf(
            setOfNotNull(StoryData.chapters.firstOrNull()?.id),
        )
    }

    // 书架筛选
    var shelfCategory by remember { mutableStateOf(BookshelfCategory.ALL) }
    var shelfViewMode by remember { mutableStateOf(BookshelfViewMode.CARDS) }
    var shelfQuery by remember { mutableStateOf("") }
    var activeBook by remember { mutableStateOf<BookshelfEntry?>(null) }
    // 点击章节后打开独立「篇章信笺详情」弹窗（对齐 PC 端故事阅读体验）
    var activeChapter by remember { mutableStateOf<com.yorushika.player.core.StoryChapter?>(null) }

    val filteredBooks = remember(shelfCategory, shelfQuery) {
        val q = shelfQuery.trim().lowercase()
        StoryData.bookshelfEntries.filter { entry ->
            (shelfCategory == BookshelfCategory.ALL || entry.category == shelfCategory) &&
                (q.isEmpty() ||
                    entry.bookTitle.lowercase().contains(q) ||
                    entry.originalTitle.lowercase().contains(q) ||
                    entry.author.lowercase().contains(q) ||
                    entry.songTitle.lowercase().contains(q) ||
                    entry.albumTitle.lowercase().contains(q) ||
                    entry.synopsis.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_story"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
    ) {
        // 顶部收口区：统一 headlineMedium 大标题 + 无边框下划线 Tab
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("story_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                    Text(
                        text = if (activeSection == 0) strings.storyTabTimeline else strings.storyTabBookshelf,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }

                // 无边框下划线 Tab：时间线 / n-buna 书架
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    StoryUnderlineTab(
                        label = "${strings.storyTabTimeline} · ${StoryData.chapters.size}",
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        testTag = "story_tab_timeline",
                    )
                    StoryUnderlineTab(
                        label = "${strings.storyTabBookshelf} · ${StoryData.bookshelfEntries.size}",
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        testTag = "story_tab_bookshelf",
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                // 轻巧辅助栏：进度 + 个人故事/访谈 + 锁定/重置（彻底解放顶部主标题行）
                if (activeSection == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "已点亮 ${state.unlockedChapterIds.size} / ${StoryData.chapters.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = strings.studio.story,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(onClick = onPersonalStories),
                                )
                                Text(
                                    text = strings.studio.interviews,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable(onClick = onInterviews),
                                )
                                IconButton(
                                    onClick = onToggleSkipLock,
                                    modifier = Modifier.size(28.dp).testTag("story_skip_lock"),
                                ) {
                                    Icon(
                                        imageVector = if (state.skipStoryLock) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                        contentDescription = if (state.skipStoryLock) strings.storyAllShown else strings.storySkipLock,
                                        tint = if (state.skipStoryLock) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { showResetConfirm = true },
                                    enabled = state.unlockedChapterIds.isNotEmpty(),
                                    modifier = Modifier.size(28.dp).testTag("story_reset_progress"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = strings.storyResetProgress, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                        // 纤细的 451°F 隐藏主题解锁提示条
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (state.theme451Unlocked) Color(0xFF3E181A)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("story_451_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (state.theme451Unlocked) Color(0xFFE64A4F) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.theme451Unlocked) strings.storyTheme451UnlockedBadge else strings.storyTheme451LockedHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.theme451Unlocked) Color(0xFFFFDAD9) else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = strings.bookshelfSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = shelfViewMode == BookshelfViewMode.CARDS,
                                onClick = { shelfViewMode = BookshelfViewMode.CARDS },
                                label = { Text(strings.bookshelfViewCards) },
                                modifier = Modifier.testTag("bookshelf_view_cards"),
                            )
                            FilterChip(
                                selected = shelfViewMode == BookshelfViewMode.SPINES,
                                onClick = { shelfViewMode = BookshelfViewMode.SPINES },
                                label = { Text(strings.bookshelfViewSpines) },
                                modifier = Modifier.testTag("bookshelf_view_spines"),
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BookshelfCategory.entries) { cat ->
                                FilterChip(
                                    selected = shelfCategory == cat,
                                    onClick = { shelfCategory = cat },
                                    label = { Text(strings.bookshelfCategoryLabel(cat)) },
                                    modifier = Modifier.testTag("bookshelf_cat_${cat.name}"),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = shelfQuery,
                            onValueChange = { shelfQuery = it },
                            placeholder = { Text(strings.bookshelfSearchHint) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bookshelf_search_input"),
                        )
                    }
                }
            }
        }

        // 左轴编年史 + 信笺手记（不再用大圆角作品卡片堆叠）
        if (activeSection == 0) {
            itemsIndexed(StoryData.chapters, key = { _, ch -> ch.id }) { idx, chapter ->
                val unlocked = state.skipStoryLock || chapter.id in state.unlockedChapterIds
                val stamp = state.storyUnlockRecords[chapter.id]
                val release = CatalogData.releases.firstOrNull { it.id == chapter.releaseId }
                val isExpanded = unlocked && chapter.id in expandedIds
                val isLast = idx == StoryData.chapters.lastIndex
                val primary = MaterialTheme.colorScheme.primary
                val rowInteraction = remember { MutableInteractionSource() }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(horizontal = 16.dp)
                        .testTag("story_chapter_${chapter.id}"),
                ) {
                    // 左侧贯穿时间轴：节点圆点 + 竖线
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(24.dp)
                            .fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .size(if (unlocked) 12.dp else 10.dp)
                                .clip(CircleShape)
                                .background(if (unlocked) primary else Color.Transparent)
                                .border(
                                    width = if (unlocked) 0.dp else 1.5.dp,
                                    color = if (unlocked) primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                    shape = CircleShape,
                                ),
                        )
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .weight(1f)
                                    .padding(vertical = 4.dp)
                                    .background(
                                        if (unlocked) primary.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
                                    ),
                            )
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    // 右侧书信/编年史正文区域（无大灰块框，直接排印在纸面上）
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 26.dp)
                            .pressBounce(rowInteraction, pressedScale = 0.99f)
                            .clickable(
                                interactionSource = rowInteraction,
                                indication = null,
                            ) {
                                activeChapter = chapter
                            },
                    ) {
                        // 年代印记 + 解锁状态 + 展开箭头
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = chapter.era,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = if (unlocked) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!unlocked) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = strings.storyLocked,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else {
                                    Icon(
                                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp),
                            color = if (unlocked) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.68f),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = chapter.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        )

                        if (stamp != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${strings.storyUnlockedByPrefix}《${stamp.triggerSongTitle}》 · ${stamp.unlockedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = primary.copy(alpha = 0.85f),
                            )
                        }

                        if (!unlocked) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "播放 ${chapter.keyTracks.take(2).joinToString(" / ") { "《$it》" }} 点亮",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // 已解锁章节可平滑展开/收起：信笺正文 + 左竖线斜体书信摘录 + 轻巧专辑引用条
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = fadeIn(tween(220)) + expandVertically(tween(260)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(200)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = chapter.summary,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
                                )
                                // 艾米 / 艾尔玛书信摘录样式
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(36.dp)
                                            .background(primary.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = chapter.letterExcerpt,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 21.sp,
                                        ),
                                        color = primary,
                                    )
                                }
                                if (chapter.additionalNote.isNotBlank()) {
                                    Text(
                                        text = chapter.additionalNote,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (chapter.cautionNote.isNotBlank()) {
                                    Text(
                                        text = chapter.cautionNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    )
                                }
                                // 专辑封面退居为安静的底部关联条，突出故事本身
                                if (release != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenRelease(chapter.releaseId) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            SquareCoverArtwork(
                                                coverUrl = release.coverUrl,
                                                fallbackCoverKey = release.coverKey,
                                                contentDescription = release.title,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                maxSizePx = 128,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = release.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = release.releaseDate,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                tint = primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        } else if (shelfViewMode == BookshelfViewMode.SPINES) {
            items(filteredBooks, key = { "spine_${it.id}" }) { entry ->
                val spineColor = Color(entry.spineColorHex)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = spineColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clickable { activeBook = entry }
                        .testTag("bookshelf_spine_${entry.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.no} · ${entry.bookTitle}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFFAF6F0),
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${entry.author}  ·  ♫ ${entry.songTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFEAE2D6),
                            )
                        }
                        Text(
                            text = entry.albumTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDCD3C6),
                        )
                    }
                }
            }
        } else {
            items(filteredBooks, key = { "card_${it.id}" }) { entry ->
                val release = CatalogData.releases.firstOrNull { it.id == entry.releaseId }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { activeBook = entry }
                        .testTag("bookshelf_card_${entry.id}"),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(126.dp)
                                .background(Color(entry.spineColorHex)),
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            SquareCoverArtwork(
                                coverUrl = entry.coverUrl.ifBlank { release?.coverUrl },
                                fallbackCoverKey = release?.coverKey,
                                contentDescription = entry.bookTitle,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                maxSizePx = 256,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${entry.no} · ${strings.bookshelfCategoryLabel(entry.category)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = entry.bookTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${entry.author} · ${entry.originalTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = entry.lyricExcerpt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 重置进度确认弹窗（保留已永久解锁的 451 主题）
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.storyResetConfirmTitle) },
            text = { Text(strings.storyResetConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("story_confirm_reset"),
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancel) }
            },
        )
    }

    // 篇章信笺详情弹窗（对齐 PC 端故事详情阅读体验：完整正文 + 信笺摘录 + 关键曲目直达点播 + 关联专辑入口）
    activeChapter?.let { ch ->
        val unlocked = state.skipStoryLock || ch.id in state.unlockedChapterIds
        val stamp = state.storyUnlockRecords[ch.id]
        val release = CatalogData.releases.firstOrNull { it.id == ch.releaseId }
        AlertDialog(
            onDismissRequest = { activeChapter = null },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ch.era,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(ch.title, style = MaterialTheme.typography.headlineSmall)
                    Text(ch.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(380.dp),
                ) {
                    if (stamp != null) {
                        item {
                            Text(
                                text = "${strings.storyUnlockedByPrefix}《${stamp.triggerSongTitle}》 · ${stamp.unlockedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (unlocked) {
                        item {
                            Text(
                                text = ch.summary,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        if (ch.letterExcerpt.isNotBlank()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(36.dp)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), RoundedCornerShape(2.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = ch.letterExcerpt,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic, lineHeight = 21.sp),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        if (ch.additionalNote.isNotBlank()) {
                            item {
                                Text(
                                    text = ch.additionalNote,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (ch.cautionNote.isNotBlank()) {
                            item {
                                Text(
                                    text = ch.cautionNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                )
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "本篇章尚未点亮。聆听以下任意关联曲目即可解锁完整信笺与考据。",
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // 关键曲目列表：支持直接点击播放（或播放解锁本篇）
                    if (ch.keyTracks.isNotEmpty()) {
                        item {
                            Text(
                                text = "关联曲目",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(ch.keyTracks) { trackTitle ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        activeChapter = null
                                        onPlaySong(trackTitle, ch.releaseId)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = trackTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (release != null) {
                        item {
                            OutlinedButton(
                                onClick = {
                                    activeChapter = null
                                    onOpenRelease(ch.releaseId)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("前往专辑《${release.title}》", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { activeChapter = null }) { Text(strings.close) }
            },
        )
    }

    // 书籍详情弹窗
    activeBook?.let { entry ->
        val release = CatalogData.releases.firstOrNull { it.id == entry.releaseId }
        AlertDialog(
            onDismissRequest = { activeBook = null },
            title = {
                Column {
                    Text(entry.no, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(entry.bookTitle, style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SquareCoverArtwork(
                            coverUrl = entry.coverUrl.ifBlank { release?.coverUrl },
                            fallbackCoverKey = release?.coverKey,
                            contentDescription = entry.bookTitle,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            maxSizePx = 256,
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(entry.author, style = MaterialTheme.typography.titleSmall)
                            Text(entry.originalTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("♫ ${entry.songTitle} · ${entry.albumTitle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = entry.lyricExcerpt,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(strings.bookshelfSynopsisTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(entry.synopsis, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                activeBook = null
                                onPlaySong(entry.songTitle, entry.releaseId)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bookshelf_listen_song"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.bookshelfListenSong, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                activeBook = null
                                onOpenRelease(entry.releaseId)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(strings.bookshelfOpenRelease, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { activeBook = null }) { Text(strings.close) }
            },
            modifier = Modifier.testTag("bookshelf_spread_dialog"),
        )
    }
}

@Composable
private fun StoryUnderlineTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            modifier = Modifier.padding(vertical = 10.dp),
        )
        Box(
            modifier = Modifier
                .width(if (selected) 24.dp else 0.dp)
                .height(2.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    RoundedCornerShape(1.dp),
                ),
        )
    }
}
