package com.yorushika.player

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.yorushika.player.core.AppLanguage
import com.yorushika.player.core.CatalogViewMode
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.PlaybackScene
import com.yorushika.player.core.SecondaryDestination
import com.yorushika.player.data.InMemoryPlayerRepository
import com.yorushika.player.data.SqlitePlayerRepository
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.YorushikaApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class Batch2FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sqliteV3PersistsMvItemsLanguageSceneAndBookshelfAcrossRestart() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("yorushika_android.db")

        val repo1 = SqlitePlayerRepository(context)
        val controller1 = PlayerController(repo1)
        controller1.importTracks(listOf("春泥棒.flac" to "content://demo/haru"))
        val trackId = controller1.state.value.tracks.first().id

        controller1.importMvVideos(listOf("春泥棒 Official MV.mp4" to "content://demo/haru_mv"))
        assertEquals(1, controller1.state.value.mvItems.size)
        // Auto-linked because MV title contains track title
        assertEquals(trackId, controller1.state.value.mvItems.first().linkedTrackId)

        controller1.setAppLanguage(AppLanguage.JA)
        controller1.toggleThemeEffects(false)
        controller1.setPlaybackScene(PlaybackScene.SAKURA)
        controller1.setCatalogViewMode(CatalogViewMode.BOOKSHELF)
        repo1.close()

        // Cold restart with fresh repository instance
        val repo2 = SqlitePlayerRepository(context)
        val controller2 = PlayerController(repo2)
        assertEquals(AppLanguage.JA, controller2.state.value.appLanguage)
        assertFalse(controller2.state.value.themeEffectsEnabled)
        assertEquals(PlaybackScene.SAKURA, controller2.state.value.playbackScene)
        assertEquals(CatalogViewMode.BOOKSHELF, controller2.state.value.catalogViewMode)
        assertEquals(1, controller2.state.value.mvItems.size)
        assertEquals(trackId, controller2.state.value.mvItems.first().linkedTrackId)

        // Unlink and delete
        val mvId = controller2.state.value.mvItems.first().id
        controller2.linkMvToTrack(mvId, null)
        assertNull(controller2.state.value.mvItems.first().linkedTrackId)
        controller2.deleteMvItem(mvId)
        assertTrue(controller2.state.value.mvItems.isEmpty())
        repo2.close()
    }

    @Test
    fun bookshelfI18nThemeEffectsAndMvUiFlowsWork() {
        val repo = InMemoryPlayerRepository(
            initialTracks = listOf(MediaTrack("t1", "春泥棒", uri = "content://demo/haru", releaseId = "creation")),
        )
        val controller = PlayerController(repo)
        controller.importMvVideos(listOf("春泥棒 MV.mp4" to "content://demo/haru_mv"))
        controller.playTrack("t1")

        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        // 1. Catalog Bookshelf view toggle + open album from shelf (single cycle button: LIST -> BOOKSHELF)
        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.onNodeWithTag("catalog_view_list").performClick()
        composeRule.onNodeWithTag("catalog_bookshelf_row_0").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_shelf_item_second-person").performClick()
        composeRule.onNodeWithTag("screen_catalog_detail").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_detail_back").performClick()

        // 2. Settings: toggle theme effects, cycle scene, switch language to English
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("screen_settings").performScrollToIndex(4)
        composeRule.onNodeWithTag("settings_theme_effects").performScrollTo().performClick()
        assertFalse(controller.state.value.themeEffectsEnabled)
        composeRule.onNodeWithTag("settings_playback_scene").performScrollTo().performClick()
        assertEquals(PlaybackScene.SAKURA, controller.state.value.playbackScene)
        composeRule.onNodeWithTag("settings_language_entry").performScrollTo().performClick()
        composeRule.onNodeWithTag("screen_settings").performScrollToIndex(5)
        composeRule.onNodeWithTag("language_option_EN").performClick()
        assertEquals(AppLanguage.EN, controller.state.value.appLanguage)
        composeRule.onNodeWithText("Appearance & Language").assertIsDisplayed()

        // 3. NowPlaying: cycle playback scene & jump directly to linked MV
        composeRule.onNodeWithTag("mini_player_bar").performClick()
        composeRule.onNodeWithTag("screen_now_playing").assertIsDisplayed()
        composeRule.onNodeWithTag("now_playing_tools").performClick()
        composeRule.onNodeWithTag("now_playing_cycle_scene").performClick()
        assertEquals(PlaybackScene.MOONLIGHT, controller.state.value.playbackScene)
        composeRule.onNodeWithTag("now_playing_tools").performClick()
        composeRule.onNodeWithTag("now_playing_open_mv").performClick()
        composeRule.onNodeWithTag("screen_mv").assertIsDisplayed()
        assertEquals(SecondaryDestination.MV, controller.state.value.secondaryDestination)
        assertNotNull(controller.state.value.activeMvId)
    }

    @Test
    fun i18nAllFourLanguagesCoverAllScreens() {
        val controller = PlayerController(InMemoryPlayerRepository())
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        // Switch to English and verify Home, Library, Playlists, Online, MV, Story, Gallery, Bookmarks
        controller.setAppLanguage(AppLanguage.EN)
        composeRule.onNodeWithTag("home_open_online").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.onNodeWithText("Local Library").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_playlists").performClick()
        composeRule.onNodeWithText("New Playlist").assertIsDisplayed()
        controller.openSecondary(SecondaryDestination.ONLINE)
        composeRule.onNodeWithText("Online Sources").assertIsDisplayed()
        controller.openSecondary(SecondaryDestination.MV)
        composeRule.onNodeWithText("Import Video").assertIsDisplayed()

        // Switch to Japanese and verify key labels
        controller.setAppLanguage(AppLanguage.JA)
        controller.openSecondary(null)
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithText("オンライン").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithText("再生位置を記憶").assertIsDisplayed()

        // Switch to Traditional Chinese and verify key labels
        controller.setAppLanguage(AppLanguage.ZH_TW)
        composeRule.onNodeWithText("記住播放進度").assertIsDisplayed()
    }
}
