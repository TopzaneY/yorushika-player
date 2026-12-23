package com.yorushika.player.ui.screens

import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.yorushika.player.core.*
import com.yorushika.player.data.audioAccessible
import com.yorushika.player.data.audioInfo
import com.yorushika.player.playback.PlayerController
import com.yorushika.player.ui.components.SquareCoverArtwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LibraryScreen(
    state: PlayerUiState,
    controller: PlayerController,
    onImportAudio: () -> Unit,
    onImportFolder: () -> Unit = {},
    onPlayTrack: (String, List<String>) -> Unit,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val visible = remember(state.tracks, state.libraryQuery, state.libraryFavoritesOnly, state.libraryFileState,
        state.librarySort, state.missingTrackIds) { state.filteredTracks }
    val ids = remember(visible) { visible.map { it.id } }
    var managing by remember { mutableStateOf(false) }
    var selected by remember(ids) { mutableStateOf(emptySet<String>()) }
    var remove by remember { mutableStateOf(emptySet<String>()) }
    var add by remember { mutableStateOf(emptyList<String>()) }
    var rename by remember { mutableStateOf<MediaTrack?>(null) }
    var info by remember { mutableStateOf<MediaTrack?>(null) }
    var editingPrefix by remember { mutableStateOf(false) }
    var relink by rememberSaveable { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val id = relink
        relink = null
        if (id != null && uri != null) scope.launch(Dispatchers.IO) {
            val readable = runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.audioAccessible(uri.toString())
            }.getOrDefault(false)
            if (readable) controller.relinkTrack(id, uri.toString()) else controller.notifyStatus(s.relinkFailed)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("screen_library")) {
        // 主标题独占一行，操作按钮下移到独立工具行，避免与主标题挤在一起
        Text(
            s.libraryTitle,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onImportAudio,
                modifier = Modifier.height(36.dp).testTag("library_import_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
            ) { Text(s.importShort) }
            OutlinedButton(
                onImportFolder,
                modifier = Modifier.height(36.dp).testTag("library_import_folder_button"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
            ) { Text(s.importFolderAction) }
            Spacer(Modifier.weight(1f))
            TextButton(
                { managing = !managing; selected = emptySet() },
                modifier = Modifier.height(36.dp).testTag("library_manage"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            ) {
                Text(if (managing) s.doneAction else s.libraryOrganize)
            }
        }
        state.folderImportReport?.let { report ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("library_folder_report"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (report.scanning) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(s.folderScanning, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                } else {
                    Text(
                        s.folderScanSummary(report.importedCount, report.duplicateCount, report.failedCount),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(controller::dismissFolderImportReport) { Text(s.close) }
                }
            }
        }
        if (managing) {
            Strip {
                Text(s.batchSelectedCount(selected.size))
                TextButton({ selected = if (selected.size == ids.size) emptySet() else ids.toSet() }) {
                    Text(if (selected.size == ids.size && ids.isNotEmpty()) s.deselectAllAction else s.selectAllAction)
                }
                TextButton({ add = ids.filter { it in selected } }, enabled = selected.isNotEmpty()) { Text(s.batchAddToPlaylistAction) }
                TextButton({ remove = selected }, enabled = selected.isNotEmpty()) { Text(s.batchRemoveAction) }
            }
        }
        LazyColumn(Modifier.fillMaxSize().testTag("library_list"), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                OutlinedTextField(state.libraryQuery, controller::updateLibraryQuery,
                    Modifier.fillMaxWidth().testTag("library_search_input"), singleLine = true,
                    placeholder = { Text(s.librarySearchHint) }, leadingIcon = { Icon(Icons.Rounded.Search, null) })
                Strip {
                    FilterChip(state.libraryFavoritesOnly, controller::toggleLibraryFavoritesOnly,
                        { Text(s.favorites + " (" + state.likedTracks.size + ")") }, Modifier.testTag("library_filter_favorites"))
                    LibrarySortMode.entries.forEach { sort ->
                        FilterChip(sort == state.librarySort, { controller.setLibrarySort(sort) }, {
                            Text(when (sort) {
                                LibrarySortMode.DEFAULT -> s.sortDefault
                                LibrarySortMode.NAME -> s.sortName
                                LibrarySortMode.PLAYS -> s.sortPlays
                            })
                        })
                    }
                }
                Strip {
                    FileStateFilter.entries.forEach { filter ->
                        FilterChip(filter == state.libraryFileState, { controller.setLibraryFileState(filter) }, {
                            Text(when (filter) {
                                FileStateFilter.ALL -> s.fileFilterAll + " (" + state.tracks.size + ")"
                                FileStateFilter.OK -> s.fileFilterOk
                                FileStateFilter.MISSING -> s.fileFilterMissing + " (" + state.missingTrackIds.size + ")"
                            })
                        })
                    }
                    TextButton({
                        checking = true
                        scope.launch {
                            withContext(Dispatchers.IO) { controller.recheckMissingFiles { context.audioAccessible(it.uri) } }
                            checking = false
                            controller.notifyStatus(s.libraryChecked)
                        }
                    }, enabled = !checking) { Text(s.recheckFiles) }
                    TextButton({ editingPrefix = true }, Modifier.testTag("library_default_prefix_button")) {
                        Text("${s.defaultPrefixTitle}: ${state.defaultArtistPrefix}")
                    }
                }
                if (state.missingTrackIds.isNotEmpty()) Text(s.missingFilesBanner(state.missingTrackIds.size),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            item { CollectionCard(state) }
            if (visible.isEmpty()) item {
                Text(if (state.tracks.isEmpty()) s.libraryEmptyTitle else s.libraryNoMatchTitle,
                    Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium)
                Text(if (state.tracks.isEmpty()) s.libraryEmptyHint else s.libraryNoMatchHint)
            }
            items(visible, key = { it.id }) { t ->
                val missing = t.id in state.missingTrackIds
                val chosen = t.id in selected
                var menu by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth().testTag("library_track_" + t.id)
                    .clickable(enabled = managing || !missing) {
                        if (managing) selected = if (chosen) selected - t.id else selected + t.id
                        else onPlayTrack(t.id, ids.filterNot { it in state.missingTrackIds })
                    }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (managing) Checkbox(chosen, null, Modifier.padding(end = 10.dp))
                    val release = CatalogData.releases.find { it.id == t.releaseId }
                    SquareCoverArtwork(t.coverUrl.ifBlank { release?.coverUrl.orEmpty() }, release?.coverKey,
                        null, Modifier.size(44.dp), maxSizePx = 192)
                    Column(Modifier.weight(1f).padding(start = 10.dp).alpha(if (missing) 0.6f else 1f)) {
                        Text(CatalogData.localizedSongTitle(t.title,state.creative.titleLanguage,state.appLanguage), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium,
                            color = if (state.currentTrackId == t.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        Text(if (missing) s.searchMissingFile else t.artist, style = MaterialTheme.typography.labelMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!managing) {
                        IconButton({ controller.toggleLike(t.id) }, Modifier.testTag("like_track_" + t.id)) {
                            Icon(if (t.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                if (t.liked) s.unlike else s.like, tint = MaterialTheme.colorScheme.primary)
                        }
                        Box {
                            IconButton({ menu = true }, Modifier.testTag("track_menu_" + t.id)) { Icon(Icons.Rounded.MoreVert, s.moreActions) }
                            DropdownMenu(menu, { menu = false }) {
                                if (missing) DropdownMenuItem({ Text(s.relinkAction) }, {
                                    menu = false
                                    relink = t.id
                                    picker.launch(arrayOf("audio/*"))
                                })
                                DropdownMenuItem({ Text(s.renameTrackTitle) }, { menu = false; rename = t })
                                DropdownMenuItem({ Text(s.fileInfoAction) }, { menu = false; info = t })
                                DropdownMenuItem({ Text(s.addToPlaylist) }, { menu = false; add = listOf(t.id) })
                                DropdownMenuItem({ Text(s.batchRemoveAction) }, { menu = false; remove = setOf(t.id) })
                            }
                        }
                    }
                }
            }
        }
    }
    if (remove.isNotEmpty()) LibraryDialog(s.removeConfirmTitle, { remove = emptySet() }) {
        Text(s.removeConfirmBody(remove.size))
        Button({
            val targets = remove
            remove = emptySet()
            selected = emptySet()
            scope.launch(Dispatchers.IO) { controller.removeTracks(targets) }
        }, Modifier.testTag("library_confirm_remove")) { Text(s.batchRemoveAction) }
    }
    if (add.isNotEmpty()) LibraryDialog(s.addToPlaylist, { add = emptyList() }) {
        if (state.playlists.isEmpty()) Text(s.playlistsEmptyTitle)
        state.playlists.forEach { list ->
            TextButton({
                controller.addTracksToPlaylist(list.id, add)
                add = emptyList()
                selected = emptySet()
            }) { Text(list.name + " (" + list.trackIds.size + ")") }
        }
    }
    rename?.let { track ->
        var title by remember(track.id) { mutableStateOf(track.title) }
        LibraryDialog(s.renameTrackTitle, { rename = null }) {
            OutlinedTextField(title, { title = it }, label = { Text(s.renameTrackHint) }, singleLine = true)
            Button({ controller.renameTrack(track.id, title); rename = null }, enabled = title.isNotBlank()) { Text(s.saveAction) }
        }
    }
    info?.let { track ->
        LibraryDialog(s.fileInfoTitle, { info = null }, s.close) {
            val data by produceState<FileInfo?>(null, track) { value = withContext(Dispatchers.IO) { context.audioInfo(track) } }
            data?.let { FileDetails(it) } ?: CircularProgressIndicator()
        }
    }
    if (editingPrefix) {
        var prefixDraft by remember(state.defaultArtistPrefix) { mutableStateOf(state.defaultArtistPrefix) }
        LibraryDialog(s.defaultPrefixTitle, { editingPrefix = false }) {
            OutlinedTextField(prefixDraft, { prefixDraft = it }, label = { Text(s.defaultPrefixHint) }, singleLine = true)
            Button({ controller.setDefaultArtistPrefix(prefixDraft); editingPrefix = false }) { Text(s.saveAction) }
        }
    }
}

@Composable
private fun Strip(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

@Composable
private fun LibraryDialog(title: String, dismiss: () -> Unit, close: String = LocalAppStrings.current.cancel, body: @Composable () -> Unit) {
    Dialog(onDismissRequest = dismiss) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            body()
            TextButton(dismiss) { Text(close) }
        }
    }
}

@Composable
private fun FileDetails(info: FileInfo) {
    val s = LocalAppStrings.current
    fun number(value: Int, unit: String = "") = if (value > 0) "$value$unit" else s.infoUnavailable
    Text(info.title)
    val fields = listOf(
        s.infoCodec to info.mimeType.ifBlank { s.infoUnavailable },
        s.infoSampleRate to number(info.sampleRateHz, " Hz"),
        s.infoBitDepth to number(info.bitDepth, " bit"),
        s.infoChannels to number(info.channelCount),
        s.infoBitrate to number(info.bitrateKbps, " kbps"),
        s.infoDuration to if (info.durationMs > 0) HomeTools.formatQuoteTime(info.durationMs) else s.infoUnavailable,
        s.infoSize to if (info.sizeBytes > 0) Formatter.formatFileSize(LocalContext.current, info.sizeBytes) else s.infoUnavailable,
        s.infoPath to info.uri,
    )
    fields.forEach { (label, value) -> Text("$label · $value", style = MaterialTheme.typography.bodyMedium) }
}

@Composable
private fun CollectionCard(state: PlayerUiState) {
    val s = LocalAppStrings.current
    var scope by rememberSaveable { mutableStateOf(CollectionScope.BAND) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val progress by produceState<CollectionProgress?>(null, state.tracks, scope, state.missingTrackIds,
        state.manualCatalogAssignments, state.catalogExclusions) {
        value = null
        value = withContext(Dispatchers.Default) {
            LibraryTools.collectionProgress(state.tracks, scope, state.missingTrackIds,
                state.manualCatalogAssignments, state.catalogExclusions)
        }
    }
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(12.dp)) {
        Text(s.collectionTitle, style = MaterialTheme.typography.titleSmall)
        Strip {
            FilterChip(scope == CollectionScope.BAND, { scope = CollectionScope.BAND }, { Text(s.collectionScopeBand) })
            FilterChip(scope == CollectionScope.ALL, { scope = CollectionScope.ALL }, { Text(s.collectionScopeAll) })
        }
        val p = progress
        if (p == null) LinearProgressIndicator(Modifier.fillMaxWidth()) else {
            LinearProgressIndicator(progress = { p.collected.toFloat() / p.total.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())
            Text(if (p.remaining == 0) s.collectionComplete(p.total) else s.collectionProgressLine(p.collected, p.total, p.remaining),
                Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall)
            if (p.remaining > 0) TextButton({ expanded = !expanded }) {
                Text(if (expanded) s.collectionHideMissing else s.collectionShowMissing)
            }
            if (expanded) p.missingByRelease.forEach { group ->
                Text(group.releaseTitle, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                Text(group.tracks.joinToString(" · "), Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
