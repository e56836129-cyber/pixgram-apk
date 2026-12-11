package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.example.data.model.MAX_PROFILE_LINKS
import com.example.data.model.PostItem
import com.example.data.model.ProfileLinkItem
import com.example.data.model.SocialLinkPlatform
import com.example.data.model.detectSocialLinkPlatform
import com.example.data.model.isValidProfileLinkUrl
import com.example.data.model.normalizeProfileLinkUrl
import com.example.data.spotify.SpotifyTrackItem
import com.example.ui.theme.PixgramTheme
import java.util.UUID

data class ProfileMusicDraft(
    val title: String = "",
    val artist: String = "",
    val source: String = "",
    val externalUrl: String = "",
    val previewUrl: String = "",
    val artworkKey: String = ""
) {
    val hasMusic: Boolean get() = title.isNotBlank()
}

private fun platformAccentColor(platformKey: String): Color {
    return when (SocialLinkPlatform.fromKey(platformKey)) {
        SocialLinkPlatform.INSTAGRAM -> Color(0xFFE1306C)
        SocialLinkPlatform.YOUTUBE -> Color(0xFFFF0000)
        SocialLinkPlatform.TIKTOK -> Color(0xFF111111)
        SocialLinkPlatform.FACEBOOK -> Color(0xFF1877F2)
        SocialLinkPlatform.X -> Color(0xFF0F1419)
        SocialLinkPlatform.SPOTIFY -> Color(0xFF1DB954)
        SocialLinkPlatform.THREADS -> Color(0xFF222222)
        SocialLinkPlatform.SNAPCHAT -> Color(0xFFE6C200)
        SocialLinkPlatform.LINKEDIN -> Color(0xFF0A66C2)
        SocialLinkPlatform.GITHUB -> Color(0xFF24292F)
        SocialLinkPlatform.PINTEREST -> Color(0xFFE60023)
        SocialLinkPlatform.TWITCH -> Color(0xFF9146FF)
        SocialLinkPlatform.DISCORD -> Color(0xFF5865F2)
        SocialLinkPlatform.WEBSITE, SocialLinkPlatform.CUSTOM -> Color(0xFF0095F6)
    }
}

