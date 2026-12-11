package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.ImportedSoundItem
import com.example.data.model.PostItem
import com.example.data.spotify.SpotifyPlaylistSummary
import com.example.data.spotify.SpotifySessionState
import com.example.data.spotify.SpotifyTrackItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.SoundPreviewPlayer
import com.example.ui.theme.PixgramTheme

private val SpotifyGreen = Color(0xFF1DB954)

data class SelectedAudioTrack(
    val title: String,
    val authorHandle: String,
    val source: String,
    val externalUrl: String = "",
    val previewUrl: String = "",
    val artworkUrl: String = ""
)

@Composable
fun AudioLibraryScreen(
    importedSounds: List<ImportedSoundItem>,
    spotifySession: SpotifySessionState,
    spotifyTracks: List<SpotifyTrackItem>,
    spotifyPlaylists: List<SpotifyPlaylistSummary>,
    isSpotifyLoading: Boolean,
    isSignedIn: Boolean,
    onConnectSpotify: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    onLoadSpotifySaved: () -> Unit,
    onLoadSpotifyPlaylist: (String) -> Unit,
    onSearchSpotify: (String) -> Unit,
    onImportSpotifyLink: (String) -> Unit,
    onSaveSpotifyTrack: (SpotifyTrackItem) -> Unit,
    onImportLocalAudio: (title: String, uri: String) -> Unit,
    onDeleteImportedSound: (String) -> Unit,
    onUseAudio: (SelectedAudioTrack) -> Unit,
    onRequireSignIn: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val soundPlayer = remember { SoundPreviewPlayer() }

    var activePlayingId by remember { mutableStateOf<String?>(null) }
    var spotifyLinkInput by remember { mutableStateOf("") }
    var spotifySearchInput by remember { mutableStateOf("") }
    var librarySearchQuery by remember { mutableStateOf("") }
    var spotifyBrowseTab by remember { mutableIntStateOf(0) } // 0 = Saved, 1 = Playlists, 2 = Search

    DisposableEffect(Unit) {
        onDispose { soundPlayer.stop() }
    }

    val togglePreview: (id: String, title: String, audioUrl: String) -> Unit = { id, title, audioUrl ->
        if (activePlayingId == id) {
            soundPlayer.stop()
            activePlayingId = null
        } else {
            activePlayingId = id
            soundPlayer.start(
                scope = scope,
                seedKey = title,
                audioUrl = audioUrl,
                context = context,
                onFinished = { activePlayingId = null }
            )
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (!isSignedIn) {
                onRequireSignIn()
                return@rememberLauncherForActivityResult
            }
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayTitle = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        val colIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (colIdx >= 0 && cursor.moveToFirst()) {
                            cursor.getString(colIdx)?.substringBeforeLast(".")
                        } else null
                    }
            }.getOrNull().orEmpty().ifBlank { "Original Audio Clip" }
            onImportLocalAudio(displayTitle, uri.toString())
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        soundPlayer.stop()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("audio_library_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.audio_library_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { runCatching { audioFilePicker.launch(arrayOf("audio/*")) } },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("import_device_audio_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AudioFile,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.import_device_audio_action),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Import Spotify Music Hub Card
                    item(key = "spotify_import_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SpotifyGreen.copy(alpha = 0.16f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.MusicNote,
                                                contentDescription = null,
                                                tint = SpotifyGreen,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.import_spotify_music_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                        Text(
                                            text = if (spotifySession.isConnected) {
                                                "Connected as ${spotifySession.userDisplayName}"
                                            } else {
                                                "Import tracks by Spotify link or connect your Spotify account"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk
                                        )
                                    }
                                    if (spotifySession.isConnected) {
                                        TextButton(
                                            onClick = onDisconnectSpotify,
                                            modifier = Modifier.testTag("spotify_disconnect_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.disconnect_spotify_action),
                                                color = palette.heartRed
                                            )
                                        }
                                    }
                                }

                                // Import via Spotify URL (oEmbed — works immediately)
                                OutlinedTextField(
                                    value = spotifyLinkInput,
                                    onValueChange = { spotifyLinkInput = it },
                                    placeholder = { Text(stringResource(R.string.import_spotify_link_hint)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Link,
                                            contentDescription = null,
                                            tint = palette.mutedInk
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = SpotifyGreen,
                                        unfocusedBorderColor = palette.hairline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spotify_link_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isSignedIn) {
                                                onRequireSignIn()
                                            } else {
                                                onImportSpotifyLink(spotifyLinkInput)
                                            }
                                        },
                                        enabled = spotifyLinkInput.isNotBlank() && !isSpotifyLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SpotifyGreen,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("import_spotify_link_button")
                                    ) {
                                        if (isSpotifyLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.import_spotify_link_action),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (!spotifySession.isConnected) {
                                        OutlinedButton(
                                            onClick = {
                                                if (!isSignedIn) onRequireSignIn() else onConnectSpotify()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("connect_spotify_oauth_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.connect_spotify_action),
                                                color = palette.ink,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (!spotifySession.isOAuthConfigured && !spotifySession.isConnected) {
                                    Text(
                                        text = stringResource(R.string.spotify_oauth_setup_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }

                                // Connected Spotify Library Browser
                                if (spotifySession.isConnected) {
                                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = spotifyBrowseTab == 0,
                                            onClick = {
                                                spotifyBrowseTab = 0
                                                onLoadSpotifySaved()
                                            },
                                            label = { Text("Liked Songs") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SpotifyGreen,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                        FilterChip(
                                            selected = spotifyBrowseTab == 1,
                                            onClick = { spotifyBrowseTab = 1 },
                                            label = { Text("Playlists (${spotifyPlaylists.size})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SpotifyGreen,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                        FilterChip(
                                            selected = spotifyBrowseTab == 2,
                                            onClick = { spotifyBrowseTab = 2 },
                                            label = { Text("Search") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = SpotifyGreen,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }

                                    if (spotifyBrowseTab == 2) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = spotifySearchInput,
                                                onValueChange = { spotifySearchInput = it },
                                                placeholder = { Text("Search songs or artists on Spotify") },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.Search, contentDescription = null)
                                                },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Button(
                                                onClick = { onSearchSpotify(spotifySearchInput) },
                                                enabled = spotifySearchInput.isNotBlank() && !isSpotifyLoading,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.ink,
                                                    contentColor = palette.canvas
                                                )
                                            ) {
                                                Text("Find")
                                            }
                                        }
                                    }

                                    if (spotifyBrowseTab == 1 && spotifyPlaylists.isNotEmpty()) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            spotifyPlaylists.take(6).forEach { playlist ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            spotifyBrowseTab = 0
                                                            onLoadSpotifyPlaylist(playlist.id)
                                                        }
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    PixgramMediaImage(
                                                        imageKey = playlist.artworkUrl.ifBlank { StarterShowcase.ASSET_NEON },
                                                        contentDescription = playlist.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = playlist.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = palette.ink,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${playlist.trackCount} tracks • ${playlist.ownerName}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.mutedInk
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        if (spotifyTracks.isEmpty() && !isSpotifyLoading) {
                                            Text(
                                                text = "No Spotify tracks loaded yet. Tap Liked Songs or Search above.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk
                                            )
                                        } else {
                                            spotifyTracks.take(15).forEach { track ->
                                                SpotifyTrackRow(
                                                    track = track,
                                                    isPlaying = activePlayingId == track.id,
                                                    onTogglePreview = {
                                                        togglePreview(track.id, track.title, track.previewUrl)
                                                    },
                                                    onImportAndUse = {
                                                        soundPlayer.stop()
                                                        onSaveSpotifyTrack(track)
                                                        onUseAudio(
                                                            SelectedAudioTrack(
                                                                title = "${track.title} — ${track.artistName}",
                                                                authorHandle = track.artistName,
                                                                source = PostItem.SOUND_SPOTIFY,
                                                                externalUrl = track.spotifyUrl,
                                                                previewUrl = track.previewUrl,
                                                                artworkUrl = track.artworkUrl
                                                            )
                                                        )
                                                    },
                                                    onSaveOnly = { onSaveSpotifyTrack(track) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Local & Featured Music Filter
                    item(key = "library_music_search_bar") {
                        OutlinedTextField(
                            value = librarySearchQuery,
                            onValueChange = { librarySearchQuery = it },
                            placeholder = { Text(stringResource(R.string.short_music_search_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = stringResource(R.string.short_music_search_action),
                                    tint = palette.mutedInk
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.ink,
                                unfocusedBorderColor = palette.hairline,
                                focusedContainerColor = palette.surfaceElevated,
                                unfocusedContainerColor = palette.surfaceElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("audio_library_filter_input")
                        )
                    }

                    // 2. Saved & Imported Spotify / Device Sounds in Firestore
                    val qFilter = librarySearchQuery.trim().lowercase()
                    val filteredImported = importedSounds
                        .distinctBy { it.soundId.ifBlank { it.id } }
                        .filter { item ->
                            qFilter.isBlank() ||
                                item.title.lowercase().contains(qFilter) ||
                                item.artistName.lowercase().contains(qFilter)
                        }

                    item(key = "imported_sounds_header") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.your_imported_sounds_section),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                        }
                    }

                    if (filteredImported.isEmpty()) {
                        item(key = "imported_sounds_empty") {
                            Text(
                                text = if (qFilter.isNotBlank()) {
                                    "No imported tracks match \"$librarySearchQuery\"."
                                } else {
                                    "Imported Spotify tracks and local audio clips appear here for instant reuse in Shorts."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }
                    } else {
                        items(
                            filteredImported,
                            key = { "saved_${it.soundId.ifBlank { it.id }}" }
                        ) { item ->
                            val isSpotify = item.source == PostItem.SOUND_SPOTIFY
                            val isPlaying = activePlayingId == "saved_${item.soundId}"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                                    .testTag("imported_sound_card_${item.soundId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                togglePreview("saved_${item.soundId}", item.title, item.previewUrl)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = item.artworkKey.ifBlank { StarterShowcase.ASSET_NEON },
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.overlayScrim,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = stringResource(R.string.preview_sound_action),
                                                    tint = palette.overlayText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (isSpotify) "Spotify" else "Audio"} • ${item.artistName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSpotify) SpotifyGreen else palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.externalUrl.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.externalUrl)))
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = stringResource(R.string.open_in_spotify_action),
                                                tint = SpotifyGreen
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteImportedSound(item.soundId) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_remove_history),
                                            tint = palette.mutedInk
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            soundPlayer.stop()
                                            onUseAudio(
                                                SelectedAudioTrack(
                                                    title = if (isSpotify) "${item.title} — ${item.artistName}" else item.title,
                                                    authorHandle = item.artistName,
                                                    source = item.source,
                                                    externalUrl = item.externalUrl,
                                                    previewUrl = item.previewUrl,
                                                    artworkUrl = item.artworkKey
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.use_sound_action),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Featured Original Sounds
                    item(key = "featured_original_header") {
                        Text(
                            text = stringResource(R.string.featured_original_sounds_section),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    val filteredFeatured = StarterShowcase.featuredSounds
                        .distinctBy { it.title }
                        .filter { track ->
                            qFilter.isBlank() ||
                                track.title.lowercase().contains(qFilter) ||
                                track.authorHandle.lowercase().contains(qFilter)
                        }
                    items(filteredFeatured, key = { "feat_${it.title}" }) { track ->
                        val isPlaying = activePlayingId == "feat_${track.title}"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            togglePreview("feat_${track.title}", track.title, track.previewUrl)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    PixgramMediaImage(
                                        imageKey = track.coverAssetKey,
                                        contentDescription = track.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.overlayScrim,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = stringResource(R.string.preview_sound_action),
                                                tint = palette.overlayText,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Original Sound • /u/${track.authorHandle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        soundPlayer.stop()
                                        onUseAudio(
                                            SelectedAudioTrack(
                                                title = track.title,
                                                authorHandle = track.authorHandle,
                                                source = PostItem.SOUND_ORIGINAL,
                                                artworkUrl = track.coverAssetKey
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = palette.ink,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.use_sound_action),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyTrackRow(
    track: SpotifyTrackItem,
    isPlaying: Boolean,
    onTogglePreview: () -> Unit,
    onImportAndUse: () -> Unit,
    onSaveOnly: () -> Unit
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.canvas)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onTogglePreview),
            contentAlignment = Alignment.Center
        ) {
            PixgramMediaImage(
                imageKey = track.artworkUrl.ifBlank { StarterShowcase.ASSET_NEON },
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = CircleShape,
                color = palette.overlayScrim,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.preview_sound_action),
                        tint = palette.overlayText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onSaveOnly) {
            Text("Save", color = SpotifyGreen)
        }
        Button(
            onClick = onImportAndUse,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = SpotifyGreen,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text("Use", style = MaterialTheme.typography.labelMedium)
        }
    }
}
