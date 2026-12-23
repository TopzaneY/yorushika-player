package com.yorushika.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import com.yorushika.player.ui.theme.AppFontMode
import com.yorushika.player.ui.theme.LocalAppFontMode
import com.yorushika.player.ui.theme.LocalOnChangeFontMode
import com.yorushika.player.ui.theme.LocalOnChangeTargetFps
import com.yorushika.player.ui.theme.LocalTargetFps
import com.yorushika.player.ui.theme.TARGET_FPS_OPTIONS
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import com.yorushika.player.online.ReleaseChecker
import com.yorushika.player.core.AppStringsCatalog
import com.yorushika.player.core.AppTab
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.LyricTrackType
import com.yorushika.player.core.SecondaryDestination
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.components.MiniPlayerBar
import com.yorushika.player.ui.components.ThemeAtmosphereOverlay
import com.yorushika.player.ui.components.YorushikaIntroOverlay
import com.yorushika.player.ui.screens.*
import com.yorushika.player.ui.screens.CatalogScreen
import com.yorushika.player.ui.screens.GalleryScreen
import com.yorushika.player.ui.screens.GlobalSearchScreen
import com.yorushika.player.ui.screens.HomeScreen
import com.yorushika.player.ui.screens.LibraryScreen
import com.yorushika.player.ui.screens.MvScreen
import com.yorushika.player.ui.screens.NowPlayingScreen
import com.yorushika.player.ui.screens.OnlineScreen
import com.yorushika.player.ui.screens.PlaylistsScreen
import com.yorushika.player.ui.screens.ProfileScreen
import com.yorushika.player.ui.screens.SettingsScreen
import com.yorushika.player.ui.screens.StoryScreen
import com.yorushika.player.ui.theme.YorushikaTheme

