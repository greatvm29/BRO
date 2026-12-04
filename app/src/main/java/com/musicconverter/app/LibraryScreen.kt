@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.musicconverter.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Comparator

private enum class LibraryView {
    HOME, SONGS, ALBUMS, ARTISTS, ALBUM_ARTISTS, GENRES, COMPOSERS, YEARS,
    FOLDERS, RECENTLY_ADDED, RECENTLY_PLAYED, MOST_PLAYED, QUEUE, CRATE, PLAYLISTS
}

@Composable
fun LibraryScreen(onGoToPress: () -> Unit) {
    val context = LocalContext.current
    val libraryPrefs = remember { context.getSharedPreferences("crate_library_settings", android.content.Context.MODE_PRIVATE) }
    val tracks by LocalLibrary.tracks.collectAsStateWithLifecycle()
    val playlists by LocalLibrary.playlists.collectAsStateWithLifecycle()
    val playCounts by LocalLibrary.playCounts.collectAsStateWithLifecycle()
    val lastPlayed by LocalLibrary.lastPlayed.collectAsStateWithLifecycle()
    val scanning by LocalLibrary.scanning.collectAsStateWithLifecycle()
    val libraryError by LocalLibrary.error.collectAsStateWithLifecycle()
    val player by AudioEngine.state.collectAsStateWithLifecycle()

    var view by rememberSaveable { mutableStateOf(LibraryView.HOME.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var openPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }
    var openGroupValue by rememberSaveable { mutableStateOf<String?>(null) }
    var granted by remember { mutableStateOf(LocalLibrary.hasPermission(context)) }
    var newPlaylistFor by remember { mutableStateOf<Track?>(null) }
    var showNewPlaylist by remember { mutableStateOf(false) }
    var showRenamePlaylist by remember { mutableStateOf(false) }
    var sortMode by rememberSaveable { mutableStateOf("Name") }
    var reverseSort by rememberSaveable { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = LocalLibrary.hasPermission(context)
        LocalLibrary.refresh(context)
    }

    val currentView = LibraryView.valueOf(view)
    val q = query.trim()
    fun matches(t: Track) = q.isEmpty() ||
        t.title.contains(q, ignoreCase = true) ||
        t.artist.contains(q, ignoreCase = true) ||
        t.album.contains(q, ignoreCase = true) ||
        t.albumArtist.contains(q, ignoreCase = true) ||
        t.genre.contains(q, ignoreCase = true) ||
        t.composer.contains(q, ignoreCase = true)

    val categoryTracks = (if (currentView == LibraryView.CRATE) tracks.filter { it.isCrate }
        else if (currentView == LibraryView.RECENTLY_ADDED) tracks.sortedByDescending { it.dateAdded }
        else if (currentView == LibraryView.RECENTLY_PLAYED) tracks.sortedByDescending { lastPlayed[it.id] ?: 0L }
            .filter { lastPlayed.containsKey(it.id) }
        else if (currentView == LibraryView.MOST_PLAYED) tracks.sortedByDescending { playCounts[it.id] ?: 0 }
            .filter { (playCounts[it.id] ?: 0) > 0 }
        else if (currentView == LibraryView.QUEUE) player.queue
        else tracks).filter(::matches)

    val openPlaylist = playlists.firstOrNull { it.id == openPlaylistId }
    val groupedTracks = (if (currentView == LibraryView.ALBUMS) categoryTracks.groupBy { it.album.ifBlank { "Unknown album" } }
        else if (currentView == LibraryView.ARTISTS) categoryTracks.groupBy { it.artist.ifBlank { "Unknown artist" } }
        else if (currentView == LibraryView.ALBUM_ARTISTS) categoryTracks.groupBy { it.albumArtist.ifBlank { it.artist.ifBlank { "Unknown album artist" } } }
        else if (currentView == LibraryView.GENRES) categoryTracks.filter { it.genre.isNotBlank() }.groupBy { it.genre }
        else if (currentView == LibraryView.COMPOSERS) categoryTracks.filter { it.composer.isNotBlank() }.groupBy { it.composer }
        else if (currentView == LibraryView.YEARS) categoryTracks.groupBy { if (it.year > 0) it.year.toString() else "Unknown year" }
        else if (currentView == LibraryView.FOLDERS) categoryTracks.groupBy { it.relativePath.ifBlank { "Unknown folder" }.trimEnd('/') }
        else emptyMap()).toSortedMap(String.CASE_INSENSITIVE_ORDER)
    val selectedGroupTracks = openGroupValue?.let { key -> groupedTracks[key] }
    val groupEntries = groupedTracks.entries.sortedBy { it.key.lowercase() }
    val displayGroups = (if (reverseSort) groupEntries.reversed() else groupEntries).associate { it.key to it.value }

    fun selectCategory(category: LibraryView) {
        view = category.name
        query = ""
        openPlaylistId = null
        openGroupValue = null
        sortMode = libraryPrefs.getString("sort_${category.name}", if (category == LibraryView.RECENTLY_ADDED) "Date added" else "Name") ?: "Name"
        reverseSort = libraryPrefs.getBoolean("reverse_${category.name}", false)
    }

    val categoryItems = listOf(
        Triple(LibraryView.SONGS, "Songs", tracks.size),
        Triple(LibraryView.ALBUMS, "Albums", tracks.map { it.album }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.ARTISTS, "Artists", tracks.map { it.artist }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.ALBUM_ARTISTS, "Album artists", tracks.map { it.albumArtist.ifBlank { it.artist } }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.GENRES, "Genres", tracks.map { it.genre }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.COMPOSERS, "Composers", tracks.map { it.composer }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.YEARS, "Years", tracks.map { it.year }.filter { it > 0 }.distinct().size),
        Triple(LibraryView.FOLDERS, "Folders", tracks.map { it.relativePath }.filter { it.isNotBlank() }.distinct().size),
        Triple(LibraryView.RECENTLY_ADDED, "Recently added", tracks.size),
        Triple(LibraryView.RECENTLY_PLAYED, "Recently played", lastPlayed.size),
        Triple(LibraryView.MOST_PLAYED, "Most played", playCounts.count { it.value > 0 }),
        Triple(LibraryView.QUEUE, "Queue", player.queue.size),
        Triple(LibraryView.PLAYLISTS, "Playlists", playlists.size),
        Triple(LibraryView.CRATE, "Crate", tracks.count { it.isCrate })
    )

    Column(modifier = Modifier.fillMaxSize().background(Crate.Ink).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentView != LibraryView.HOME) {
                TextButton(onClick = { selectCategory(LibraryView.HOME) }) { Text("‹", color = Crate.Amber, fontSize = 26.sp) }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (currentView == LibraryView.HOME) "LIBRARY" else categoryItems.firstOrNull { it.first == currentView }?.second?.uppercase() ?: currentView.name,
                    color = Crate.Text, fontWeight = FontWeight.Black, fontSize = 21.sp, letterSpacing = 3.sp
                )
                Text(if (scanning) "scanning…" else "${tracks.size} tracks", color = Crate.Muted, fontSize = 11.sp)
            }
            if (currentView == LibraryView.HOME) {
                Pill("RESCAN", selected = false, onClick = { LocalLibrary.refresh(context) })
            } else {
                Box {
                    Pill("${sortMode.uppercase()} ${if (reverseSort) "↓" else "↑"}", false, { sortMenu = true })
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        listOf("Name", "Artist", "Album", "Date added", "Duration", "Play count").forEach { option ->
                            DropdownMenuItem(text = { Text("Sort by $option") }, onClick = {
                                sortMode = option
                                libraryPrefs.edit().putString("sort_${currentView.name}", option).apply()
                                sortMenu = false
                            })
                        }
                        DropdownMenuItem(text = { Text(if (reverseSort) "Ascending" else "Reverse order") }, onClick = {
                            reverseSort = !reverseSort
                            libraryPrefs.edit().putBoolean("reverse_${currentView.name}", reverseSort).apply()
                            sortMenu = false
                        })
                    }
                }
            }
        }

        if (!granted) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Crate.SurfaceHigh).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allow audio access to browse your full music collection.", color = Crate.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Pill("ALLOW", true, {
                    permissionLauncher.launch(
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU)
                            arrayOf(LocalLibrary.audioPermission(), android.Manifest.permission.POST_NOTIFICATIONS)
                        else arrayOf(LocalLibrary.audioPermission())
                    )
                })
            }
        }
        libraryError?.let { Text(it, color = Crate.Danger, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) }

        if (currentView == LibraryView.HOME) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(categoryItems, key = { it.first.name }) { (category, label, count) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { selectCategory(category) }.padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val categoryGlyph = if (category == LibraryView.ALBUMS || category == LibraryView.YEARS) Glyph.DISC
                            else if (category == LibraryView.QUEUE || category == LibraryView.PLAYLISTS) Glyph.LIST
                            else if (category == LibraryView.RECENTLY_PLAYED || category == LibraryView.MOST_PLAYED) Glyph.REPEAT
                            else if (category == LibraryView.GENRES || category == LibraryView.COMPOSERS) Glyph.SLIDERS
                            else Glyph.PLAY
                        Box(Modifier.size(38.dp).clip(RoundedCornerShape(50)).background(Crate.Violet.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                            GlyphIcon(categoryGlyph, Crate.Violet, Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(label, color = Crate.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(count.toString(), color = Crate.Muted, fontSize = 12.sp)
                        Text("  ›", color = Crate.Muted, fontSize = 22.sp)
                    }
                }
            }
        } else {
            if (currentView != LibraryView.PLAYLISTS || openPlaylist != null) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Search this category", color = Crate.Muted) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Crate.Text, unfocusedTextColor = Crate.Text,
                        focusedBorderColor = Crate.Amber, unfocusedBorderColor = Crate.Line,
                        cursorColor = Crate.Amber
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (currentView == LibraryView.PLAYLISTS && openPlaylist == null) {
                    PlaylistList(playlists = playlists, onOpen = { openPlaylistId = it.id }, onNew = { showNewPlaylist = true })
                } else if (groupedTracks.isNotEmpty() && selectedGroupTracks == null) {
                    BrowseGroupList(
                        groups = displayGroups,
                        kind = currentView.name,
                        onOpen = { openGroupValue = it },
                        onPlayAll = { AudioEngine.play(it, 0) }
                    )
                } else {
                    val baseList = if (currentView == LibraryView.QUEUE) player.queue
                        else if (openPlaylist != null) LocalLibrary.resolve(openPlaylist)
                        else selectedGroupTracks ?: categoryTracks
                    val comparator: Comparator<Track> = if (sortMode == "Artist") compareBy<Track> { it.artist.lowercase() }.thenBy { it.title.lowercase() }
                        else if (sortMode == "Album") compareBy<Track> { it.album.lowercase() }.thenBy { it.title.lowercase() }
                        else if (sortMode == "Date added") compareBy<Track> { it.dateAdded }
                        else if (sortMode == "Duration") compareBy<Track> { it.durationMs }
                        else if (sortMode == "Play count") compareBy<Track> { playCounts[it.id] ?: 0 }
                        else compareBy<Track> { it.title.lowercase() }
                    val list = if (openPlaylist != null || currentView == LibraryView.QUEUE) baseList.filter(::matches)
                        else (baseList.filter(::matches).sortedWith(comparator)).let { if (reverseSort) it.reversed() else it }
                    TrackList(
                        list = list,
                        playlists = playlists,
                        currentId = player.current?.id,
                        header = {
                            if (currentView == LibraryView.QUEUE) PlaylistHeader(
                                name = "Up next", count = list.size,
                                onBack = { selectCategory(LibraryView.HOME) },
                                onPlay = { if (list.isNotEmpty()) AudioEngine.skipTo(0) },
                                onShuffle = { AudioEngine.play(list.shuffled(), 0) },
                                onDelete = { AudioEngine.clearQueue() }
                            ) else if (selectedGroupTracks != null && openGroupValue != null) PlaylistHeader(
                                name = openGroupValue!!, count = list.size,
                                onBack = { openGroupValue = null },
                                onPlay = { AudioEngine.play(list, 0) },
                                onShuffle = { AudioEngine.play(list.shuffled(), 0) },
                                onDelete = { openGroupValue = null }, deleteLabel = null
                            ) else if (openPlaylist != null) PlaylistHeader(
                                name = openPlaylist.name, count = list.size,
                                onBack = { openPlaylistId = null },
                                onPlay = { AudioEngine.play(list, 0) },
                                onShuffle = { AudioEngine.play(list.shuffled(), 0) },
                                onDelete = { LocalLibrary.deletePlaylist(openPlaylist.id); openPlaylistId = null },
                                onRename = { showRenamePlaylist = true }
                            ) else if (list.isNotEmpty()) Row(
                                Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Pill("PLAY ALL", true, { AudioEngine.play(list, 0) })
                                Pill("SHUFFLE", false, { AudioEngine.play(list.shuffled(), 0) })
                            }
                        },
                        emptyText = if (currentView == LibraryView.QUEUE) "Your queue is empty. Add tracks from any library category."
                            else if (openPlaylist != null) "This playlist is empty. Use the track menu to add songs."
                            else if (currentView == LibraryView.RECENTLY_PLAYED || currentView == LibraryView.MOST_PLAYED) "Playback history will appear here as you listen."
                            else if (q.isNotEmpty()) "No tracks match ‘$q’."
                            else "No music found in this category.",
                        onPlay = { index -> AudioEngine.play(list, index) },
                        onPlayNext = { AudioEngine.playNext(it) },
                        onAddToQueue = { AudioEngine.addToQueue(it) },
                        onAddToPlaylist = { track, id -> LocalLibrary.addToPlaylist(id, track.id) },
                        onNewPlaylist = { track -> newPlaylistFor = track; showNewPlaylist = true },
                        onRemoveFromPlaylist = if (openPlaylist != null) ({ _, track: Track -> LocalLibrary.removeFromPlaylist(openPlaylist.id, track.id) })
                            else if (currentView == LibraryView.QUEUE) ({ index: Int, _ -> AudioEngine.removeFromQueue(index) })
                            else null,
                        onMoveInPlaylist = openPlaylist?.let { playlist -> { from: Int, to: Int, _: Track -> LocalLibrary.movePlaylistTrack(playlist.id, from, to) } },
                        onGoToPress = onGoToPress,
                        showPressHint = currentView == LibraryView.CRATE && tracks.none { it.isCrate }
                    )
                }
            }
        }
    }

    if (showRenamePlaylist && openPlaylist != null) {
        NameDialog(
            title = "Rename playlist", initial = openPlaylist.name,
            onDismiss = { showRenamePlaylist = false },
            onConfirm = { name -> LocalLibrary.renamePlaylist(openPlaylist.id, name); showRenamePlaylist = false }
        )
    }

    if (showNewPlaylist) {
        NameDialog(
            title = "New playlist", initial = "",
            onDismiss = { showNewPlaylist = false; newPlaylistFor = null },
            onConfirm = { name ->
                val first = newPlaylistFor
                LocalLibrary.createPlaylist(name, if (first != null) listOf(first.id) else emptyList())
                showNewPlaylist = false
                newPlaylistFor = null
            }
        )
    }
}

