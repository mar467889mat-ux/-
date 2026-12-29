package com.lebichek.glassmusic

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Track(val id: Long, val title: String, val artist: String, val album: String, val uri: android.net.Uri, val duration: Long)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) setContent { GlassMusicScreen() }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED) {
            setContent { GlassMusicScreen() }
        } else {
            setContent { PermissionScreen { permission.launch(p) } }
        }
    }
    override fun onDestroy() { player?.release(); player = null; super.onDestroy() }

    @Composable private fun PermissionScreen(onGrant: () -> Unit) {
        GlassBackground {
            Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.LibraryMusic, null, tint = Color.White, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(20.dp))
                Text("Твоя музыка. Без ограничений.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Разреши доступ к аудиофайлам, чтобы Glass Music нашёл музыку на устройстве.", color = Color(0xFFCBC8DA), modifier = Modifier.padding(vertical = 16.dp))
                Button(onClick = onGrant, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB7A1FF))) { Text("Разрешить", color = Color(0xFF171124)) }
            }
        }
    }

    @Composable private fun GlassMusicScreen() {
        var tracks by remember { mutableStateOf(emptyList<Track>()) }
        var selected by remember { mutableStateOf<Track?>(null) }
        var playing by remember { mutableStateOf(false) }
        var query by remember { mutableStateOf("") }
        var tab by remember { mutableStateOf("Песни") }
        LaunchedEffect(Unit) { tracks = loadTracks() }
        val filtered = tracks.filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }
        GlassBackground {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("GLASS MUSIC", color = Color(0xFFBDAAFF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text("Медиатека", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = .10f), modifier = Modifier.size(46.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFFD1C4FF), modifier = Modifier.padding(11.dp))
                    }
                }
                OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), placeholder = { Text("Найти песню или исполнителя", color = Color(0xFFAAA5B8)) }, leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xFFD1C4FF)) }, singleLine = true, shape = RoundedCornerShape(22.dp), colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFFBDAAFF), unfocusedBorderColor = Color.White.copy(alpha = .16f), cursorColor = Color.White))
                Row(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    listOf("Песни", "Альбомы", "Исполнители").forEach { item ->
                        val active = tab == item
                        Surface(shape = CircleShape, color = if (active) Color(0xFFBDAAFF) else Color.White.copy(alpha = .09f), modifier = Modifier.clickable { tab = item }) {
                            Text(item, color = if (active) Color(0xFF211833) else Color.White, modifier = Modifier.padding(horizontal = 17.dp, vertical = 9.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Row(Modifier.padding(horizontal = 22.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (tab == "Песни") "Все треки" else tab, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("${filtered.size} треков", color = Color(0xFFAAA5B8), fontSize = 12.sp)
                }
                if (tracks.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.MusicOff, null, tint = Color(0xFFBDAAFF), modifier = Modifier.size(48.dp))
                            Text("Музыка пока не найдена", color = Color.White, modifier = Modifier.padding(top = 12.dp))
                            Text("Добавь аудиофайлы на устройство", color = Color(0xFFAAA5B8), fontSize = 12.sp)
                        }
                    }
                } else {
                    val shown = when (tab) {
                        "Альбомы" -> filtered.distinctBy { it.album }
                        "Исполнители" -> filtered.distinctBy { it.artist }
                        else -> filtered
                    }
                    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp)) {
                        items(shown, key = { it.id }) { track ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable {
                                selected = track
                                player?.setMediaItem(MediaItem.fromUri(track.uri))
                                player?.prepare()
                                player?.play()
                                playing = true
                            }.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(13.dp), color = Color(0xFF55447C).copy(alpha = .65f), modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.MusicNote, null, tint = Color(0xFFD9CCFF), modifier = Modifier.padding(12.dp))
                                }
                                Column(Modifier.weight(1f).padding(start = 13.dp)) {
                                    Text(if (tab == "Альбомы") track.album else if (tab == "Исполнители") track.artist else track.title, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (tab == "Песни") track.artist else "${tracks.count { if (tab == "Альбомы") it.album == track.album else it.artist == track.artist }} треков", color = Color(0xFFAAA5B8), fontSize = 12.sp, maxLines = 1)
                                }
                                if (selected?.id == track.id) Icon(Icons.Rounded.Equalizer, null, tint = Color(0xFFCCB9FF), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                selected?.let { current ->
                    Surface(color = Color(0xFF302744).copy(alpha = .92f), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.navigationBarsPadding().padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF6B5796), modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.Album, null, tint = Color.White, modifier = Modifier.padding(10.dp)) }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(current.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(current.artist, color = Color(0xFFBDB4D0), fontSize = 12.sp)
                            }
                            IconButton(onClick = { if (playing) player?.pause() else player?.play(); playing = !playing }) {
                                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            IconButton(onClick = {
                                val i = tracks.indexOfFirst { it.id == current.id }
                                val next = tracks.getOrNull((i + 1).coerceAtMost(tracks.lastIndex))
                                if (next != null) { selected = next; player?.setMediaItem(MediaItem.fromUri(next.uri)); player?.prepare(); player?.play(); playing = true }
                            }) { Icon(Icons.Rounded.SkipNext, null, tint = Color.White, modifier = Modifier.size(29.dp)) }
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadTracks(): List<Track> = withContext(Dispatchers.IO) {
        val list = mutableListOf<Track>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION)
        contentResolver.query(collection, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC")?.use { cursor ->
            val id = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val duration = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (cursor.moveToNext()) {
                val trackId = cursor.getLong(id)
                list += Track(trackId, cursor.getString(title) ?: "Без названия", cursor.getString(artist) ?: "Неизвестный исполнитель", cursor.getString(album) ?: "Без альбома", ContentUris.withAppendedId(collection, trackId), cursor.getLong(duration))
            }
        }
        list
    }
}

@Composable private fun GlassBackground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF100D19), Color(0xFF211A32), Color(0xFF111522))))) {
        Box(Modifier.offset(x = 180.dp, y = 70.dp).size(220.dp).blur(90.dp).background(Color(0xFF7655C8), CircleShape))
        Box(Modifier.offset(x = (-70).dp, y = 420.dp).size(200.dp).blur(90.dp).background(Color(0xFF315B9B), CircleShape))
        content()
    }
}
