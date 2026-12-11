package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.FeedPost
import com.example.data.model.ImportedSoundItem
import com.example.data.model.MAX_PROFILE_LINKS
import com.example.data.model.ProfileLinkItem
import com.example.data.model.UserProfile
import com.example.data.model.sanitizeProfileLinks
import com.example.data.spotify.SpotifyTrackItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.ProfileLinksEditorCard
import com.example.ui.components.ProfileMusicDraft
import com.example.ui.components.ProfileMusicEditorCard
import com.example.ui.components.encodeAvatarPhotoForFirestore
import com.example.ui.components.encodeBannerPhotoForFirestore
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditProfileScreen(
    profile: UserProfile?,
    userPosts: List<FeedPost>,
    isIncognito: Boolean,
    importedSounds: List<ImportedSoundItem> = emptyList(),
    spotifyTracks: List<SpotifyTrackItem> = emptyList(),
    onSearchSpotify: ((String) -> Unit)? = null,
    onOpenAudioLibrary: (() -> Unit)? = null,
    onSaveProfile: (
        username: String,
        displayName: String,
        bio: String,
        avatarKey: String?,
        avatarCaption: String?,
        bannerImageKey: String?,
        profileLinks: List<ProfileLinkItem>,
        profileMusic: ProfileMusicDraft,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onUpdatePostCaption: (postId: String, caption: String, onDone: (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()

    var displayName by remember(profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Pixgram Creator")
    }
    var username by remember(profile?.username) {
        mutableStateOf(profile?.username ?: "creator")
    }
    var bio by remember(profile?.bio) {
        mutableStateOf(profile?.bio ?: "")
    }
    var selectedAvatarKey by remember(profile?.avatarKey) {
        mutableStateOf(profile?.avatarKey?.ifBlank { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE)
    }
    var selectedBannerKey by remember(profile?.bannerImageKey) {
        mutableStateOf(profile?.bannerImageKey.orEmpty())
    }
    var imageCaption by remember(profile?.avatarCaption) {
        mutableStateOf(profile?.avatarCaption ?: "")
    }
    var profileLinks by remember(profile?.profileLinks) {
        mutableStateOf(sanitizeProfileLinks(profile?.profileLinks.orEmpty()).take(MAX_PROFILE_LINKS))
    }
    var profileMusicDraft by remember(
        profile?.profileMusicTitle,
        profile?.profileMusicArtist,
        profile?.profileMusicSource,
        profile?.profileMusicExternalUrl,
        profile?.profileMusicPreviewUrl,
        profile?.profileMusicArtworkKey
    ) {
        mutableStateOf(
            ProfileMusicDraft(
                title = profile?.profileMusicTitle.orEmpty(),
                artist = profile?.profileMusicArtist.orEmpty(),
                source = profile?.profileMusicSource.orEmpty(),
                externalUrl = profile?.profileMusicExternalUrl.orEmpty(),
                previewUrl = profile?.profileMusicPreviewUrl.orEmpty(),
                artworkKey = profile?.profileMusicArtworkKey.orEmpty()
            )
        )
    }
    var isSaving by remember { mutableStateOf(false) }
    var editingPostTarget by remember { mutableStateOf<FeedPost?>(null) }

    val avatarPresets = remember {
        listOf(
            StarterShowcase.ASSET_COFFEE to "Morning Cafe",
            StarterShowcase.ASSET_COAST to "Amalfi Coast",
            StarterShowcase.ASSET_ARCHITECTURE to "Sunlit Studio",
            StarterShowcase.ASSET_NEON to "Tokyo Night"
        )
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeAvatarPhotoForFirestore(context, uri)
                }
                if (encoded != null) {
                    selectedAvatarKey = encoded
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_pick_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val bannerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodeBannerPhotoForFirestore(context, uri)
                }
                if (encoded != null) {
                    selectedBannerKey = encoded
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.photo_pick_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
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
            if (isIncognito) {
                IncognitoStatusStrip()
            }

            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (!isSaving) onDismiss() },
                    modifier = Modifier.testTag("edit_profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.edit_profile_page_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        isSaving = true
                        onSaveProfile(
                            username,
                            displayName,
                            bio,
                            selectedAvatarKey,
                            imageCaption,
                            selectedBannerKey,
                            profileLinks,
                            profileMusicDraft
                        ) { ok ->
                            isSaving = false
                            if (ok) onDismiss()
                        }
                    },
                    enabled = !isSaving && displayName.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("edit_profile_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = palette.canvas,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(stringResource(R.string.save_profile))
                    }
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Banner Background Image Section
                    item(key = "profile_banner_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_banner_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.edit_profile_banner_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = stringResource(R.string.edit_profile_banner_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.canvas)
                                        .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                                        .clickable {
                                            runCatching {
                                                bannerPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        }
                                        .testTag("edit_profile_banner_preview"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedBannerKey.isNotBlank()) {
                                        PixgramMediaImage(
                                            imageKey = selectedBannerKey,
                                            contentDescription = stringResource(R.string.edit_profile_banner_title),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Wallpaper,
                                                contentDescription = null,
                                                tint = palette.mutedInk,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.choose_banner_image_action),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.mutedInk
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                bannerPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("edit_profile_pick_banner_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Wallpaper,
                                            contentDescription = null,
                                            tint = palette.ink
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.choose_banner_image_action),
                                            color = palette.ink
                                        )
                                    }
                                    if (selectedBannerKey.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { selectedBannerKey = "" },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("edit_profile_remove_banner_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = stringResource(R.string.remove_banner_image_action),
                                                tint = palette.badgeRed
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.remove_banner_image_action),
                                                color = palette.badgeRed
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.banner_presets_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedInk
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(StarterShowcase.bannerBackgroundPresets, key = { it.first }) { (assetKey, label) ->
                                        val isChosen = selectedBannerKey == assetKey
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedBannerKey = assetKey }
                                                .testTag("banner_preset_$assetKey")
                                        ) {
                                            PixgramMediaImage(
                                                imageKey = assetKey,
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .width(96.dp)
                                                    .height(54.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(
                                                        width = if (isChosen) 2.5.dp else 0.75.dp,
                                                        color = if (isChosen) palette.ink else palette.hairline,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isChosen) palette.ink else palette.mutedInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Profile Picture Section
                    item(key = "profile_picture_card") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_picture_label),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clickable {
                                            runCatching {
                                                avatarPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        }
                                        .testTag("edit_profile_picture_avatar"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(2.5.dp, palette.storyRingBrush, CircleShape)
                                            .padding(4.dp)
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = selectedAvatarKey,
                                            contentDescription = stringResource(R.string.profile_picture_label),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.ink,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(32.dp)
                                            .border(2.dp, palette.surfaceElevated, CircleShape)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.CameraAlt,
                                                contentDescription = stringResource(R.string.change_profile_picture),
                                                tint = palette.canvas,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            avatarPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("edit_profile_pick_picture_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        tint = palette.ink
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.change_profile_picture),
                                        color = palette.ink
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = "Or choose a studio portrait",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedInk,
                                    modifier = Modifier.align(Alignment.Start)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(avatarPresets, key = { it.first }) { (assetKey, label) ->
                                        val isChosen = selectedAvatarKey == assetKey
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .clickable { selectedAvatarKey = assetKey }
                                                .testTag("avatar_preset_$assetKey")
                                        ) {
                                            PixgramMediaImage(
                                                imageKey = assetKey,
                                                contentDescription = label,
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (isChosen) 2.5.dp else 0.75.dp,
                                                        color = if (isChosen) palette.ink else palette.hairline,
                                                        shape = CircleShape
                                                    )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isChosen) palette.ink else palette.mutedInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Profile Picture Image Caption
                                OutlinedTextField(
                                    value = imageCaption,
                                    onValueChange = { imageCaption = it },
                                    label = { Text(stringResource(R.string.profile_image_caption_label)) },
                                    placeholder = { Text(stringResource(R.string.profile_image_caption_hint)) },
                                    maxLines = 2,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.ink,
                                        unfocusedBorderColor = palette.hairline,
                                        focusedContainerColor = palette.canvas,
                                        unfocusedContainerColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("edit_profile_image_caption_input")
                                )
                            }
                        }
                    }

                    // Identity Fields
                    item(key = "profile_identity_fields") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Display name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_display_name_input")
                            )
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username (/u/handle)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_username_input")
                            )
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Bio") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_profile_bio_input")
                            )
                        }
                    }

                    // Social & Website Links (up to 31 links)
                    item(key = "profile_links_editor") {
                        ProfileLinksEditorCard(
                            links = profileLinks,
                            onLinksChange = { profileLinks = it }
                        )
                    }

                    // Profile Music Picker & Preview Player
                    item(key = "profile_music_editor") {
                        ProfileMusicEditorCard(
                            musicDraft = profileMusicDraft,
                            importedSounds = importedSounds,
                            spotifyTracks = spotifyTracks,
                            onSearchSpotify = onSearchSpotify,
                            onOpenAudioLibrary = onOpenAudioLibrary,
                            onMusicChange = { profileMusicDraft = it }
                        )
                    }

                    // User's Post Image Captions Editor
                    if (userPosts.isNotEmpty()) {
                        item(key = "user_post_captions_header") {
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.your_image_captions_section),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Text(
                                text = "Update captions on the photos and Shorts you've shared.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }

                        items(userPosts.distinctBy { it.id }, key = { "caption_${it.id}" }) { post ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingPostTarget = post }
                                    .testTag("edit_post_caption_row_${post.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PixgramMediaImage(
                                        imageKey = post.imageKey,
                                        contentDescription = post.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (post.caption.isBlank()) "No image caption yet" else post.caption,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (post.caption.isBlank()) palette.mutedInk else palette.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = post.location.ifBlank { post.timeLabel },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk
                                        )
                                    }
                                    IconButton(onClick = { editingPostTarget = post }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.edit_image_caption_action),
                                            tint = palette.ink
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

    val postToEdit = editingPostTarget
    if (postToEdit != null) {
        var newCaption by remember(postToEdit.id) { mutableStateOf(postToEdit.caption) }
        var isUpdatingCaption by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isUpdatingCaption) editingPostTarget = null },
            containerColor = palette.canvas,
            title = {
                Text(
                    text = stringResource(R.string.edit_image_caption_action),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PixgramMediaImage(
                        imageKey = postToEdit.imageKey,
                        contentDescription = postToEdit.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    OutlinedTextField(
                        value = newCaption,
                        onValueChange = { newCaption = it },
                        label = { Text(stringResource(R.string.profile_image_caption_label)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_post_caption_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isUpdatingCaption = true
                        onUpdatePostCaption(postToEdit.id, newCaption) { ok ->
                            isUpdatingCaption = false
                            if (ok) editingPostTarget = null
                        }
                    },
                    enabled = !isUpdatingCaption,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    )
                ) {
                    Text(stringResource(R.string.save_profile))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingPostTarget = null },
                    enabled = !isUpdatingCaption
                ) {
                    Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                }
            }
        )
    }
}