@Composable
private fun BrowseGroupList(
    groups: Map<String, List<Track>>,
    kind: String,
    onOpen: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (groups.isEmpty()) {
            item { Text("Nothing to browse yet.", color = Crate.Muted, fontSize = 13.sp) }
        }
        items(groups.entries.toList(), key = { it.key }) { entry ->
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Crate.Surface)
                    .clickable { onOpen(entry.key) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArt(entry.value.firstOrNull(), 52.dp, corner = 8.dp, px = 112)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(entry.key, color = Crate.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${entry.value.size} tracks", color = Crate.Muted, fontSize = 11.sp)
                }
                Pill("PLAY", false, { onPlayAll(entry.value) })
            }
        }
    }
}

@Composable
private fun PlaylistList(playlists: List<Playlist>, onOpen: (Playlist) -> Unit, onNew: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Pill("+ NEW PLAYLIST", selected = true, onClick = onNew) }
        if (playlists.isEmpty()) {
            item {
                Text("No playlists yet.", color = Crate.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            }
        }
        items(playlists, key = { it.id }) { p ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Crate.Surface)
                    .clickable { onOpen(p) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.LIST, Crate.Amber, Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, color = Crate.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${LocalLibrary.resolve(p).size} songs", color = Crate.Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PlaylistHeader(
    name: String,
    count: Int,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onDelete: () -> Unit,
    deleteLabel: String? = "DELETE",
    onRename: (() -> Unit)? = null
) {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
        Text(name, color = Crate.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$count songs", color = Crate.Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("BACK", false, onBack)
            Pill("PLAY", true, onPlay)
            Pill("SHUFFLE", false, onShuffle)
            if (onRename != null) Pill("RENAME", false, onRename)
            if (deleteLabel != null) Pill(deleteLabel, false, onDelete)
        }
    }
}