@Composable
fun ProfileLinksEditorCard(
    links: List<ProfileLinkItem>,
    onLinksChange: (List<ProfileLinkItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var selectedPlatform by remember { mutableStateOf(SocialLinkPlatform.INSTAGRAM) }
    var manualPlatformChosen by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val canAddMore = links.size < MAX_PROFILE_LINKS

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceElevated,
        modifier = modifier
            .fillMaxWidth()
            .testTag("edit_profile_links_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_links_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.profile_links_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (canAddMore) palette.canvas else palette.badgeRed.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, palette.hairline),
                    modifier = Modifier.testTag("edit_profile_links_counter")
                ) {
                    Text(
                        text = stringResource(R.string.profile_links_counter, links.size),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (canAddMore) palette.ink else palette.badgeRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (links.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    links.forEachIndexed { index, item ->
                        val platform = SocialLinkPlatform.fromKey(item.platform)
                        val accent = platformAccentColor(item.platform)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.canvas,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_link_row_$index")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accent.copy(alpha = 0.15f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = platform.displayName.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accent
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}. ${item.label.ifBlank { platform.displayName }}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.url.removePrefix("https://"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val updated = links.toMutableList()
                                            val current = updated.removeAt(index)
                                            updated.add(index - 1, current)
                                            onLinksChange(updated)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ArrowUpward,
                                            contentDescription = "Move link up",
                                            tint = palette.mutedInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (index < links.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val updated = links.toMutableList()
                                            val current = updated.removeAt(index)
                                            updated.add(index + 1, current)
                                            onLinksChange(updated)
                                        },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDownward,
                                            contentDescription = "Move link down",
                                            tint = palette.mutedInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        onLinksChange(links.filterIndexed { i, _ -> i != index })
                                    },
                                    modifier = Modifier
                                        .size(42.dp)
                                        .testTag("edit_profile_remove_link_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove link",
                                        tint = palette.heartRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canAddMore) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                Text(
                    text = stringResource(R.string.profile_link_platform_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedInk
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SocialLinkPlatform.entries, key = { it.key }) { platform ->
                        val chosen = selectedPlatform == platform
                        FilterChip(
                            selected = chosen,
                            onClick = {
                                selectedPlatform = platform
                                manualPlatformChosen = true
                                validationError = null
                            },
                            label = { Text(platform.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("edit_profile_platform_${platform.key}")
                        )
                    }
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { raw ->
                        urlInput = raw.take(350)
                        validationError = null
                        if (!manualPlatformChosen) {
                            val detected = detectSocialLinkPlatform(raw)
                            if (detected != SocialLinkPlatform.WEBSITE) {
                                selectedPlatform = detected
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.profile_link_url_label)) },
                    placeholder = { Text("https://${selectedPlatform.domainHint}") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_link_url_input")
                )

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it.take(60) },
                    label = { Text(stringResource(R.string.profile_link_title_label)) },
                    placeholder = { Text(selectedPlatform.displayName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_link_title_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.heartRed
                    )
                }

                Button(
                    onClick = {
                        if (links.size >= MAX_PROFILE_LINKS) {
                            validationError = context.getString(R.string.profile_link_limit_reached)
                            return@Button
                        }
                        val normalized = normalizeProfileLinkUrl(urlInput)
                        if (!isValidProfileLinkUrl(normalized)) {
                            validationError = context.getString(R.string.profile_link_invalid_error)
                            return@Button
                        }
                        val resolvedPlatform = if (!manualPlatformChosen) {
                            detectSocialLinkPlatform(normalized)
                        } else {
                            selectedPlatform
                        }
                        val cleanLabel = titleInput.trim().ifBlank { resolvedPlatform.displayName }
                        val newItem = ProfileLinkItem(
                            id = "lnk_${UUID.randomUUID().toString().replace("-", "").take(10)}",
                            platform = resolvedPlatform.key,
                            label = cleanLabel,
                            url = normalized
                        )
                        onLinksChange((links + newItem).take(MAX_PROFILE_LINKS))
                        urlInput = ""
                        titleInput = ""
                        manualPlatformChosen = false
                        validationError = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("edit_profile_add_link_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${stringResource(R.string.profile_add_link_action)} (${links.size}/$MAX_PROFILE_LINKS)")
                }
            } else {
                Text(
                    text = stringResource(R.string.profile_link_limit_reached),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.badgeRed
                )
            }
        }
    }
}

@Composable
fun ProfileMusicEditorCard(
    musicDraft: ProfileMusicDraft,
    importedSounds: List<ImportedSoundItem>,
    spotifyTracks: List<SpotifyTrackItem> = emptyList(),
    onSearchSpotify: ((String) -> Unit)? = null,
    onOpenAudioLibrary: (() -> Unit)? = null,
    onMusicChange: (ProfileMusicDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val player = remember { SoundPreviewPlayer() }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var customTitle by remember { mutableStateOf("") }
    var customArtist by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    val filteredImported = remember(importedSounds, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val unique = importedSounds.distinctBy { it.soundId.ifBlank { it.id } }
        if (q.isBlank()) unique
        else unique.filter { it.title.lowercase().contains(q) || it.artistName.lowercase().contains(q) }
    }
    val filteredFeatured = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        val unique = StarterShowcase.featuredSounds.distinctBy { it.title }
        if (q.isBlank()) unique
        else unique.filter { it.title.lowercase().contains(q) || it.authorHandle.lowercase().contains(q) }
    }
    val filteredSpotify = remember(spotifyTracks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) spotifyTracks.take(6)
        else spotifyTracks.filter {
            it.title.lowercase().contains(q) || it.artistName.lowercase().contains(q)
        }.take(6)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceElevated,
        modifier = modifier
            .fillMaxWidth()
            .testTag("edit_profile_music_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = if (musicDraft.source == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.actionBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_music_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.profile_music_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                if (musicDraft.hasMusic) {
                    TextButton(
                        onClick = {
                            player.stop()
                            isPreviewPlaying = false
                            onMusicChange(ProfileMusicDraft())
                        },
                        modifier = Modifier.testTag("edit_profile_remove_music_button")
                    ) {
                        Text(
                            text = stringResource(R.string.profile_music_remove_action),
                            color = palette.heartRed
                        )
                    }
                }
            }

            if (musicDraft.hasMusic) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.canvas,
                    border = BorderStroke(0.75.dp, palette.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_selected_music_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PixgramMediaImage(
                            imageKey = musicDraft.artworkKey.ifBlank { StarterShowcase.ASSET_NEON },
                            contentDescription = musicDraft.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = musicDraft.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(
                                    if (musicDraft.source == PostItem.SOUND_SPOTIFY) "Spotify" else "Music",
                                    musicDraft.artist.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (musicDraft.source == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isPreviewPlaying) {
                                    player.stop()
                                    isPreviewPlaying = false
                                } else {
                                    isPreviewPlaying = true
                                    player.start(
                                        scope = scope,
                                        seedKey = "${musicDraft.title}_${musicDraft.artist}",
                                        audioUrl = musicDraft.previewUrl,
                                        context = context,
                                        onFinished = { isPreviewPlaying = false }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("edit_profile_music_preview_toggle")
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.preview_sound_action),
                                tint = palette.ink
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.profile_music_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { q ->
                    searchQuery = q
                    if (q.trim().length >= 2) {
                        onSearchSpotify?.invoke(q.trim())
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = palette.mutedInk
                    )
                },
                placeholder = { Text(stringResource(R.string.profile_music_search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_music_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredSpotify, key = { "pm_sp_${it.id}" }) { track ->
                    val chosen = musicDraft.title == track.title && musicDraft.artist == track.artistName
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            player.stop()
                            isPreviewPlaying = false
                            onMusicChange(
                                ProfileMusicDraft(
                                    title = track.title,
                                    artist = track.artistName,
                                    source = PostItem.SOUND_SPOTIFY,
                                    externalUrl = track.spotifyUrl,
                                    previewUrl = track.previewUrl,
                                    artworkKey = track.artworkUrl.ifBlank { StarterShowcase.ASSET_NEON }
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = if (chosen) Color.White else Color(0xFF1DB954),
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("${track.title} — ${track.artistName}", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1DB954),
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(filteredImported, key = { "pm_imp_${it.soundId.ifBlank { it.id }}" }) { item ->
                    val chosen = musicDraft.title == item.title && musicDraft.artist == item.artistName
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            player.stop()
                            isPreviewPlaying = false
                            onMusicChange(
                                ProfileMusicDraft(
                                    title = item.title,
                                    artist = item.artistName,
                                    source = item.source,
                                    externalUrl = item.externalUrl,
                                    previewUrl = item.previewUrl,
                                    artworkKey = item.artworkKey.ifBlank { StarterShowcase.ASSET_NEON }
                                )
                            )
                        },
                        label = { Text("${item.title} — ${item.artistName}", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (item.source == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.ink,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(filteredFeatured, key = { "pm_feat_${it.title}" }) { track ->
                    val chosen = musicDraft.title == track.title
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            player.stop()
                            isPreviewPlaying = false
                            onMusicChange(
                                ProfileMusicDraft(
                                    title = track.title,
                                    artist = track.authorHandle,
                                    source = track.source,
                                    externalUrl = track.externalUrl,
                                    previewUrl = track.previewUrl,
                                    artworkKey = track.coverAssetKey
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(track.title, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas
                        ),
                        modifier = Modifier.testTag("edit_profile_music_preset_${track.title}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it.take(120) },
                    placeholder = { Text(stringResource(R.string.profile_music_custom_title)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("edit_profile_music_custom_title_input")
                )
                OutlinedTextField(
                    value = customArtist,
                    onValueChange = { customArtist = it.take(80) },
                    placeholder = { Text(stringResource(R.string.profile_music_custom_artist)) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_profile_music_custom_artist_input")
                )
                Button(
                    onClick = {
                        if (customTitle.isNotBlank()) {
                            player.stop()
                            isPreviewPlaying = false
                            onMusicChange(
                                ProfileMusicDraft(
                                    title = customTitle.trim(),
                                    artist = customArtist.trim().ifBlank { "Artist" },
                                    source = PostItem.SOUND_AUDIO,
                                    artworkKey = StarterShowcase.ASSET_NEON
                                )
                            )
                        }
                    },
                    enabled = customTitle.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_profile_apply_custom_music_button")
                ) {
                    Text(stringResource(R.string.profile_music_add_action))
                }
            }

            if (onOpenAudioLibrary != null) {
                OutlinedButton(
                    onClick = onOpenAudioLibrary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("edit_profile_open_audio_library_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFF1DB954),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.import_spotify_music_title),
                        color = palette.ink
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileMusicCard(
    title: String,
    artist: String,
    source: String,
    externalUrl: String,
    previewUrl: String,
    artworkKey: String,
    modifier: Modifier = Modifier
) {
    if (title.isBlank()) return
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val player = remember { SoundPreviewPlayer() }
    var isPlaying by remember { mutableStateOf(false) }

    DisposableEffect(title, artist) {
        onDispose {
            player.stop()
            isPlaying = false
        }
    }

    val isSpotify = source == PostItem.SOUND_SPOTIFY
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(0.75.dp, palette.hairline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_music_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixgramMediaImage(
                imageKey = artworkKey.ifBlank { StarterShowcase.ASSET_NEON },
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        if (isSpotify) "Spotify" else "Profile Music",
                        artist.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSpotify) Color(0xFF1DB954) else palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (externalUrl.isNotBlank()) {
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(externalUrl)))
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = stringResource(R.string.open_in_spotify_action),
                        tint = if (isSpotify) Color(0xFF1DB954) else palette.actionBlue
                    )
                }
            }
            IconButton(
                onClick = {
                    if (isPlaying) {
                        player.stop()
                        isPlaying = false
                    } else {
                        isPlaying = true
                        player.start(
                            scope = scope,
                            seedKey = "${title}_${artist}",
                            audioUrl = previewUrl,
                            context = context,
                            onFinished = { isPlaying = false }
                        )
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("profile_music_play_toggle")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.preview_sound_action),
                    tint = palette.ink
                )
            }
        }
    }
}

@Composable
fun ProfileLinksSummarySection(
    links: List<ProfileLinkItem>,
    onOpenAllLinks: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (links.isEmpty()) return
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val first = links.first()
    val firstPlatform = SocialLinkPlatform.fromKey(first.platform)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_links_summary"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.surfaceElevated,
                border = BorderStroke(0.75.dp, palette.hairline),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(first.url)))
                            true
                        }.getOrDefault(false)
                        if (!opened) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.no_app_to_open_link),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .testTag("profile_primary_link_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = platformAccentColor(first.platform),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${first.label.ifBlank { firstPlatform.displayName }} • ${first.url.removePrefix("https://")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.actionBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (links.size > 1) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.ink,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAllLinks)
                        .testTag("profile_view_all_links_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.profile_links_view_all, links.size),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.canvas
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllProfileLinksSheet(
    displayName: String,
    links: List<ProfileLinkItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Public,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.profile_links_all_title, links.size),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(links, key = { idx, item -> "${idx}_${item.id}_${item.url}" }) { index, item ->
                    val platform = SocialLinkPlatform.fromKey(item.platform)
                    val accent = platformAccentColor(item.platform)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val opened = runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                                    true
                                }.getOrDefault(false)
                                if (!opened) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.no_app_to_open_link),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .testTag("profile_sheet_link_$index")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label.ifBlank { platform.displayName },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${platform.displayName} • ${item.url.removePrefix("https://")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Open link",
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
