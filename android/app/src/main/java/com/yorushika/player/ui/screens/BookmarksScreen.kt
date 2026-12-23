package com.yorushika.player.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.material.icons.rounded.Share
import com.yorushika.player.core.CatalogData
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.yorushika.player.core.LocalAppStrings
import com.yorushika.player.core.LyricBookmark
import com.yorushika.player.core.LyricsParser
import com.yorushika.player.core.PlayerUiState

@Composable
fun BookmarksScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onPlayBookmark: (LyricBookmark) -> Unit,
    onDeleteBookmark: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var card by remember { mutableStateOf<CardInput?>(null) }
    card?.let { CardStudio(it) { card = null } }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screen_bookmarks"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("bookmarks_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.bookmarksTitle, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.bookmarksSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.bookmarks.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.bookmarksEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(state.bookmarks, key = { it.id }) { bookmark ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayBookmark(bookmark) }
                        .testTag("bookmark_item_${bookmark.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "「${bookmark.lineText}」",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${bookmark.trackTitle} · ${bookmark.artist} · ${LyricsParser.formatTimestamp(bookmark.timeMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { onPlayBookmark(bookmark) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = strings.jumpToLinePlay, tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = {
                            val track=state.tracks.find{it.id==bookmark.trackId}
                            val release=CatalogData.releases.find{it.id==track?.releaseId}
                            card=CardInput(bookmark.trackId,bookmark.trackTitle,bookmark.artist,bookmark.lineText,
                                coverUrl=track?.coverUrl.orEmpty(),coverKey=release?.coverKey)
                        }) { Icon(Icons.Rounded.Share,strings.shareLyricCard) }
                        IconButton(onClick = { onDeleteBookmark(bookmark.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBookmark)
                        }
                    }
                }
            }
        }
    }
}