@Composable
private fun TrackList(
    list: List<Track>,
    playlists: List<Playlist>,
    currentId: Long?,
    header: @Composable () -> Unit,
    emptyText: String,
    onPlay: (Int) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track, String) -> Unit,
    onNewPlaylist: (Track) -> Unit,
    onRemoveFromPlaylist: ((Int, Track) -> Unit)?,
    onMoveInPlaylist: ((Int, Int, Track) -> Unit)?,
    onGoToPress: () -> Unit,
    showPressHint: Boolean
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 12.dp)) {
        item { header() }
        if (list.isEmpty()) {
            item {
                Column(Modifier.padding(24.dp)) {
                    Text(emptyText, color = Crate.Muted, fontSize = 13.sp)
                    if (showPressHint) {
                        Spacer(Modifier.height(12.dp))
                        Pill("GO TO PRESS", selected = true, onClick = onGoToPress)
                    }
                }
            }
        }
        itemsIndexed(list, key = { index, track -> "${track.id}-$index" }) { index, track ->
            TrackRow(
                track = track,
                current = track.id == currentId,
                playlists = playlists,
                onClick = { onPlay(index) },
                onPlayNext = { onPlayNext(track) },
                onAddToQueue = { onAddToQueue(track) },
                onAddToPlaylist = { id -> onAddToPlaylist(track, id) },
                onNewPlaylist = { onNewPlaylist(track) },
                onRemoveFromPlaylist = onRemoveFromPlaylist?.let { f -> { f(index, track) } },
                onMoveUp = if (index > 0 && onMoveInPlaylist != null) ({ onMoveInPlaylist(index, index - 1, track) }) else null,
                onMoveDown = if (index < list.lastIndex && onMoveInPlaylist != null) ({ onMoveInPlaylist(index, index + 1, track) }) else null
            )
        }
    }
}

