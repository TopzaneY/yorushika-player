package com.yorushika.player.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.yorushika.player.R
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.GreetingSlot
import com.yorushika.player.core.HomeCarouselTools
import com.yorushika.player.core.HomeTools
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.LyricBookmark
import com.yorushika.player.core.PlayerUiState
import com.yorushika.player.core.SecondaryDestination
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.core.YorushikaRelease
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.blur
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.yorushika.player.ui.components.pressBounce
import com.yorushika.player.ui.components.SquareCoverArtwork
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: PlayerUiState,
    onImportAudio: () -> Unit,
    onOpenCatalogRelease: (YorushikaRelease) -> Unit,
    onPlayTrack: (String) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSecondary: (SecondaryDestination) -> Unit = {},
    onPlayBookmark: (LyricBookmark) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var quote by remember(state.bookmarks) { mutableIntStateOf(0) }
    var preview by remember { mutableStateOf<YorushikaRelease?>(null) }

    // 定期刷新顶栏时间与问候语
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = LocalDateTime.now()
                withContext(Dispatchers.Default) { delay(60_000) }
            }
        }
    }

    // 多个歌词书签时自动轮播「留住的一句」
    LaunchedEffect(lifecycle, state.bookmarks.size) {
        if (state.bookmarks.size > 1) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                withContext(Dispatchers.Default) { delay(HomeTools.QUOTE_ROTATE_MS) }
                quote = HomeTools.nextQuoteIndex(quote, state.bookmarks.size)
            }
        }
    }

    val slides = remember(state.hiddenHomeCoverIds, state.customHomeCovers, state.appLanguage) {
        HomeCarouselTools.buildSlides(
            hiddenIds = state.hiddenHomeCoverIds,
            customCovers = state.customHomeCovers,
            officialLabel = strings.officialCoverTag,
            customLabelFormatter = strings.customCoverLabel,
        )
    }
    var slideIndex by remember(slides.size) { mutableIntStateOf(0) }
    LaunchedEffect(lifecycle, slides.size, state.homeCoverCarouselEnabled) {
        if (state.homeCoverCarouselEnabled && slides.size > 1) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    withContext(Dispatchers.Default) { delay(HomeCarouselTools.ROTATE_INTERVAL_MS) }
                    slideIndex = (slideIndex + 1) % slides.size
                }
            }
        }
    }

    val date = remember(now, state.appLanguage) { HomeTools.formatDate(now.toLocalDate(), state.appLanguage) }
    val greeting = when (HomeTools.greetingSlot(now.hour)) {
        GreetingSlot.MORNING -> strings.greetingMorning
        GreetingSlot.NOON -> strings.greetingNoon
        GreetingSlot.AFTERNOON -> strings.greetingAfternoon
        GreetingSlot.EVENING -> strings.greetingEvening
        GreetingSlot.LATE_NIGHT -> strings.greetingLateNight
    }

    preview?.let { release ->
        Dialog(onDismissRequest = { preview = null }) {
            SquareCoverArtwork(
                release.coverUrl,
                release.coverKey,
                release.title,
                Modifier.fillMaxWidth().aspectRatio(1f).testTag("home_preview").clickable { preview = null },
                maxSizePx = 1024,
            )
        }
    }

    val pagePadding = 16.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_home"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. 顶栏：头像/昵称 + 沉浸场景图标入口 + 搜索图标（收口在一行，去掉通栏空按钮）
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pagePadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    Modifier
                        .clickable { onOpenSecondary(SecondaryDestination.PROFILE) }
                        .padding(end = 10.dp, top = 2.dp, bottom = 2.dp)
                        .testTag("home_open_profile"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape),
                    ) {
                        if (state.userAvatarUri.isNotBlank()) {
                            SquareCoverArtwork(
                                coverUrl = state.userAvatarUri,
                                fallbackCoverKey = null,
                                contentDescription = state.userDisplayName,
                                modifier = Modifier.fillMaxSize(),
                                maxSizePx = 192,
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
                    Spacer(Modifier.width(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val displayName = state.userDisplayName.ifBlank { "Yorushika" }
                        // 默认名称使用 PC 端同款手写艺术字（已裁掉透明边距并左对齐）
                        if (displayName.equals("Yorushika", ignoreCase = true)) {
                            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                            Image(
                                painter = painterResource(
                                    if (isDark) R.drawable.wordmark_yorushika_light else R.drawable.wordmark_yorushika_ink,
                                ),
                                contentDescription = "Yorushika",
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                modifier = Modifier.height(28.dp),
                            )
                        } else {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$greeting · $date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val hasOnlineConnected = state.onlineAccounts.values.any { it.connected }
                    val onlineTint = if (hasOnlineConnected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenSecondary(SecondaryDestination.ONLINE) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("home_open_online"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = strings.onlineSources,
                                tint = onlineTint,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = strings.studio.onlineShort,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.4.sp,
                                ),
                                color = onlineTint,
                                maxLines = 1,
                            )
                        }
                        if (hasOnlineConnected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                            )
                        }
                    }
                    IconButton(
                        onClick = { onOpenSecondary(SecondaryDestination.IMMERSIVE) },
                        modifier = Modifier.testTag("home_open_immersive"),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = strings.studio.scene,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { onOpenSecondary(SecondaryDestination.SEARCH) },
                        modifier = Modifier.testTag("home_search"),
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = strings.homeSearchLabel)
                    }
                }
            }
        }

        // 2. 月步主题专属诗意横卡（对照 PC 端构图：左侧标题与足迹，右侧少女与竖排题字留白）
        if (state.themePreset == ThemePreset.TSUKI) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pagePadding)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenSecondary(SecondaryDestination.IMMERSIVE) },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "月を歩いている",
                                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "绘本足迹 · ${state.creative.moonWalked.size} / 15",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "轻触进入横屏沉浸漫步 →",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Image(
                                painterResource(R.drawable.scene_moon_girl),
                                null,
                                Modifier.height(118.dp),
                                contentScale = ContentScale.Fit,
                            )
                            Image(
                                painterResource(R.drawable.scene_moon_title),
                                strings.studio.moon,
                                Modifier.height(104.dp).width(30.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                }
            }
        }

        // 3. 1:1 完整封面轮播（HorizontalPager + 高斯模糊同色氛围底图 + 底部动态分点指示器）
        item {
            val scope = rememberCoroutineScope()
            val showCarousel = state.homeCoverCarouselEnabled && slides.isNotEmpty()
            val pagerState = rememberPagerState(
                initialPage = slideIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0)),
                pageCount = { if (showCarousel) slides.size else 1 },
            )
            // 自动轮播与 Pager 双向同步
            LaunchedEffect(lifecycle, slides.size, showCarousel) {
                if (showCarousel && slides.size > 1) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        while (true) {
                            withContext(Dispatchers.Default) { delay(HomeCarouselTools.ROTATE_INTERVAL_MS) }
                            val next = (pagerState.currentPage + 1) % slides.size
                            pagerState.animateScrollToPage(next)
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = pagePadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showCarousel) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_cover_carousel"),
                    ) { page ->
                        val activeSlide = slides[page]
                        val heroInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .pressBounce(heroInteraction, pressedScale = 0.98f)
                                .clickable(
                                    interactionSource = heroInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                ) {
                                    activeSlide.releaseId?.let { rid ->
                                        CatalogData.releases.firstOrNull { it.id == rid }?.let(onOpenCatalogRelease)
                                    } ?: onOpenSecondary(SecondaryDestination.PROFILE)
                                },
                        ) {
                            // 同图高斯模糊氛围底图 + 暗色遮罩，避免 1:1 封面被横裁切
                            SquareCoverArtwork(
                                coverUrl = activeSlide.imageUri.ifBlank { activeSlide.remoteUrl },
                                fallbackCoverKey = activeSlide.coverKey,
                                contentDescription = null,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(28.dp),
                                maxSizePx = 256,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.32f),
                                            0.5f to Color.Black.copy(alpha = 0.48f),
                                            1.0f to Color.Black.copy(alpha = 0.62f),
                                        ),
                                    ),
                            )
                            // 前景：完整 1:1 正方形专辑封面 + 右侧清晰标题与元数据
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .shadow(elevation = 8.dp, shape = RoundedCornerShape(8.dp))
                                        .clip(RoundedCornerShape(8.dp)),
                                ) {
                                    SquareCoverArtwork(
                                        coverUrl = activeSlide.imageUri.ifBlank { activeSlide.remoteUrl },
                                        fallbackCoverKey = activeSlide.coverKey,
                                        contentDescription = activeSlide.title,
                                        modifier = Modifier.fillMaxSize(),
                                        maxSizePx = 512,
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = activeSlide.title,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            lineHeight = 26.sp,
                                            letterSpacing = (-0.3).sp,
                                        ),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (activeSlide.subtitle.isNotBlank()) {
                                        Text(
                                            text = activeSlide.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = strings.homeCarouselManage,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.70f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onOpenSecondary(SecondaryDestination.PROFILE) }
                                            .padding(vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 卡片下方居中分点指示器（当前页动态拉长）
                    if (slides.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(slides.size) { index ->
                                val selected = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (selected) 18.dp else 6.dp,
                                    animationSpec = tween(220),
                                    label = "carousel_dot_width",
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                                            },
                                        )
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        },
                                )
                            }
                        }
                    }
                }

                // 常用主操作：并排等高，视觉干净克制
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onImportAudio,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("home_import_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.importAudio, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenFavorites,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("home_favorites_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${strings.favorites} (${state.likedTracks.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 4. 轻量快捷入口：单行横向芯片（替代原先臃肿的 3 格统计卡 + 2x2 大方块）
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = pagePadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    QuickNavChip(
                        icon = Icons.Rounded.AutoStories,
                        label = strings.storyTimeline,
                        badge = state.unlockedChapterIds.size.takeIf { it > 0 }?.toString(),
                        onClick = { onOpenSecondary(SecondaryDestination.STORY) },
                        testTag = "home_open_story",
                    )
                }
                item {
                    QuickNavChip(
                        icon = Icons.Rounded.Collections,
                        label = strings.galleryTitle,
                        badge = state.galleryItems.size.takeIf { it > 0 }?.toString(),
                        onClick = { onOpenSecondary(SecondaryDestination.GALLERY) },
                        testTag = "home_open_gallery",
                    )
                }
                item {
                    QuickNavChip(
                        icon = Icons.Rounded.VideoLibrary,
                        label = strings.mvLibrary,
                        badge = state.mvItems.size.takeIf { it > 0 }?.toString(),
                        onClick = { onOpenSecondary(SecondaryDestination.MV) },
                        testTag = "home_open_mv",
                    )
                }
                item {
                    QuickNavChip(
                        icon = Icons.Rounded.Headphones,
                        label = "一起听",
                        badge = null,
                        onClick = { onOpenSecondary(SecondaryDestination.TOGETHER) },
                        testTag = "home_open_together",
                    )
                }
            }
        }

        // 5. 夜鹿作品选集（上移至首屏核心视觉区，去除冗余外框卡片，全幅出血横向滚动）
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pagePadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.featuredReleases,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${CatalogData.releases.size} ${strings.statReleases}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = pagePadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(CatalogData.releases, key = { it.id }) { release ->
                        val active = state.currentTrack?.releaseId == release.id
                        val primary = MaterialTheme.colorScheme.primary
                        val itemInteraction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(148.dp)
                                .pressBounce(itemInteraction, pressedScale = 0.96f)
                                .combinedClickable(
                                    interactionSource = itemInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { onOpenCatalogRelease(release) },
                                    onLongClick = { preview = release },
                                )
                                .testTag("home_release_${release.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(148.dp)
                                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(if (active) Modifier.border(2.dp, primary, RoundedCornerShape(8.dp)) else Modifier),
                            ) {
                                SquareCoverArtwork(
                                    release.coverUrl,
                                    release.coverKey,
                                    release.title,
                                    Modifier.fillMaxSize(),
                                )
                                if (active) {
                                    Text(
                                        strings.nowPlayingBadge,
                                        Modifier
                                            .align(Alignment.BottomStart)
                                            .background(primary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = release.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${release.year} · ${release.tracks.size} ${strings.unitTracksShort}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 6. 最近播放 / 开始收藏
        item {
            val hasRecentPlayed = state.recentPlayedTracks.isNotEmpty()
            Text(
                text = when {
                    state.tracks.isEmpty() -> strings.startCollection
                    hasRecentPlayed -> strings.recentlyPlayedTitle
                    else -> strings.recentlyAdded
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(horizontal = pagePadding)
                    .testTag("home_recent_section_title"),
            )
        }

        if (state.tracks.isEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pagePadding)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                        .clickable { onImportAudio() }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = strings.homeEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val recentList = state.recentPlayedTracks.ifEmpty { state.tracks.takeLast(6).reversed() }
            items(recentList, key = { it.id }) { track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = pagePadding)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlayTrack(track.id) }
                        .padding(vertical = 6.dp)
                        .testTag("home_recent_track_${track.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rel = track.releaseId?.let { id -> CatalogData.releases.firstOrNull { it.id == id } }
                    SquareCoverArtwork(
                        coverUrl = track.coverUrl.ifBlank { rel?.coverUrl.orEmpty() },
                        fallbackCoverKey = rel?.coverKey,
                        contentDescription = track.title,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        maxSizePx = 192,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (track.playCount > 0) {
                                "${track.artist} · ${strings.formatPlayCount(track.playCount)}"
                            } else {
                                track.artist
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = strings.play,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // 7. 留住的一句：下沉至页面末尾作为安静的尾声诗行，不抢首屏专辑封面焦点
        item {
            val bookmark = state.bookmarks.getOrNull(quote)
            val defaultRelease = remember { CatalogData.releases.first { it.id == HomeTools.DEFAULT_QUOTE_RELEASE_ID } }
            val lineText = bookmark?.lineText ?: HomeTools.DEFAULT_QUOTE_TEXT
            val metaText = bookmark?.let { "${it.trackTitle} · ${HomeTools.formatQuoteTime(it.timeMs)}" }
                ?: "${HomeTools.DEFAULT_QUOTE_TRACK} · ${HomeTools.DEFAULT_QUOTE_TIME}"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (bookmark != null) onPlayBookmark(bookmark)
                        else onOpenCatalogRelease(defaultRelease)
                    }
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .testTag("home_bookmark_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                )
                Text(
                    text = "「$lineText」",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.86f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.bookmarksTitle} (${state.bookmarks.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                        modifier = Modifier
                            .testTag("home_open_bookmarks")
                            .clickable { onOpenSecondary(SecondaryDestination.BOOKMARKS) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    if (state.bookmarks.size > 1) {
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        )
                        Text(
                            text = strings.quoteNext,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { quote = HomeTools.nextQuoteIndex(quote, state.bookmarks.size) }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 首页轻量快捷入口芯片，用于替代大面积堆叠方块。
 */
@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    badge: String?,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        border = androidx.compose.foundation.BorderStroke(
            width = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (!badge.isNullOrBlank()) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
