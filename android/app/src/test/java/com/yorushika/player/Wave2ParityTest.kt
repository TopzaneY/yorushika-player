package com.yorushika.player

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.yorushika.player.core.AppLanguage
import com.yorushika.player.core.AppStringsCatalog
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.CatalogViewMode
import com.yorushika.player.core.GalleryRoom
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.OnlinePlatform
import com.yorushika.player.core.OnlinePlaylistSummary
import com.yorushika.player.core.OnlineTrack
import com.yorushika.player.core.ReleaseCategory
import com.yorushika.player.core.SeekThumbPreset
import com.yorushika.player.core.StoryData
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.data.InMemoryCredentialStore
import com.yorushika.player.data.InMemoryPlayerRepository
import com.yorushika.player.data.SqlitePlayerRepository
import com.yorushika.player.online.OnlineMusicService
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.YorushikaApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class Wave2ParityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun catalog74ReleasesMatchingMultiVersionManualAssignAlbumQueueAndOfficialMvWork() {
        // C01: Exact 74 official releases across all 5 categories + 19 official MVs
        assertEquals(74, CatalogData.releases.size)
        assertEquals(15, CatalogData.releasesByCategory(ReleaseCategory.BAND).size)
        assertEquals(4, CatalogData.releasesByCategory(ReleaseCategory.NBUNA).size)
        assertEquals(7, CatalogData.releasesByCategory(ReleaseCategory.SUIS).size)
        assertEquals(34, CatalogData.releasesByCategory(ReleaseCategory.COLLAB_N).size)
        assertEquals(14, CatalogData.releasesByCategory(ReleaseCategory.COLLAB_S).size)
        assertEquals(19, CatalogData.officialMvTracks.size)
        assertTrue(CatalogData.hasVerifiedOfficialVideo("春泥棒"))
        assertTrue(CatalogData.hasVerifiedOfficialVideo("雨とカプチーノ"))

        // C05: Simplified Chinese & alias & trailing bracket normalization
        assertTrue(CatalogData.sameSongTitle("蓝二乘", "藍二乗"))
        assertTrue(CatalogData.sameSongTitle("花に亡灵 (花中亡灵)", "花に亡霊"))
        assertTrue(CatalogData.sameSongTitle("01 - Robber And Bouquet", "強盗と花束"))
        assertEquals("始発とカフカ", CatalogData.displayCatalogTitle("始発カフカ"))

        // C06 & C07: Multi-version local match, exclusion, manual assignment, restore
        val tFlac = MediaTrack("f1", "春泥棒", "ヨルシカ", uri = "content://f1", releaseId = "creation")
        val tMp3 = MediaTrack("f2", "02 - Spring Thief", "ヨルシカ", uri = "content://f2", releaseId = "creation")
        val tOther = MediaTrack("o1", "Custom Demo Audio", "Unknown", uri = "content://o1")
        val creation = CatalogData.releases.first { it.id == "creation" }

        val fakeOnline = object : OnlineMusicService {
            override fun searchTracks(platform: OnlinePlatform, query: String): List<OnlineTrack> =
                listOf(OnlineTrack("netease:999", platform, "999", "嘘月", "ヨルシカ", streamUrl = "https://cdn.example/usotsuki.mp3"))
            override fun fetchPlaylist(platform: OnlinePlatform, playlistId: String): OnlinePlaylistSummary? = null
            override fun resolveStreamUrl(track: OnlineTrack): String = "https://cdn.example/usotsuki.mp3"
        }
        val repo = InMemoryPlayerRepository(initialTracks = listOf(tFlac, tMp3, tOther))
        val controller = PlayerController(repo, credentialStore = InMemoryCredentialStore(), onlineMusicService = fakeOnline)

        val multi = CatalogData.matchingTracks(controller.state.value.tracks, creation, "春泥棒")
        assertEquals(2, multi.size)

        // Exclude f2 -> only f1 remains
        controller.excludeTrackFromCatalogSlot("f2", "creation", "春泥棒")
        assertEquals(
            1,
            CatalogData.matchingTracks(
                controller.state.value.tracks, creation, "春泥棒",
                controller.state.value.manualCatalogAssignments, controller.state.value.catalogExclusions,
            ).size,
        )

        // Other pool contains o1; manually assign o1 to 嘘月
        val unmatchedBefore = CatalogData.unmatchedLocalTracks(
            controller.state.value.tracks,
            controller.state.value.manualCatalogAssignments,
            controller.state.value.catalogExclusions,
        )
        assertTrue(unmatchedBefore.any { it.id == "o1" })
        controller.assignTrackToCatalogSlot("o1", "creation", "嘘月")
        val unmatchedAfter = CatalogData.unmatchedLocalTracks(
            controller.state.value.tracks,
            controller.state.value.manualCatalogAssignments,
            controller.state.value.catalogExclusions,
        )
        assertFalse(unmatchedAfter.any { it.id == "o1" })

        // C03 & C10: Favorite release & add matched tracks to playlist
        controller.toggleFavoriteRelease("creation")
        assertTrue("creation" in controller.state.value.favoriteReleaseIds)
        controller.createPlaylist("春日收藏")
        val plId = controller.state.value.playlists.single().id
        controller.addReleaseMatchedTracksToPlaylist("creation", plId)
        assertTrue(controller.state.value.playlists.single().trackIds.containsAll(listOf("f1", "o1")))

        // C08 & C09: Play Album queues all 5 tracks (mixing local + lazy online placeholders)
        controller.playCatalogRelease(creation, startIndex = 0)
        assertEquals(5, controller.state.value.queueIds.size)
        // Playing an unimported track (slot 0 = 強盗と花束) resolves via online failover
        assertEquals("netease:999", controller.state.value.currentTrackId)
    }

    @Test
    fun storyReal35PercentUnlockPermanentTheme451AndSqlitePersistenceWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("yorushika_android.db")
        val repo1 = SqlitePlayerRepository(context)
        val controller = PlayerController(repo1)

        // Prepare one trigger track for each of the 10 chapters
        val triggers = StoryData.chapters.mapIndexed { idx, ch ->
            MediaTrack(
                id = "st_$idx",
                title = ch.keyTracks.first(),
                artist = "ヨルシカ",
                uri = "content://story/$idx",
                durationMs = 100_000L, // 35% = 35s -> clamped to 30s
                releaseId = ch.releaseId,
            )
        }
        triggers.forEach { repo1.upsertTrack(it) }
        val c1 = PlayerController(repo1)

        // Locked Theme 451 cannot be applied before collecting all 10 chapters
        assertFalse(c1.state.value.theme451Unlocked)
        c1.setThemePreset(ThemePreset.FIRE_451)
        assertEquals(ThemePreset.RAIN_CAPPUCCINO, c1.state.value.themePreset)

        // K02: Playing chapter 0 track does NOT unlock immediately or at 5s
        c1.playTrack("st_0")
        assertTrue(c1.state.value.unlockedChapterIds.isEmpty())
        c1.recordPlaybackTick(5_000L, 100_000L)
        assertTrue(c1.state.value.unlockedChapterIds.isEmpty())

        // Reaching 30s unlocks chapter 0 with stamp & trigger song
        c1.recordPlaybackTick(25_000L, 100_000L)
        assertTrue("prologue" in c1.state.value.unlockedChapterIds)
        assertNotNull(c1.state.value.storyUnlockRecords["prologue"])

        // Unlock remaining 9 chapters via real listening -> permanently unlocks Theme 451!
        for (i in 1 until triggers.size) {
            c1.playTrack("st_$i")
            c1.recordPlaybackTick(30_000L, 100_000L)
        }
        assertEquals(10, c1.state.value.unlockedChapterIds.size)
        assertTrue(c1.state.value.theme451Unlocked)

        // Apply hidden Theme 451, Seek Thumb preset & custom colors
        c1.setThemePreset(ThemePreset.FIRE_451)
        assertEquals(ThemePreset.FIRE_451, c1.state.value.themePreset)
        c1.setSeekThumbPreset(SeekThumbPreset.YORUSHIKA_MARK)
        c1.setSeekCustomColors("#E64A4F", "#3B2B2E")

        // K04 & K05: Resetting story progress clears chapters but PERMANENTLY preserves Theme 451!
        c1.resetStoryProgress()
        assertTrue(c1.state.value.unlockedChapterIds.isEmpty())
        assertTrue(c1.state.value.theme451Unlocked)
        repo1.close()

        // Cold restart SQLite v6 persistence verification
        val repo2 = SqlitePlayerRepository(context)
        val c2 = PlayerController(repo2)
        assertTrue(c2.state.value.theme451Unlocked)
        assertEquals(ThemePreset.FIRE_451, c2.state.value.themePreset)
        assertEquals(SeekThumbPreset.YORUSHIKA_MARK, c2.state.value.seekThumbPreset)
        assertEquals("#E64A4F", c2.state.value.seekPlayedColorHex)
        assertEquals("#3B2B2E", c2.state.value.seekRemainingColorHex)
        repo2.close()
    }

    @Test
    fun storyBookshelfGallery5RoomsLightboxAndSettingsThemesWorkInComposeUi() {
        assertEquals(10, StoryData.chapters.size)
        assertEquals(13, StoryData.bookshelfEntries.size)
        assertEquals(60, StoryData.defaultOfficialGallery.size)
        assertEquals(56, StoryData.defaultOfficialGallery.count { it.room == GalleryRoom.OFFICIAL_COVERS })
        assertEquals(1, StoryData.defaultOfficialGallery.count { it.room == GalleryRoom.COLLABORATIONS })
        assertEquals(3, StoryData.defaultOfficialGallery.count { it.room == GalleryRoom.EXHIBITIONS })

        val repo = InMemoryPlayerRepository(
            initialTracks = listOf(MediaTrack("t1", "老人と海", "ヨルシカ", uri = "content://1", releaseId = "magic-lantern")),
        )
        val controller = PlayerController(repo)
        controller.importGalleryImages(listOf("my_sketch.png" to "content://img/1"))
        val fanartId = controller.state.value.galleryItems.first { it.room == GalleryRoom.FANART }.id
        controller.renameGalleryItem(fanartId, "夜鹿草稿")
        assertEquals("夜鹿草稿", controller.state.value.galleryItems.first { it.id == fanartId }.title)

        composeRule.setContent {
            YorushikaApp(controller = controller, onRequestImportAudio = {}, onRequestImportLyrics = {})
        }

        // Story -> Bookshelf tab -> Book spread dialog -> Listen to song
        composeRule.onNodeWithTag("home_open_story").performClick()
        composeRule.onNodeWithTag("story_tab_bookshelf").performClick()
        composeRule.onNodeWithTag("bookshelf_card_lit-01").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("bookshelf_spread_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("bookshelf_listen_song").performClick()
        assertEquals("t1", controller.state.value.currentTrackId)
        composeRule.onNodeWithTag("story_back").performClick()

        // Gallery -> 5 rooms -> Lightbox opens & closes cleanly
        composeRule.onNodeWithTag("home_open_gallery").performClick()
        composeRule.onNodeWithTag("gallery_room_EXHIBITIONS").performClick()
        composeRule.onNodeWithTag("gallery_item_gal-exhibit-gentou-exhibition").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("gallery_lightbox").assertIsDisplayed()
        composeRule.onNodeWithTag("gallery_lightbox_close").performClick()
        composeRule.onNodeWithTag("gallery_back").performClick()

        // Catalog -> Timeline view (cycle LIST -> BOOKSHELF -> TIMELINE)
        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.onNodeWithTag("catalog_view_list").performClick()
        composeRule.onNodeWithTag("catalog_view_bookshelf").performClick()
        assertEquals(CatalogViewMode.TIMELINE, controller.state.value.catalogViewMode)

        // Settings -> Seek appearance presets
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("screen_settings").performScrollToNode(hasTestTag("settings_seek_appearance"))
        composeRule.onNodeWithTag("settings_seek_appearance").performClick()
        composeRule.onNodeWithTag("seek_preset_VINYL").performClick()
        assertEquals(SeekThumbPreset.VINYL, controller.state.value.seekThumbPreset)

        // All 4 languages complete + 0 CJK in English Wave 2 strings
        for (lang in AppLanguage.entries) {
            val s = AppStringsCatalog.forLanguage(lang)
            assertTrue(s.viewTimeline.isNotBlank())
            assertTrue(s.storyTabBookshelf.isNotBlank())
            assertTrue(s.seekThumbTitle.isNotBlank())
        }
        val en = AppStringsCatalog.forLanguage(AppLanguage.EN)
        val enSample = listOf(
            en.viewTimeline, en.favoriteReleasesOnly, en.playAlbum, en.addAlbumToPlaylist,
            en.listenOnline, en.storyTabBookshelf, en.storyResetProgress, en.bookshelfListenSong,
            en.galleryRenameTitle, en.galleryPlayTrackHere, en.seekThumbTitle, en.followThemeColor,
        ).joinToString(" ")
        assertFalse(Regex("[\\u4e00-\\u9fff]").containsMatchIn(enSample))
    }
}
