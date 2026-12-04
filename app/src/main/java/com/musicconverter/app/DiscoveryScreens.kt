
package com.musicconverter.app

import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen() {
    val tracks by LocalLibrary.tracks.collectAsState()
    val player by AudioEngine.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var recent by rememberSaveable { mutableStateOf(listOf<String>()) }
    val q = query.trim()
    val results = remember(tracks, q) {
        if (q.isBlank()) emptyList() else tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) ||
                it.albumArtist.contains(q, true) || it.genre.contains(q, true) || it.composer.contains(q, true)
        }.take(500)
    }

    Column(Modifier.fillMaxSize().background(Crate.Ink)) {
        Text("SEARCH", color = Crate.Text, fontSize = 21.sp, fontWeight = FontWeight.Black,
            letterSpacing = 4.sp, modifier = Modifier.padding(start = 22.dp, top = 18.dp, bottom = 12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Songs, albums, artists, genres…", color = Crate.Muted) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Crate.Text, unfocusedTextColor = Crate.Text,
                focusedBorderColor = Crate.Amber, unfocusedBorderColor = Crate.Line,
                cursorColor = Crate.Amber
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
        )
        if (q.isBlank()) {
            Text("RECENT SEARCHES", color = Crate.Muted, fontSize = 11.sp, letterSpacing = 2.sp,
                modifier = Modifier.padding(start = 22.dp, top = 22.dp, bottom = 8.dp))
            if (recent.isEmpty()) {
                Text("Search your music collection by track, album, artist, genre or composer.",
                    color = Crate.Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
            } else {
                recent.forEach { term ->
                    Row(Modifier.fillMaxWidth().clickable { query = term }.padding(horizontal = 22.dp, vertical = 10.dp)) {
                        Text(term, color = Crate.Text, modifier = Modifier.weight(1f))
                        Text("↗", color = Crate.Muted)
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${results.size} TRACKS", color = Crate.Muted, fontSize = 11.sp, letterSpacing = 1.5.sp, modifier = Modifier.weight(1f))
                if (results.isNotEmpty()) Pill("PLAY ALL", true, {
                    recent = (listOf(q) + recent.filterNot { it.equals(q, true) }).take(8)
                    AudioEngine.play(results, 0)
                })
            }
            LazyColumn(contentPadding = PaddingValues(bottom = 20.dp)) {
                if (results.isEmpty()) item {
                    Text("No matches found.", color = Crate.Muted, fontSize = 13.sp, modifier = Modifier.padding(22.dp))
                }
                items(results, key = { it.id }) { track ->
                    var menu by remember(track.id) { mutableStateOf(false) }
                    val artistLine = track.artist.ifBlank { "Unknown artist" }
                    val albumLine = track.album.ifBlank { "Unknown album" }
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(
                            onClick = {
                                recent = (listOf(q) + recent.filterNot { it.equals(q, true) }).take(8)
                                AudioEngine.play(results, results.indexOfFirst { it.id == track.id })
                            },
                            onLongClick = { menu = true }
                        ).padding(horizontal = 20.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArt(track, 46.dp, corner = 7.dp, px = 96)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = if (track.id == player.current?.id) Crate.Amber else Crate.Text,
                                fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$artistLine · $albumLine",
                                color = Crate.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box {
                            Text("⋮", color = Crate.Muted, fontSize = 22.sp,
                                modifier = Modifier.clickable { menu = true }.padding(horizontal = 8.dp))
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Play next") }, onClick = { menu = false; AudioEngine.playNext(track) })
                                DropdownMenuItem(text = { Text("Add to queue") }, onClick = { menu = false; AudioEngine.addToQueue(track) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MenuScreen(onOpenPress: () -> Unit, onOpenSettings: () -> Unit) {
    var showAbout by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Crate.Ink)) {
        Text("MORE", color = Crate.Text, fontSize = 21.sp, fontWeight = FontWeight.Black,
            letterSpacing = 4.sp, modifier = Modifier.padding(start = 22.dp, top = 18.dp, bottom = 18.dp))
        MenuRow("Music converter", "Download and prepare tracks for your library", Glyph.DISC, onOpenPress)
        MenuRow("Settings", "Playback, library, interface and audio options", Glyph.SLIDERS, onOpenSettings)
        MenuRow("About Crate", "Version, acknowledgements and open-source notices", Glyph.LIST) { showAbout = true }
    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false }, containerColor = Crate.Surface,
            title = { Text("Crate", color = Crate.Text) },
            text = { Text("A local music player and music preparation tool. Playback is powered by Android Media3; audio effects depend on device support.", color = Crate.Muted) },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close", color = Crate.Amber) } }
        )
    }
}

@Composable
private fun MenuRow(title: String, subtitle: String, glyph: Glyph, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Crate.SurfaceHigh), contentAlignment = Alignment.Center) {
            GlyphIcon(glyph, Crate.Amber, Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Crate.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Crate.Muted, fontSize = 11.sp)
        }
        Text("›", color = Crate.Muted, fontSize = 22.sp)
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("crate_ui_settings", android.content.Context.MODE_PRIVATE) }
    var dynamicBackground by remember { mutableStateOf(prefs.getBoolean("dynamic_background", true)) }
    var showVisualizer by remember { mutableStateOf(prefs.getBoolean("show_visualizer", true)) }
    var layout by remember { mutableStateOf(prefs.getString("player_layout", "Default") ?: "Default") }

    Column(Modifier.fillMaxSize().background(Crate.Ink)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = Crate.Amber, fontSize = 28.sp, modifier = Modifier.clickable(onClick = onBack).padding(end = 14.dp))
            Text("SETTINGS", color = Crate.Text, fontSize = 21.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        }
        Text("INTERFACE", color = Crate.Muted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(start = 22.dp, top = 8.dp, bottom = 8.dp))
        SettingSwitch("Dynamic artwork background", "Tint the player background from the current cover", dynamicBackground) {
            dynamicBackground = it; prefs.edit().putBoolean("dynamic_background", it).apply()
        }
        SettingSwitch("Spectrum visualizer", "Show the live spectrum on the player screen", showVisualizer) {
            showVisualizer = it; prefs.edit().putBoolean("show_visualizer", it).apply()
        }
        Text("PLAYER LAYOUT", color = Crate.Muted, fontSize = 11.sp, letterSpacing = 2.sp, modifier = Modifier.padding(start = 22.dp, top = 20.dp, bottom = 8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Default", "Alternative", "Full cover").forEach { option ->
                Pill(option.uppercase(), layout == option, {
                    layout = option; prefs.edit().putString("player_layout", option).apply()
                }, Modifier.weight(1f))
            }
        }
        Text("More playback, library and device-specific settings will be added with their corresponding working features.",
            color = Crate.Muted, fontSize = 12.sp, modifier = Modifier.padding(22.dp))
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 22.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Crate.Text, fontSize = 14.sp)
            Text(subtitle, color = Crate.Muted, fontSize = 11.sp)
        }
        Pill(if (checked) "ON" else "OFF", checked, { onChange(!checked) })
    }
}
