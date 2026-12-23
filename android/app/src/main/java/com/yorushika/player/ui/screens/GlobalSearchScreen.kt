package com.yorushika.player.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorushika.player.core.*
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.components.SquareCoverArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun GlobalSearchScreen(state: PlayerUiState, controller: PlayerController, runNetwork: (() -> Unit) -> Unit) {
    val s = LocalAppStrings.current
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val local by produceState<List<LocalSearchHit>>(emptyList(), query, state.tracks, state.missingTrackIds) {
        value = emptyList()
        value = withContext(Dispatchers.Default) { GlobalSearch.local(state.tracks, query, state.missingTrackIds) }
    }
    val releases by produceState<List<YorushikaRelease>>(emptyList(), query) {
        value = emptyList()
        value = withContext(Dispatchers.Default) { GlobalSearch.catalog(query) }
    }
    var waiting by remember(query) { mutableStateOf(query.isNotBlank()) }
    LaunchedEffect(Unit) { focus.requestFocus() }
    DisposableEffect(controller) { onDispose { controller.clearGlobalSearch() } }
    LaunchedEffect(query) {
        controller.clearGlobalSearch()
        if (query.isNotBlank()) {
            delay(GlobalSearch.DEBOUNCE_MS)
            controller.searchGlobalOnline(query)
            waiting = false
        }
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
        // 退出按钮与大圆角胶囊搜索框并排，清爽利落
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { controller.openSecondary(null) },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
            }
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .testTag("global_query"),
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = s.close, modifier = Modifier.size(18.dp))
                        }
                    }
                } else null,
                placeholder = { Text(s.searchPlaceholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
            )
        }
        LazyColumn(Modifier.fillMaxWidth().testTag("global_results"), contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (query.isBlank()) {
                item { Text(s.searchEmptyHint) }
                return@LazyColumn
            }
            if (local.isNotEmpty()) item { SearchHeading(s.searchLocalSection) }
            items(local) { hit ->
                val t = hit.track
                val rel = CatalogData.releases.find { it.id == t.releaseId }
                SearchRow(t.title, if (hit.missing) s.searchMissingFile else t.artist, t.coverUrl.ifBlank { rel?.coverUrl.orEmpty() },
                    rel?.coverKey, !hit.missing) {
                    val queue = local.filterNot { it.missing }.map { it.track.id }
                    runNetwork { controller.playTrack(t.id, queue) }
                }
            }
            if (releases.isNotEmpty()) item { SearchHeading(s.searchCatalogSection) }
            items(releases) { release ->
                SearchRow(release.title, release.year, release.coverUrl, release.coverKey) {
                    controller.selectTab(AppTab.CATALOG)
                    controller.selectRelease(release.id)
                }
            }
            item { SearchHeading(s.searchOnlineSection) }
            if (waiting || state.globalOnlineLoading) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(Modifier.size(20.dp))
                        Text(s.searchSearching)
                    }
                }
            } else if (state.globalOnlineResults.isEmpty()) {
                if (local.isEmpty() && releases.isEmpty()) item { Text(s.searchNoResult) }
                item { Text(s.searchOffline, style = MaterialTheme.typography.bodySmall) }
            } else {
                items(state.globalOnlineResults) { t ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SearchRow(t.title, s.platformShortLabel(t.platform) + " · " + t.artist, t.coverUrl, null) {
                                runNetwork { controller.playGlobalOnlineTrack(t) }
                            }
                        }
                        if (t.platform == OnlinePlatform.NETEASE || t.platform == OnlinePlatform.QQ) {
                            IconButton(
                                onClick = { controller.saveOnlineTrackAsLink(t) },
                                modifier = Modifier.testTag("global_save_link_${t.id}"),
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = s.saveOnlineLinkAction)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHeading(label: String) {
    Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SearchRow(title: String, subtitle: String, url: String, key: String?, enabled: Boolean = true, play: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = play).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        SquareCoverArtwork(url, key, null, Modifier.size(44.dp), maxSizePx = 192)
        Column {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
    }
}