@Composable
private fun TrackRow(
    track: Track,
    current: Boolean,
    playlists: List<Playlist>,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: (String) -> Unit,
    onNewPlaylist: () -> Unit,
    onRemoveFromPlaylist: (() -> Unit)?,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { menu = true })
            .padding(horizontal = 24.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArt(track, 46.dp, corner = 8.dp, px = 96)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title, color = if (current) Crate.Amber else Crate.Text, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                listOf(track.artist.ifBlank { "Unknown artist" }, formatTime(track.durationMs)).joinToString(" \u00B7 "),
                color = Crate.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Box {
            GlyphButton(Glyph.MORE, 18.dp, Crate.Muted, onClick = { menu = true }, box = 40.dp)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Play next") }, onClick = { menu = false; onPlayNext() })
                DropdownMenuItem(text = { Text("Add to queue") }, onClick = { menu = false; onAddToQueue() })
                if (onMoveUp != null) DropdownMenuItem(text = { Text("Move up") }, onClick = { menu = false; onMoveUp() })
                if (onMoveDown != null) DropdownMenuItem(text = { Text("Move down") }, onClick = { menu = false; onMoveDown() })
                playlists.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("Add to ${p.name}") },
                        enabled = track.id !in p.trackIds,
                        onClick = { menu = false; onAddToPlaylist(p.id) }
                    )
                }
                DropdownMenuItem(text = { Text("New playlist\u2026") }, onClick = { menu = false; onNewPlaylist() })
                if (onRemoveFromPlaylist != null) {
                    DropdownMenuItem(text = { Text("Remove from playlist") }, onClick = { menu = false; onRemoveFromPlaylist() })
                }
            }
        }
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Crate.Surface,
        title = { Text(title, color = Crate.Text) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                placeholder = { Text("Name", color = Crate.Muted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Crate.Text, unfocusedTextColor = Crate.Text,
                    focusedBorderColor = Crate.Amber, unfocusedBorderColor = Crate.Line,
                    cursorColor = Crate.Amber
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) {
                Text("Create", color = Crate.Amber)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Crate.Muted) } }
    )
}
