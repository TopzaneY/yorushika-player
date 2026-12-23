package com.yorushika.player

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.yorushika.player.core.CatalogData
import com.yorushika.player.core.LyricCardRenderer
import com.yorushika.player.core.LyricTrackType
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.OnlineLyricCandidate
import com.yorushika.player.core.ReleaseCategory
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.data.InMemoryPlayerRepository
import com.yorushika.player.data.SqlitePlayerRepository
import com.yorushika.player.online.LrclibOnlineLyricsService
import com.yorushika.player.online.OnlineLyricsService
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.YorushikaApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class Batch1FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun fullCatalogCategoriesStoryUnlockBookmarksAndGalleryPersistInSqlite() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("yorushika_android.db")

        assertEquals(74, CatalogData.releases.size)
        assertTrue(CatalogData.releasesByCategory(ReleaseCategory.NBUNA).isNotEmpty())
        assertTrue(CatalogData.releasesByCategory(ReleaseCategory.SUIS).isNotEmpty())
        assertTrue(CatalogData.releasesByCategory(ReleaseCategory.COLLAB_N).isNotEmpty())
        assertTrue(CatalogData.releasesByCategory(ReleaseCategory.COLLAB_S).isNotEmpty())

        val repo1 = SqlitePlayerRepository(context)
        val c1 = PlayerController(repo1)
        c1.importTracks(listOf("ヨルシカ - 春泥棒.flac" to "content://media/spring"))
        val trackId = c1.state.value.tracks.single().id

        // K02: Playing track requires real listening threshold (35%, 8-30s) before unlocking story chapter
        c1.playTrack(trackId)
        c1.recordPlaybackTick(30_000L, 240_000L)
        assertTrue("creation" in c1.state.value.unlockedChapterIds)

        // 3-track lyrics (original + translation + romaji)
        c1.importLyricsForCurrent("[00:05.00]花吹雪が舞う", LyricTrackType.ORIGINAL)
        c1.importLyricsForCurrent("[00:05.00]樱花瓣纷飞飘落", LyricTrackType.TRANSLATION)
        c1.importLyricsForCurrent("[00:05.00]hanafubuki ga mau", LyricTrackType.ROMAJI)

        // Lyric bookmark
        c1.addLyricBookmark("花吹雪が舞う", 5_000L)
        assertEquals(1, c1.state.value.bookmarks.size)

        // Gallery favorite + local import
        c1.toggleGalleryFavorite("gal-elma")
        c1.importGalleryImage("my_fanart.png", "content://images/1")
        repo1.close()

        // Verify cold restart persistence in SQLite
        val repo2 = SqlitePlayerRepository(context)
        val c2 = PlayerController(repo2)
        assertTrue("creation" in c2.state.value.unlockedChapterIds)
        assertEquals(1, c2.state.value.bookmarks.size)
        assertEquals("花吹雪が舞う", c2.state.value.bookmarks.single().lineText)
        assertEquals("樱花瓣纷飞飘落", c2.state.value.currentLyrics?.translationLines?.single()?.text)
        assertEquals("hanafubuki ga mau", c2.state.value.currentLyrics?.romajiLines?.single()?.text)
        assertTrue(c2.state.value.galleryItems.first { it.id == "gal-elma" }.favorite)
        assertTrue(c2.state.value.galleryItems.any { it.title == "my_fanart" })

        // Play from bookmark seeks to exact timestamp
        c2.playFromBookmark(c2.state.value.bookmarks.single())
        assertEquals(5_000L, c2.state.value.positionMs)
        assertTrue(c2.state.value.nowPlayingOpen)
        repo2.close()
    }

    @Test
    fun lrclibParserOnlineLyricsAndShareCardRendererWork() {
        val sampleJson = """
            [
              {
                "id": 9001,
                "trackName": "春泥棒",
                "artistName": "ヨルシカ",
                "albumName": "創作",
                "duration": 290.0,
                "syncedLyrics": "[00:12.00]高架橋を抜けたら\n[00:16.00]雲の隙間に青い空",
                "plainLyrics": "高架橋を抜けたら"
              }
            ]
        """.trimIndent()
        val parsed = LrclibOnlineLyricsService.parseResponseJson(sampleJson)
        assertEquals(1, parsed.size)
        assertEquals(9001L, parsed[0].id)

        val fakeOnline = object : OnlineLyricsService {
            override fun search(title: String, artist: String): List<OnlineLyricCandidate> = parsed
        }
        val repo = InMemoryPlayerRepository(
            initialTracks = listOf(MediaTrack("t1", "春泥棒", uri = "content://1", releaseId = "creation")),
        )
        val controller = PlayerController(repo, onlineLyricsService = fakeOnline)
        controller.playTrack("t1")
        controller.searchOnlineLyricsForCurrent()
        assertEquals(1, controller.state.value.onlineLyricResults.size)

        controller.applyOnlineLyricCandidate(controller.state.value.onlineLyricResults.single())
        assertEquals(2, controller.state.value.currentLyrics?.lines?.size)
        assertTrue(controller.state.value.onlineLyricResults.isEmpty())

        // Share card PNG bitmap renders at 1080x1440
        val card = LyricCardRenderer.renderCard(
            trackTitle = "春泥棒",
            artist = "ヨルシカ",
            lines = listOf("高架橋を抜けたら", "雲の隙間に青い空"),
            preset = ThemePreset.RAIN_CAPPUCCINO,
        )
        assertEquals(1080, card.width)
        assertEquals(1440, card.height)
        card.recycle()
    }

    @Test
    fun storyGalleryBookmarksAndCatalogCategoryUiFlowsWork() {
        val repo = InMemoryPlayerRepository(
            initialTracks = listOf(MediaTrack("t1", "春泥棒", uri = "content://1", releaseId = "creation")),
        )
        val controller = PlayerController(repo)
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        // Open Story from Home
        composeRule.onNodeWithTag("home_open_story").performClick()
        composeRule.onNodeWithTag("screen_story").assertIsDisplayed()
        composeRule.onNodeWithTag("story_skip_lock").performClick()
        assertTrue(controller.state.value.skipStoryLock)
        composeRule.onNodeWithTag("story_back").performClick()

        // Open Gallery from Home
        composeRule.onNodeWithTag("home_open_gallery").performClick()
        composeRule.onNodeWithTag("screen_gallery").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_gallery").performScrollToNode(hasTestTag("gallery_item_gal-elma"))
        composeRule.onNodeWithTag("gallery_fav_gal-elma").performClick()
        assertTrue(controller.state.value.galleryItems.first { it.id == "gal-elma" }.favorite)
        composeRule.onNodeWithTag("gallery_back").performClick()

        // Open Bookmarks from Home
        composeRule.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("home_bookmark_card"))
        composeRule.onNodeWithTag("home_open_bookmarks").performClick()
        composeRule.onNodeWithTag("screen_bookmarks").assertIsDisplayed()
        composeRule.onNodeWithTag("bookmarks_back").performClick()

        // Catalog category filter (n-buna)
        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.onNodeWithTag("catalog_cat_NBUNA").performClick()
        composeRule.onNodeWithText("月を歩いている").assertIsDisplayed()
    }

    @Test
    fun uxFeedbackFixesWorkEndToEnd() {
        // 1. English / Romaji track titles auto-match built-in catalog covers
        assertEquals("creation", CatalogData.matchReleaseId("01 - Robber And Bouquet"))
        assertEquals("elma", CatalogData.matchReleaseId("Rain with Cappuccino"))
        assertEquals("plagiarism", CatalogData.matchReleaseId("Thoughtcrime"))

        val controller = PlayerController(InMemoryPlayerRepository())
        controller.importTracks(listOf("01 - Robber And Bouquet.flac" to "content://demo/robber"))
        assertEquals("creation", controller.state.value.tracks.first().releaseId)

        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        // 2. Settings has no top-left back arrow
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("screen_settings").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").assertDoesNotExist()

        // 3. Playlists bubble create dialog & delete confirmation dialog
        composeRule.onNodeWithTag("nav_playlists").performClick()
        composeRule.onNodeWithTag("playlist_create_button").performClick()
        composeRule.onNodeWithTag("playlist_create_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_name_input").performTextInput("雨天咖啡馆")
        composeRule.onNodeWithTag("playlist_confirm_create").performClick()

        val createdId = controller.state.value.playlists.first().id
        composeRule.onNodeWithTag("delete_playlist_$createdId").performClick()
        composeRule.onNodeWithTag("playlist_delete_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_cancel_delete").performClick()
        assertEquals(1, controller.state.value.playlists.size)

        composeRule.onNodeWithTag("delete_playlist_$createdId").performClick()
        composeRule.onNodeWithTag("playlist_confirm_delete").performClick()
        assertTrue(controller.state.value.playlists.isEmpty())
    }
}
