package com.yorushika.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performTextInput
import com.yorushika.player.core.LyricsData
import com.yorushika.player.core.LyricsParser
import com.yorushika.player.core.MediaTrack
import com.yorushika.player.core.PlaybackMode
import com.yorushika.player.core.ThemePreset
import com.yorushika.player.data.InMemoryPlayerRepository
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.YorushikaApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class EveryScreenComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun seededController(): PlayerController {
        val sampleLrc = "[00:01.00]花吹雪が舞う\n[00:06.00]春はまだ終わらない"
        val repo = InMemoryPlayerRepository(
            initialTracks = listOf(
                MediaTrack(
                    id = "t1",
                    title = "春泥棒",
                    artist = "ヨルシカ",
                    album = "創作",
                    uri = "content://media/1",
                    durationMs = 290_000L,
                    releaseId = "creation",
                    addedAtMs = 1L,
                ),
                MediaTrack(
                    id = "t2",
                    title = "花に亡霊",
                    artist = "ヨルシカ",
                    album = "盗作",
                    uri = "content://media/2",
                    durationMs = 240_000L,
                    releaseId = "plagiarism",
                    addedAtMs = 2L,
                ),
            ),
            initialLyrics = mapOf(
                "t1" to LyricsData("t1", 0L, sampleLrc, LyricsParser.parse(sampleLrc)),
            ),
        )
        return PlayerController(repo)
    }

    @Test
    fun page1_homeScreenDisplaysHeroAlbumsAndTriggersImport() {
        val controller = seededController()
        var importCalls = 0
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = { importCalls++ },
                onRequestImportLyrics = {},
            )
        }

        composeRule.onNodeWithTag("screen_home").assertIsDisplayed()
        composeRule.onNodeWithTag("home_open_online").assertIsDisplayed()
        composeRule.onNodeWithTag("home_import_button").performClick()
        assertEquals(1, importCalls)

        // Clicking an album card on Home navigates directly to Catalog Detail.
        composeRule.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("home_release_second-person"))
        composeRule.onNodeWithTag("home_release_second-person").performClick()
        composeRule.onNodeWithTag("screen_catalog_detail").assertIsDisplayed()
        composeRule.onNodeWithText("二人称").assertIsDisplayed()
    }

    @Test
    fun page2_libraryScreenSearchFavoritePlayAndDelete() {
        val controller = seededController()
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.onNodeWithTag("screen_library").assertIsDisplayed()
        composeRule.onNodeWithTag("library_track_t1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_track_t2").assertIsDisplayed()

        // Search filter
        composeRule.onNodeWithTag("library_search_input").performTextInput("春泥棒")
        composeRule.onNodeWithTag("library_track_t1").assertIsDisplayed()
        composeRule.onNodeWithTag("library_track_t2").assertDoesNotExist()

        // Favorite + play
        composeRule.onNodeWithTag("like_track_t1").performClick()
        assertTrue(controller.state.value.tracks.first { it.id == "t1" }.liked)
        composeRule.onNodeWithTag("library_track_t1").performClick()
        assertEquals("t1", controller.state.value.currentTrackId)
        assertTrue(controller.state.value.isPlaying)
    }

    @Test
    fun page3_catalogScreenBrowseAndOpenReleaseDetail() {
        val controller = seededController()
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        composeRule.onNodeWithTag("nav_catalog").performClick()
        composeRule.onNodeWithTag("screen_catalog").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_release_elma").assertIsDisplayed()
        composeRule.onNodeWithTag("screen_catalog").performScrollToNode(hasTestTag("catalog_release_plagiarism"))
        composeRule.onNodeWithTag("catalog_release_plagiarism").performClick()

        composeRule.onNodeWithTag("screen_catalog_detail").assertIsDisplayed()
        composeRule.onAllNodesWithText("盗作").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_detail_back").performClick()
        composeRule.onNodeWithTag("screen_catalog").assertIsDisplayed()
    }

    @Test
    fun page4_playlistsScreenCreateOpenDetailAndPlayAll() {
        val controller = seededController()
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        composeRule.onNodeWithTag("nav_playlists").performClick()
        composeRule.onNodeWithTag("screen_playlists").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_create_button").performClick()
        composeRule.onNodeWithTag("playlist_name_input").performTextInput("夏日歌单")
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("playlist_confirm_create").performClick()
        composeRule.mainClock.advanceTimeBy(5_000L)

        val createdId = controller.state.value.playlists.single().id
        controller.addTrackToPlaylist(createdId, "t1")
        composeRule.mainClock.advanceTimeBy(5_000L)
        composeRule.mainClock.autoAdvance = true

        composeRule.onNodeWithTag("playlist_item_$createdId").performClick()
        composeRule.onNodeWithTag("screen_playlist_detail").assertIsDisplayed()
        composeRule.onNodeWithTag("playlist_play_all").performClick()
        assertEquals("t1", controller.state.value.currentTrackId)

        composeRule.onNodeWithTag("playlist_detail_back").performClick()
        composeRule.onNodeWithTag("screen_playlists").assertIsDisplayed()
    }

    @Test
    fun page5_settingsScreenSwitchesThemesAndPlaybackMode() {
        val controller = seededController()
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = {},
            )
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("screen_settings").assertIsDisplayed()

        composeRule.onNodeWithTag("settings_remember_progress").performClick()
        assertFalse(controller.state.value.rememberProgress)

        composeRule.onNodeWithTag("settings_cycle_mode").performClick()
        assertEquals(PlaybackMode.REPEAT_ONE, controller.state.value.playbackMode)

        composeRule.onNodeWithTag("screen_settings").performScrollToNode(hasTestTag("settings_theme_entry"))
        composeRule.onNodeWithTag("settings_theme_entry").performClick()
        composeRule.onNodeWithTag("screen_settings").performScrollToNode(hasTestTag("theme_option_MOONLIGHT_DARK"))
        composeRule.onNodeWithTag("theme_option_MOONLIGHT_DARK").performClick()
        assertEquals(ThemePreset.MOONLIGHT_DARK, controller.state.value.themePreset)
    }

    @Test
    fun page6_nowPlayingScreenExpandsDisplaysLyricsAndControlsPlayback() {
        val controller = seededController()
        controller.playTrack("t1")
        var lyricsImportCalls = 0
        composeRule.setContent {
            YorushikaApp(
                controller = controller,
                onRequestImportAudio = {},
                onRequestImportLyrics = { lyricsImportCalls++ },
            )
        }

        composeRule.onNodeWithTag("mini_player_bar").performClick()
        composeRule.onNodeWithTag("screen_now_playing").assertIsDisplayed()
        composeRule.onNodeWithText("花吹雪が舞う").assertIsDisplayed()

        // Tap lyrics card to expand full-screen lyrics view, then collapse back to cover view
        composeRule.onNodeWithTag("now_playing_lyrics_card").performClick()
        composeRule.onNodeWithTag("screen_fullscreen_lyrics").assertIsDisplayed()
        composeRule.runOnIdle { controller.syncPlaybackProgress(6200L, 290000L, true) }
        composeRule.waitForIdle()
        val viewport = composeRule.onNodeWithTag("lyrics_centered_viewport", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val activeLine = composeRule.onNodeWithTag("now_playing_lyric_line_1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("Active lyric should be centered in the scroll viewport",
            kotlin.math.abs(activeLine.center.y - viewport.center.y) < viewport.height * 0.12f)
        composeRule.onNodeWithTag("now_playing_collapse").performClick()
        composeRule.onNodeWithTag("now_playing_lyrics_card").assertIsDisplayed()

        // Adjust lyrics offset
        composeRule.onNodeWithTag("now_playing_lyric_tools").performClick()
        composeRule.onNodeWithTag("lyrics_offset_plus").performClick()
        assertEquals(500L, controller.state.value.currentLyrics?.offsetMs)

        // Toggle play/pause
        composeRule.onNodeWithTag("now_playing_play_pause").performClick()
        assertFalse(controller.state.value.isPlaying)

        // Skip next
        composeRule.onNodeWithTag("now_playing_next").performClick()
        assertEquals("t2", controller.state.value.currentTrackId)

        // Import lyrics button opens 3-track selector dialog (G01)
        composeRule.onNodeWithTag("now_playing_tools").performClick()
        composeRule.onNodeWithTag("now_playing_import_lyrics").performClick()
        composeRule.onNodeWithTag("lyrics_import_track_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("import_lyric_track_ORIGINAL").performClick()
        assertEquals(1, lyricsImportCalls)

        // Collapse back to main scaffold
        composeRule.onNodeWithTag("now_playing_collapse").performClick()
        composeRule.onNodeWithTag("screen_home").assertIsDisplayed()
    }
}