@Composable
fun YorushikaApp(
    controller: PlayerController,
    onRequestImportAudio: () -> Unit,
    onRequestImportLyrics: (LyricTrackType) -> Unit,
    onRequestImportFolder: () -> Unit = {},
    onRequestPickAvatar: () -> Unit = {},
    onRequestPickHomeCovers: () -> Unit = {},
    onRequestImportMvLyrics: (String, LyricTrackType) -> Unit = { _, _ -> },
    onRequestImportGalleryImage: () -> Unit = {},
    onRequestImportMv: () -> Unit = {},
    onExportLyricCard: (List<String>) -> Unit = {},
    asyncNetwork: Boolean = false,
) {
    val state by controller.state.collectAsState()
    LaunchedEffect(controller) {
        while (true) {
            kotlinx.coroutines.delay(2500)
            kotlinx.coroutines.withContext(Dispatchers.IO) { controller.pollRoom() }
        }
    }
    val context=LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(asyncNetwork){
        if(!asyncNetwork)return@LaunchedEffect
        val prefs=context.getSharedPreferences("release-check",android.content.Context.MODE_PRIVATE)
        val now=System.currentTimeMillis()
        if(now-prefs.getLong("last",0)<86400000)return@LaunchedEffect
        val latest=kotlinx.coroutines.withContext(Dispatchers.IO){ReleaseChecker.latestTag()}
        prefs.edit().putLong("last",now).apply()
        val current=runCatching{context.packageManager.getPackageInfo(context.packageName,0).versionName}.getOrNull()?:"0.1.7"
        if(latest!=null&&ReleaseChecker.isNewer(latest,current)){
            val labels=com.yorushika.player.core.AppStringsCatalog.forLanguage(controller.state.value.appLanguage).studio
            controller.notifyStatus(labels.latest+" · "+latest)
        }
    }
    val ioScope = rememberCoroutineScope()

    fun runNetwork(block: () -> Unit) {
        if (asyncNetwork) {
            ioScope.launch(Dispatchers.IO) { block() }
        } else {
            block()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val message = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message)
        controller.clearStatusMessage()
    }

    val canNavigateBack = state.nowPlayingOpen ||
        state.secondaryDestination != null ||
        (state.activeTab == AppTab.CATALOG && state.selectedReleaseId != null) ||
        (state.activeTab == AppTab.PLAYLISTS && state.selectedPlaylistId != null) ||
        state.activeTab != AppTab.HOME

    BackHandler(enabled = canNavigateBack) {
        when {
            state.nowPlayingOpen -> controller.openNowPlaying(false)
            state.secondaryDestination != null -> controller.openSecondary(null)
            state.activeTab == AppTab.CATALOG && state.selectedReleaseId != null -> controller.selectRelease(null)
            state.activeTab == AppTab.PLAYLISTS && state.selectedPlaylistId != null -> controller.selectPlaylist(null)
            state.activeTab != AppTab.HOME -> controller.selectTab(AppTab.HOME)
        }
    }

    val strings = AppStringsCatalog.forLanguage(state.appLanguage)
    val fontPrefs = remember(context) {
        context.getSharedPreferences("appearance-prefs", android.content.Context.MODE_PRIVATE)
    }
    var fontMode by remember {
        mutableStateOf(AppFontMode.fromKey(fontPrefs.getString("font_mode", AppFontMode.MINCHO.key)))
    }
    val onChangeFontMode: (AppFontMode) -> Unit = { next ->
        fontMode = next
        fontPrefs.edit().putString("font_mode", next.key).apply()
    }
    var targetFps by remember {
        val saved = fontPrefs.getInt("target_fps", 60)
        mutableStateOf(if (saved in TARGET_FPS_OPTIONS) saved else 60)
    }
    val onChangeTargetFps: (Int) -> Unit = { next ->
        val safe = if (next in TARGET_FPS_OPTIONS) next else 60
        targetFps = safe
        fontPrefs.edit().putInt("target_fps", safe).apply()
    }

    // 根据用户选定的 45/60/120fps 档位，主动向系统申请对应窗口刷新率
    LaunchedEffect(targetFps, context) {
        var cur: android.content.Context? = context
        var activity: android.app.Activity? = null
        while (cur is android.content.ContextWrapper) {
            if (cur is android.app.Activity) {
                activity = cur
                break
            }
            cur = cur.baseContext
        }
        val window = activity?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        val display = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
        }.getOrNull()
        val modes = display?.supportedModes.orEmpty()
        val bestMode = if (targetFps >= 120) {
            modes.maxByOrNull { it.refreshRate }
        } else {
            modes.minByOrNull { kotlin.math.abs(it.refreshRate - targetFps.toFloat()) }
        }
        attrs.preferredRefreshRate = targetFps.toFloat()
        if (bestMode != null) {
            attrs.preferredDisplayModeId = bestMode.modeId
        }
        window.attributes = attrs
    }

    // 监听物理横竖屏切换：仅在未处于沉浸页且从竖屏转到横屏时，自动无缝进入沉浸场景
    val orientation = LocalConfiguration.current.orientation
    var lastOrientation by rememberSaveable { mutableStateOf(orientation) }
    LaunchedEffect(orientation) {
        if (lastOrientation == Configuration.ORIENTATION_PORTRAIT &&
            orientation == Configuration.ORIENTATION_LANDSCAPE &&
            state.secondaryDestination != SecondaryDestination.IMMERSIVE &&
            (state.nowPlayingOpen || state.currentTrack != null)
        ) {
            if (state.nowPlayingOpen) controller.openNowPlaying(false)
            controller.openSecondary(SecondaryDestination.IMMERSIVE)
        }
        lastOrientation = orientation
    }

    // 把字体模式与目标帧率提供在 YorushikaTheme 外层，确保切换时整个 App 实时重绘
    CompositionLocalProvider(
        LocalAppFontMode provides fontMode,
        LocalOnChangeFontMode provides onChangeFontMode,
        LocalTargetFps provides targetFps,
        LocalOnChangeTargetFps provides onChangeTargetFps,
    ) {
        YorushikaTheme(preset = state.themePreset, custom = state.creative.colors) {
            CompositionLocalProvider(LocalAppStrings provides strings) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 关键修复：最外层铺实当前主题背景色，避免深色主题（如月步）透出系统白底导致浅色文字不可读
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                ThemeAtmosphereOverlay(
                    preset = state.themePreset,
                    enabled = state.themeEffectsEnabled && !state.creative.reduceMotion && android.animation.ValueAnimator.areAnimatorsEnabled(),
                )
                val isImmersive = state.secondaryDestination == SecondaryDestination.IMMERSIVE
                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        // 进入沉浸场景时隐藏迷你播放条与底部导航栏，独占全屏横屏画布
                        if (!isImmersive) Column {
                            MiniPlayerBar(
                                state = state,
                                onOpenNowPlaying = { if(state.videoNowPlaying==null)controller.openNowPlaying(true) else controller.openSecondary(SecondaryDestination.MV) },
                                onTogglePlayPause = {if(state.videoNowPlaying!=null)controller.toggleVideoFromMiniPlayer() else controller.togglePlayPause()},
                                onSkipNext = { runNetwork { controller.skipNext() } },
                            )
                            // 底部功能栏透明化：去除默认实心紫底色，融入当前主题氛围背景
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.68f),
                                tonalElevation = 0.dp,
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val icon = when (tab) {
                                        AppTab.HOME -> Icons.Rounded.Home
                                        AppTab.LIBRARY -> Icons.Rounded.LibraryMusic
                                        AppTab.CATALOG -> Icons.Rounded.Album
                                        AppTab.PLAYLISTS -> Icons.AutoMirrored.Rounded.QueueMusic
                                        AppTab.SETTINGS -> Icons.Rounded.Settings
                                    }
                                    val tabLabel = when (tab) {
                                        AppTab.HOME -> strings.tabHome
                                        AppTab.LIBRARY -> strings.tabLibrary
                                        AppTab.CATALOG -> strings.tabCatalog
                                        AppTab.PLAYLISTS -> strings.tabPlaylists
                                        AppTab.SETTINGS -> strings.tabSettings
                                    }
                                    NavigationBarItem(
                                        selected = state.activeTab == tab && state.secondaryDestination == null,
                                        onClick = { controller.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = tabLabel) },
                                        label = { Text(tabLabel) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    val navKey = Triple(
                        state.secondaryDestination,
                        state.activeTab,
                        when (state.activeTab) {
                            AppTab.CATALOG -> state.selectedReleaseId
                            AppTab.PLAYLISTS -> state.selectedPlaylistId
                            else -> null
                        },
                    )
                    AnimatedContent(
                        targetState = navKey,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(animationSpec = tween(140, easing = FastOutSlowInEasing))
                        },
                        label = "tab_content_transition",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) { (secondary, tab, _) ->
                        when (secondary) {
                            SecondaryDestination.PERSONAL_STORIES -> PersonalStories(state,controller,::runNetwork)
                            SecondaryDestination.INTERVIEWS -> InterviewScreen { controller.openSecondary(SecondaryDestination.STORY) }
                            SecondaryDestination.ADVANCED -> AdvancedSettings(state,controller)
                            SecondaryDestination.TOGETHER -> TogetherScreen(state,controller)
                            SecondaryDestination.IMMERSIVE -> ImmersiveScreen(state,controller)
                            SecondaryDestination.SEARCH -> GlobalSearchScreen(state, controller, ::runNetwork)
                            SecondaryDestination.PROFILE -> ProfileScreen(
                                state = state,
                                onBack = { controller.openSecondary(null) },
                                onPickAvatar = onRequestPickAvatar,
                                onResetAvatar = controller::resetUserAvatar,
                                onSetDisplayName = controller::setUserDisplayName,
                                onToggleCarousel = controller::setHomeCoverCarouselEnabled,
                                onToggleOfficialCover = controller::toggleOfficialHomeCover,
                                onPickCustomHomeCovers = onRequestPickHomeCovers,
                                onMoveCustomHomeCover = controller::moveCustomHomeCover,
                                onRemoveCustomHomeCover = controller::removeCustomHomeCover,
                                onResetHomeCovers = controller::resetHomeCovers,
                                onOpenSecondary = controller::openSecondary,
                            )
                            SecondaryDestination.STORY -> StoryScreen(
                                state = state,
                                onBack = { controller.openSecondary(null) },
                                onToggleSkipLock = controller::toggleSkipStoryLock,
                                onPersonalStories = { controller.openSecondary(SecondaryDestination.PERSONAL_STORIES) },
                                onInterviews = { controller.openSecondary(SecondaryDestination.INTERVIEWS) },
                                onResetProgress = controller::resetStoryProgress,
                                onOpenRelease = { releaseId ->
                                    controller.openSecondary(null)
                                    controller.selectTab(AppTab.CATALOG)
                                    controller.selectRelease(releaseId)
                                },
                                onPlaySong = { title, rid -> runNetwork { controller.playSongByTitle(title, rid) } },
                            )
                            SecondaryDestination.GALLERY -> GalleryScreen(
                                state = state,
                                onBack = { controller.openSecondary(null) },
                                onImportImage = onRequestImportGalleryImage,
                                onToggleFavorite = controller::toggleGalleryFavorite,
                                onRenameImage = controller::renameGalleryItem,
                                onDeleteImage = controller::deleteGalleryItem,
                                onOpenRelease = { releaseId ->
                                    controller.openSecondary(null)
                                    controller.selectTab(AppTab.CATALOG)
                                    controller.selectRelease(releaseId)
                                },
                                onPlaySong = { title, rid -> runNetwork { controller.playSongByTitle(title, rid) } },
                                onTogglePlayPause = controller::togglePlayPause,
                                onSkipNext = { runNetwork { controller.skipNext() } },
                            )
                            SecondaryDestination.BOOKMARKS -> BookmarksScreen(
                                state = state,
                                onBack = { controller.openSecondary(null) },
                                onPlayBookmark = { bm -> runNetwork { controller.playFromBookmark(bm) } },
                                onDeleteBookmark = controller::deleteBookmark,
                            )
                            SecondaryDestination.MV -> MvScreen(
                                state = state,
                                controller = controller,
                                onBack = { controller.openSecondary(null) },
                                onImportMv = onRequestImportMv,
                                onSelectMv = controller::selectActiveMv,
                                onDeleteMv = controller::deleteMvItem,
                                onLinkTrack = controller::linkMvToTrack,
                                onPauseAudioForVideo = controller::pauseForVideo,
                                onAdjustMvLyricsOffset = controller::adjustMvLyricsOffset,
                                onResetMvLyricsOffset = controller::resetMvLyricsOffset,
                                onRequestImportMvLyrics = onRequestImportMvLyrics,
                                loadLyricsForMv = controller::loadLyricsForMv,
                            )
                            SecondaryDestination.ONLINE -> OnlineScreen(
                                state = state,
                                onPauseForVideo=controller::pauseForVideo,
                                onVideoUpdate=controller::updateVideoNowPlaying,
                                onBack = { controller.openSecondary(null) },
                                onSelectPlatform = controller::selectOnlinePlatform,
                                onQueryChange = controller::updateOnlineQuery,
                                onSearch = { runNetwork { controller.searchOnlineTracks() } },
                                onFetchPlaylist = { id -> runNetwork { controller.fetchOnlinePlaylist(id) } },
                                onImportPlaylistToLocal = { pl -> runNetwork { controller.importOnlinePlaylistToLocal(pl) } },
                                onPlayTrackWithFailover = { tr -> runNetwork { controller.playOnlineTrackWithFailover(tr) } },
                                onMovePriority = controller::moveSourcePriority,
                                onToggleRespectOrder = controller::toggleRespectUserSourceOrder,
                                onSaveCredential = { p, c, n, u -> runNetwork { controller.saveOnlineCredential(p, c, n, u) } },
                                onClearCredential = controller::clearOnlineCredential,
                                onStartQrLogin = { p, mode -> runNetwork { controller.startQrLogin(p, mode) } },
                                onPollQrLogin = { runNetwork { controller.pollQrLoginOnce() } },
                                onCancelQrLogin = controller::cancelQrLogin,
                                onNotifyStatus = controller::notifyStatus,
                                onCheckAllStatus = { runNetwork { controller.checkAllOnlineAccountStatuses() } },
                                onRefreshAccountPlaylists = { p -> runNetwork { controller.refreshAccountPlaylists(p) } },
                                onAddOnlineLink = { raw, title -> controller.addOnlineLink(raw, title) },
                                onRemoveOnlineLink = controller::removeOnlineLink,
                                onPlayOnlineLink = { link -> runNetwork { controller.playSavedOnlineLink(link) } },
                                onApplyLyricsFromLink = { link -> runNetwork { controller.applyLyricsFromSavedLink(link) } },
                            )
                            null -> when (tab) {
                                AppTab.HOME -> HomeScreen(
                                    state = state,
                                    onImportAudio = onRequestImportAudio,
                                    onOpenCatalogRelease = { release ->
                                        controller.selectTab(AppTab.CATALOG)
                                        controller.selectRelease(release.id)
                                    },
                                    onPlayTrack = { id -> runNetwork { controller.playTrack(id) } },
                                    onOpenFavorites = {
                                        controller.selectTab(AppTab.LIBRARY)
                                        if (!state.libraryFavoritesOnly) controller.toggleLibraryFavoritesOnly()
                                    },
                                    onOpenSecondary = controller::openSecondary,
                                    onPlayBookmark = { bm -> runNetwork { controller.playFromBookmark(bm) } },
                                )
                                AppTab.LIBRARY -> LibraryScreen(
                                    state = state,
                                    controller = controller,
                                    onImportAudio = onRequestImportAudio,
                                    onImportFolder = onRequestImportFolder,
                                    onPlayTrack = { id, queue -> runNetwork { controller.playTrack(id, queue) } },
                                )
                                AppTab.CATALOG -> CatalogScreen(
                                    state = state,
                                    onSelectCategory = controller::selectCatalogCategory,
                                    onSelectViewMode = controller::setCatalogViewMode,
                                    onSelectRelease = controller::selectRelease,
                                    onPlayTrack = { id -> runNetwork { controller.playTrack(id) } },
                                    onToggleFavoriteRelease = controller::toggleFavoriteRelease,
                                    onToggleCatalogFavoritesOnly = controller::toggleCatalogFavoritesOnly,
                                    onPlayCatalogRelease = { rel, idx -> runNetwork { controller.playCatalogRelease(rel, idx) } },
                                    onPlayCatalogTrackOnline = { rel, title -> runNetwork { controller.playCatalogTrackOnline(rel, title) } },
                                    onAddReleaseToPlaylist = controller::addReleaseMatchedTracksToPlaylist,
                                    onAssignTrackToCatalog = controller::assignTrackToCatalogSlot,
                                    onExcludeTrackFromCatalog = controller::excludeTrackFromCatalogSlot,
                                    onRestoreAutoMatch = controller::restoreAutoMatchForTrack,
                                    onBindCatalogTrackMv = controller::bindCatalogTrackMv,
                                    onOpenMv = { mvId ->
                                        controller.selectActiveMv(mvId)
                                        controller.openSecondary(SecondaryDestination.MV)
                                    },
                                )
                                AppTab.PLAYLISTS -> PlaylistsScreen(
                                    state = state,
                                    controller = controller,
                                    onSelectPlaylist = controller::selectPlaylist,
                                    onPlaylistQueryChange = controller::updatePlaylistQuery,
                                    onCreatePlaylist = controller::createPlaylist,
                                    onUpdatePlaylist = controller::updatePlaylistMetadata,
                                    onDeletePlaylist = controller::deletePlaylist,
                                    onPlayTrack = { trackId, queue -> runNetwork { controller.playTrack(trackId, queue) } },
                                    onToggleLike = controller::toggleLike,
                                    onAddTrackToPlaylist = controller::addTrackToPlaylist,
                                    onRemoveFromPlaylist = controller::removeTrackFromPlaylist,
                                    onRemoveTracksFromPlaylist = controller::removeTracksFromPlaylist,
                                    onMoveTrackInPlaylist = controller::moveTrackInPlaylist,
                                    onSortPlaylistTracks = controller::sortPlaylistTracks,
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    state = state,
                                    onToggleRememberProgress = controller::toggleRememberProgress,
                                    onCycleSleepTimer = controller::cycleSleepTimer,
                                    onCyclePlaybackMode = controller::cyclePlaybackMode,
                                    onCyclePortraitDefaultPage = controller::cyclePortraitDefaultPage,
                                    onCycleLyricFontScale = controller::cycleLyricFontScale,
                                    onRefreshMetadata = controller::refreshLocalMetadata,
                                    onSelectTheme = controller::setThemePreset,
                                    onToggleThemeEffects = controller::toggleThemeEffects,
                                    onCyclePlaybackScene = controller::cyclePlaybackScene,
                                    onSelectLanguage = controller::setAppLanguage,
                                    onSelectSeekThumbPreset = controller::setSeekThumbPreset,
                                    onSelectSeekCustomColors = controller::setSeekCustomColors,
                                    onResetSeekCustomColors = controller::resetSeekCustomColors,
                                    onSetDefaultArtistPrefix = controller::setDefaultArtistPrefix,
                                    onClearAudioCache = controller::clearAudioCache,
                                    onAdvanced = { controller.openSecondary(SecondaryDestination.ADVANCED) },
                                    onTogether = { controller.openSecondary(SecondaryDestination.TOGETHER) },
                                    onImmersive = { controller.openSecondary(SecondaryDestination.IMMERSIVE) },
                                    onOpenHomeCarouselManager = { controller.openSecondary(SecondaryDestination.PROFILE) },
                                    onToggleDesktopLyrics = { enabled ->
                                        controller.updateCreative {
                                            it.copy(
                                                desktopLyricsEnabled = enabled,
                                                desktopLyricsLocked = if (enabled) it.desktopLyricsLocked else false,
                                            )
                                        }
                                    },
                                    onToggleDesktopLyricsLock = { locked ->
                                        controller.updateCreative { it.copy(desktopLyricsLocked = locked) }
                                    },
                                    onToggleDesktopLyricsTranslation = { show ->
                                        controller.updateCreative { it.copy(desktopLyricsShowTranslation = show) }
                                    },
                                    onNotifyStatus = controller::notifyStatus,
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.nowPlayingOpen,
                    enter = slideInVertically(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        initialOffsetY = { it },
                    ) + fadeIn(animationSpec = tween(180)),
                    exit = slideOutVertically(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = tween(150)),
                ) {
                    NowPlayingScreen(
                        state = state,
                        onCollapse = { controller.openNowPlaying(false) },
                        onTogglePlayPause = controller::togglePlayPause,
                        onSkipPrevious = { runNetwork { controller.skipPrevious() } },
                        onSkipNext = { runNetwork { controller.skipNext() } },
                        onSeek = controller::seekTo,
                        onCycleMode = controller::cyclePlaybackMode,
                        onToggleLike = controller::toggleLike,
                        onImportLyrics = onRequestImportLyrics,
                        onAdjustLyricsOffset = controller::adjustLyricsOffset,
                        onResetLyricsOffset = controller::resetLyricsOffset,
                        onToggleShowLyrics = controller::toggleShowLyrics,
                        onToggleShowTranslation = controller::toggleShowTranslation,
                        onToggleShowRomaji = controller::toggleShowRomaji,
                        onSetVolume = controller::setVolume,
                        onToggleMute = controller::toggleMute,
                        onPlayFromQueue = { id -> runNetwork { controller.playFromQueue(id) } },
                        onBookmarkActiveLine = controller::addLyricBookmark,
                        onSearchOnlineLyrics = { q -> runNetwork { controller.searchOnlineLyricsForCurrent(q) } },
                        onApplyOnlineLyric = { c, applyLrc, applyCover -> controller.applyOnlineLyricCandidate(c, applyLrc, applyCover) },
                        onExportLyricCard = onExportLyricCard,
                        onCyclePlaybackScene = controller::cyclePlaybackScene,
                        onOpenImmersive = {controller.openNowPlaying(false);controller.openSecondary(SecondaryDestination.IMMERSIVE)},
                        onOpenLinkedMv = { mvId ->
                            controller.openNowPlaying(false)
                            controller.selectActiveMv(mvId)
                            controller.openSecondary(SecondaryDestination.MV)
                        },
                        onSwitchOnlineSource = { runNetwork { controller.switchCurrentTrackSource() } },
                    )
                }
                // 冷启动时播放 PC 同款官方眼睛时钟 + 手写体 Yorushika 开场动画（rememberSaveable 确保绝不因旋转或重建重复播放）
                val isRobolectric = android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
                var showIntro by rememberSaveable { mutableStateOf(!isRobolectric) }
                if (showIntro && !isImmersive && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                    YorushikaIntroOverlay(onFinished = { showIntro = false })
                }
                }
            }
        }
        }
    }
}
