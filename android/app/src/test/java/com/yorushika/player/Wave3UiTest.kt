package com.yorushika.player

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.yorushika.player.core.*
import com.yorushika.player.data.InMemoryPlayerRepository
import com.yorushika.player.online.OnlineMusicService
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.YorushikaApp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h800dp-xxhdpi")
class Wave3UiTest {
    @get:Rule val ui = createComposeRule()
    private val controller = PlayerController(
        InMemoryPlayerRepository(initialTracks = listOf(
            MediaTrack("a", "Piano A", uri = "content://a"),
            MediaTrack("b", "Piano B", uri = "content://b"),
            MediaTrack("c", "Piano C", uri = "content://c"),
            MediaTrack("d", "Strings", uri = "content://d"),
        )),
        onlineMusicService = object : OnlineMusicService {
            override fun searchTracks(platform: OnlinePlatform, query: String) = emptyList<OnlineTrack>()
            override fun fetchPlaylist(platform: OnlinePlatform, playlistId: String) = null
            override fun resolveStreamUrl(track: OnlineTrack) = null
        },
    )

    @Test
    fun homeSearchFiltersMissingFromPlaybackQueue() {
        controller.setAppLanguage(AppLanguage.EN)
        controller.setThemePreset(ThemePreset.CHARCOAL_DARK)
        controller.recheckMissingFiles { it.id != "b" }
        ui.setContent { YorushikaApp(controller, {}, {}) }
        ui.onNodeWithTag("home_search").performClick()
        ui.onNodeWithTag("global_query").performTextInput("piano")
        ui.waitUntil(5000) { ui.onAllNodesWithText("Piano B").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Piano B").assertIsNotEnabled()
        ui.onNodeWithText("Piano A").performClick()
        assertEquals(listOf("a", "c"), controller.state.value.queueIds)
        assertEquals("a", controller.state.value.currentTrackId)
    }

    @Test
    fun defaultQuoteOpensCreationAndLongPressPreviewsWithoutNavigating() {
        ui.setContent { YorushikaApp(controller, {}, {}) }
        val home = ui.onNodeWithTag("screen_home")
        home.performScrollToNode(hasTestTag("home_release_second-person"))
        ui.onNodeWithTag("home_release_second-person").performTouchInput { longClick() }
        ui.onNodeWithTag("home_preview").assertIsDisplayed()
        assertEquals(AppTab.HOME, controller.state.value.activeTab)
        ui.onNodeWithTag("home_preview").performClick()
        home.performScrollToNode(hasTestTag("home_bookmark_card"))
        ui.onNodeWithTag("home_bookmark_card").performClick()
        assertEquals("creation", controller.state.value.selectedReleaseId)
        assertEquals(AppTab.CATALOG, controller.state.value.activeTab)
    }

    @Test
    fun removalRequiresConfirmationAndOnlyAffectsVisibleSelection() {
        controller.selectTab(AppTab.LIBRARY)
        controller.setThemePreset(ThemePreset.PAPER_LIGHT)
        ui.setContent { YorushikaApp(controller, {}, {}) }
        ui.onNodeWithTag("library_search_input").performTextInput("Piano")
        ui.onNodeWithTag("library_manage").performClick()
        ui.onNodeWithText("全选").performClick()
        ui.onNodeWithText("移出曲库").performScrollTo().performClick()
        ui.onNodeWithTag("library_confirm_remove").assertIsDisplayed()
        assertEquals(4, controller.state.value.tracks.size)
        ui.onNodeWithText("取消").performClick()
        assertEquals(4, controller.state.value.tracks.size)
        ui.onNodeWithText("移出曲库").performScrollTo().performClick()
        ui.onNodeWithTag("library_confirm_remove").performClick()
        ui.waitUntil(5000) { controller.state.value.tracks.size == 1 }
        assertEquals("d", controller.state.value.tracks.single().id)
    }
}
