package com.example.ui.components

import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.CommentItem
import com.example.data.model.FeedPost
import com.example.data.model.ImportedSoundItem
import com.example.data.model.PostItem
import com.example.data.model.PostMediaItem
import com.example.data.model.ShortCreativeDraft
import com.example.data.model.StoryStickersDraft
import com.example.data.model.isValidStoryLinkUrl
import com.example.data.model.normalizeStoryLinkUrl
import com.example.data.social.SocialImportPlatform
import com.example.data.spotify.SpotifyTrackItem
import com.example.ui.screens.SelectedAudioTrack
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ComposerMode {
    FEED_POST,
    VIDEO_POST,
    SHORT_REEL,
    STORY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: FeedPost,
    comments: List<CommentItem>,
    onSubmitComment: (text: String, gifKey: String, gifLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val palette = PixgramTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }
    var showGifTray by remember { mutableStateOf(false) }
    var selectedGifKey by remember { mutableStateOf("") }
    var selectedGifLabel by remember { mutableStateOf("") }

    val gifImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val picked = withContext(Dispatchers.IO) {
                    processPickedVisualMedia(context, uri)
                }
                if (picked != null && picked.thumbnailKey.isNotBlank()) {
                    selectedGifKey = picked.thumbnailKey
                    selectedGifLabel = context.getString(R.string.comment_gif_badge)
                    showGifTray = false
                }
            }
        }
    }

    val canSubmit = commentText.isNotBlank() || selectedGifKey.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 580.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = stringResource(R.string.comments_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 12.dp)
            )
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet. Start the conversation or send a GIF!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(comments.distinctBy { it.id }, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("comment_row_${comment.id}"),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated)
                                    .border(0.75.dp, palette.hairline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = comment.authorHandle.take(1).uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                            append(comment.authorHandle)
                                            if (comment.text.isNotBlank()) {
                                                append("  ")
                                            }
                                        }
                                        if (comment.text.isNotBlank()) {
                                            append(comment.text)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink
                                )
                                if (comment.hasGif) {
                                    CommentGifAttachmentView(
                                        gifKey = comment.gifKey,
                                        gifLabel = comment.gifLabel
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showGifTray) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceElevated.copy(alpha = 0.72f))
                        .padding(vertical = 10.dp)
                        .testTag("comment_gif_tray"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.comment_gif_picker_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                gifImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("comment_pick_gif_device_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.comment_pick_gif_device),
                                color = palette.actionBlue
                            )
                        }
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(StarterShowcase.gifStickerPresets, key = { it.key }) { preset ->
                            val isChosen = selectedGifKey == preset.key
                            val accent = Color(preset.accentHex)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChosen) accent.copy(alpha = 0.18f) else palette.canvas,
                                modifier = Modifier
                                    .border(
                                        width = if (isChosen) 1.5.dp else 0.75.dp,
                                        color = if (isChosen) accent else palette.hairline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedGifKey = preset.key
                                        selectedGifLabel = preset.label
                                        showGifTray = false
                                    }
                                    .testTag("comment_gif_preset_${preset.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preset.glyph,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Column {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                        Text(
                                            text = stringResource(R.string.comment_gif_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedGifKey.isNotBlank()) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("comment_selected_gif_preview"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CommentGifAttachmentView(
                        gifKey = selectedGifKey,
                        gifLabel = selectedGifLabel
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            selectedGifKey = ""
                            selectedGifLabel = ""
                        },
                        modifier = Modifier.testTag("comment_remove_gif_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.comment_remove_gif),
                            tint = palette.mutedInk
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (showGifTray || selectedGifKey.isNotBlank()) {
                        palette.actionBlue.copy(alpha = 0.14f)
                    } else {
                        palette.surfaceElevated
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showGifTray = !showGifTray }
                        .testTag("comment_gif_picker_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GifBox,
                            contentDescription = stringResource(R.string.get_gif_action),
                            tint = if (showGifTray || selectedGifKey.isNotBlank()) palette.actionBlue else palette.ink,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.comment_gif_badge),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (showGifTray || selectedGifKey.isNotBlank()) palette.actionBlue else palette.ink
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text(stringResource(R.string.comment_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (canSubmit) {
                            onSubmitComment(commentText, selectedGifKey, selectedGifLabel)
                            commentText = ""
                            selectedGifKey = ""
                            selectedGifLabel = ""
                            showGifTray = false
                        }
                    },
                    enabled = canSubmit,
                    modifier = Modifier.testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.send_comment),
                        tint = if (canSubmit) palette.actionBlue else palette.mutedInk
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentGifAttachmentView(
    gifKey: String,
    gifLabel: String
) {
    val palette = PixgramTheme.palette
    val preset = StarterShowcase.gifStickerPresets.firstOrNull { it.key == gifKey }
    if (preset != null) {
        val accent = Color(preset.accentHex)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = 0.14f),
            modifier = Modifier
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .testTag("comment_gif_attachment")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = preset.glyph,
                    style = MaterialTheme.typography.headlineSmall
                )
                Column {
                    Text(
                        text = gifLabel.ifBlank { preset.label },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.comment_gif_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
                .testTag("comment_gif_attachment")
        ) {
            PixgramMediaImage(
                imageKey = gifKey,
                contentDescription = gifLabel.ifBlank { stringResource(R.string.comment_gif_badge) },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(156.dp)
                    .height(104.dp)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = gifLabel.ifBlank { stringResource(R.string.comment_gif_badge) },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun CreateMediaOverlay(
    initialMode: ComposerMode,
    initialImageKey: String? = null,
    initialVideoUrl: String? = null,
    initialExternalSource: String? = null,
    initialExternalUrl: String? = null,
    initialExternalVideoId: String? = null,
    initialCaption: String? = null,
    initialAudioTrack: SelectedAudioTrack? = null,
    initialStoryStickers: StoryStickersDraft = StoryStickersDraft(),
    initialCreativeDraft: ShortCreativeDraft = ShortCreativeDraft(),
    initialMediaItems: List<PickedVisualMediaResult> = emptyList(),
    importedSounds: List<ImportedSoundItem> = emptyList(),
    spotifyTracks: List<SpotifyTrackItem> = emptyList(),
    isSpotifyLoading: Boolean = false,
    onSearchSpotifyTracks: ((String) -> Unit)? = null,
    onOpenAudioLibrary: (() -> Unit)? = null,
    onOpenYouTubeImport: (() -> Unit)? = null,
    onOpenSocialImport: ((SocialImportPlatform) -> Unit)? = null,
    onPublishPost: (
        caption: String,
        location: String,
        mediaType: String,
        imageKey: String,
        videoUrl: String,
        externalSource: String,
        externalUrl: String,
        externalVideoId: String,
        soundTitle: String,
        soundAuthorHandle: String,
        soundSource: String,
        soundExternalUrl: String,
        soundPreviewUrl: String,
        soundArtworkUrl: String,
        filterPreset: String,
        effectPreset: String,
        overlayText: String,
        overlayTextStyle: String,
        overlaySticker: String,
        remixSourcePostId: String,
        remixAuthorHandle: String,
        mediaItems: List<PostMediaItem>,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onPublishStory: (
        imageKey: String,
        caption: String,
        mediaKind: String,
        videoUrl: String,
        externalSource: String,
        externalUrl: String,
        stickers: StoryStickersDraft,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedImageKey by remember(initialImageKey, initialMediaItems) {
        mutableStateOf(
            initialMediaItems.firstOrNull()?.thumbnailKey
                ?: initialImageKey
                ?: StarterShowcase.ASSET_COFFEE
        )
    }
    var selectedVideoUrl by remember(initialVideoUrl, initialMediaItems) {
        mutableStateOf(
            initialMediaItems.firstOrNull()?.videoUriString
                ?: initialVideoUrl
                ?: ""
        )
    }
    var selectedExternalSource by remember(initialExternalSource, initialMediaItems) {
        mutableStateOf(
            if (initialMediaItems.firstOrNull()?.isVideo == true) PostItem.SOURCE_GALLERY
            else (initialExternalSource ?: "")
        )
    }
    var selectedExternalUrl by remember(initialExternalUrl) {
        mutableStateOf(initialExternalUrl ?: "")
    }
    var selectedExternalVideoId by remember(initialExternalVideoId) {
        mutableStateOf(initialExternalVideoId ?: "")
    }
    var videoDurationLabel by remember(initialMediaItems) {
        mutableStateOf(initialMediaItems.firstOrNull()?.durationLabel ?: "")
    }
    var selectedItems by remember(initialMediaItems, initialImageKey, initialVideoUrl) {
        mutableStateOf(
            when {
                initialMediaItems.isNotEmpty() -> initialMediaItems.take(PostItem.MAX_CAROUSEL_ITEMS)
                !initialImageKey.isNullOrBlank() || !initialVideoUrl.isNullOrBlank() -> listOf(
                    PickedVisualMediaResult(
                        thumbnailKey = initialImageKey ?: StarterShowcase.ASSET_COFFEE,
                        isVideo = !initialVideoUrl.isNullOrBlank() &&
                            (initialExternalSource.isNullOrBlank() || initialExternalSource == PostItem.SOURCE_GALLERY),
                        videoUriString = initialVideoUrl ?: ""
                    )
                )
                else -> emptyList()
            }
        )
    }
    var multiSelectEnabled by remember(initialMediaItems) {
        mutableStateOf(initialMediaItems.size > 1)
    }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var mediaProcessProgress by remember { mutableStateOf(0 to 0) }
    var limitNotice by remember { mutableStateOf<String?>(null) }

    var selectedSoundTitle by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.title ?: "")
    }
    var selectedSoundAuthor by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.authorHandle ?: "")
    }
    var selectedSoundSource by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.source ?: "")
    }
    var selectedSoundExternalUrl by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.externalUrl ?: "")
    }
    var selectedSoundPreviewUrl by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.previewUrl ?: "")
    }
    var selectedSoundArtworkUrl by remember(initialAudioTrack) {
        mutableStateOf(initialAudioTrack?.artworkUrl ?: "")
    }
    var caption by remember(initialCaption) { mutableStateOf(initialCaption ?: "") }
    var location by remember { mutableStateOf("") }
    var isPublishing by remember { mutableStateOf(false) }

    var storyStickers by remember(initialStoryStickers, initialAudioTrack) {
        mutableStateOf(
            if (initialStoryStickers.musicTitle.isBlank() && initialAudioTrack != null) {
                initialStoryStickers.copy(
                    musicTitle = initialAudioTrack.title,
                    musicArtist = initialAudioTrack.authorHandle,
                    musicSource = initialAudioTrack.source,
                    musicExternalUrl = initialAudioTrack.externalUrl,
                    musicPreviewUrl = initialAudioTrack.previewUrl,
                    musicArtworkKey = initialAudioTrack.artworkUrl
                )
            } else {
                initialStoryStickers
            }
        )
    }
    var shortDraft by remember(initialCreativeDraft) { mutableStateOf(initialCreativeDraft) }
    var shortMusicSearchQuery by remember { mutableStateOf("") }
    var activeStickerEditor by remember { mutableStateOf<String?>(null) }
    var customMusicTitle by remember { mutableStateOf(storyStickers.musicTitle) }
    var customMusicArtist by remember { mutableStateOf(storyStickers.musicArtist) }
    val storyMusicPlayer = remember { SoundPreviewPlayer() }
    var isPreviewingStoryMusic by remember { mutableStateOf(false) }
    var isPreviewingShortSound by remember { mutableStateOf(false) }
    var pendingShortRecordingUriString by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { storyMusicPlayer.stop() }
    }
    LaunchedEffect(mode) {
        if (mode != ComposerMode.STORY && isPreviewingStoryMusic) {
            storyMusicPlayer.stop()
            isPreviewingStoryMusic = false
        }
        if (mode != ComposerMode.SHORT_REEL && isPreviewingShortSound) {
            storyMusicPlayer.stop()
            isPreviewingShortSound = false
        }
    }

    val captureShortVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { saved ->
        val recordedUri = pendingShortRecordingUriString?.let { raw ->
            runCatching { Uri.parse(raw) }.getOrNull()
        }
        pendingShortRecordingUriString = null
        if (saved && recordedUri != null) {
            coroutineScope.launch {
                isProcessingMedia = true
                mediaProcessProgress = 0 to 1
                val picked = try {
                    withContext(Dispatchers.IO) {
                        processPickedVisualMedia(context, recordedUri)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                } finally {
                    isProcessingMedia = false
                }
                if (picked != null) {
                    limitNotice = null
                    multiSelectEnabled = false
                    selectedImageKey = picked.thumbnailKey
                    selectedVideoUrl = picked.videoUriString
                    selectedExternalSource = PostItem.SOURCE_GALLERY
                    selectedExternalUrl = ""
                    selectedExternalVideoId = ""
                    videoDurationLabel = picked.durationLabel
                    selectedItems = listOf(picked)
                    Toast.makeText(
                        context,
                        context.getString(R.string.short_recorded_ready),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        context.getString(R.string.video_pick_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val gifStickerPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val encoded = try {
                    withContext(Dispatchers.IO) {
                        encodePickedPhotoForFirestore(context, uri, maxSide = 320, quality = 70)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (encoded != null) {
                    storyStickers = storyStickers.copy(
                        gifStickerKey = encoded,
                        gifStickerLabel = "Custom GIF"
                    )
                    activeStickerEditor = null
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

    val presetShots = remember {
        listOf(
            StarterShowcase.ASSET_COFFEE to "Morning Cafe",
            StarterShowcase.ASSET_COAST to "Amalfi Coast",
            StarterShowcase.ASSET_ARCHITECTURE to "Sunlit Studio",
            StarterShowcase.ASSET_NEON to "Tokyo Night"
        )
    }

    val effectiveItems: List<PickedVisualMediaResult> = remember(selectedItems, selectedImageKey, selectedVideoUrl, videoDurationLabel) {
        if (selectedItems.isNotEmpty()) {
            selectedItems
        } else {
            listOf(
                PickedVisualMediaResult(
                    thumbnailKey = selectedImageKey,
                    isVideo = selectedVideoUrl.isNotBlank() &&
                        (selectedExternalSource.isBlank() || selectedExternalSource == PostItem.SOURCE_GALLERY),
                    videoUriString = selectedVideoUrl,
                    durationLabel = videoDurationLabel
                )
            )
        }
    }

    val previewPagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { effectiveItems.size.coerceAtLeast(1) }
    )

    LaunchedEffect(effectiveItems.size) {
        val maxPage = (effectiveItems.size - 1).coerceAtLeast(0)
        if (previewPagerState.currentPage > maxPage) {
            runCatching { previewPagerState.scrollToPage(maxPage) }
        }
    }

    val systemPickerMax = remember {
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching { MediaStore.getPickImagesMaxLimit() }
                .getOrDefault(PostItem.MAX_CAROUSEL_ITEMS)
                .coerceIn(2, PostItem.MAX_CAROUSEL_ITEMS)
        } else {
            PostItem.MAX_CAROUSEL_ITEMS
        }
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isProcessingMedia = true
                mediaProcessProgress = 0 to 1
                val picked = try {
                    withContext(Dispatchers.IO) {
                        processPickedVisualMedia(context, uri)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                } finally {
                    isProcessingMedia = false
                }
                if (picked != null) {
                    limitNotice = null
                    selectedImageKey = picked.thumbnailKey
                    if (picked.isVideo) {
                        selectedVideoUrl = picked.videoUriString
                        selectedExternalSource = PostItem.SOURCE_GALLERY
                        selectedExternalUrl = ""
                        selectedExternalVideoId = ""
                        videoDurationLabel = picked.durationLabel
                        if (!multiSelectEnabled && mode == ComposerMode.FEED_POST) {
                            mode = ComposerMode.VIDEO_POST
                        }
                    } else {
                        selectedVideoUrl = ""
                        selectedExternalSource = ""
                        selectedExternalUrl = ""
                        selectedExternalVideoId = ""
                        videoDurationLabel = ""
                    }
                    if (multiSelectEnabled) {
                        val remaining = PostItem.MAX_CAROUSEL_ITEMS - selectedItems.size
                        if (remaining > 0) {
                            selectedItems = (selectedItems + picked).take(PostItem.MAX_CAROUSEL_ITEMS)
                        } else {
                            limitNotice = context.getString(R.string.multi_select_limit_reached)
                        }
                    } else {
                        selectedItems = listOf(picked)
                    }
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

    val multiMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(systemPickerMax)
    ) { uris ->
        if (uris.isNotEmpty()) {
            coroutineScope.launch {
                val baseList = if (multiSelectEnabled) selectedItems else emptyList()
                val remaining = (PostItem.MAX_CAROUSEL_ITEMS - baseList.size).coerceAtLeast(0)
                if (remaining <= 0) {
                    limitNotice = context.getString(R.string.multi_select_limit_reached)
                    return@launch
                }
                isProcessingMedia = true
                val cappedTotal = minOf(uris.size, remaining)
                mediaProcessProgress = 0 to cappedTotal
                val pickedBatch = try {
                    withContext(Dispatchers.IO) {
                        processPickedMultipleVisualMedia(
                            context = context,
                            uris = uris,
                            maxItems = remaining,
                            onProgress = { done, total ->
                                if (done == total || total <= 10 || done % 3 == 0) {
                                    coroutineScope.launch(Dispatchers.Main.immediate) {
                                        mediaProcessProgress = done to total
                                    }
                                }
                            }
                        )
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    emptyList()
                } finally {
                    isProcessingMedia = false
                }
                if (pickedBatch.isNotEmpty()) {
                    val combined = (baseList + pickedBatch).take(PostItem.MAX_CAROUSEL_ITEMS)
                    selectedItems = combined
                    multiSelectEnabled = combined.size > 1 || multiSelectEnabled
                    limitNotice = if (uris.size > remaining || combined.size >= PostItem.MAX_CAROUSEL_ITEMS) {
                        context.getString(R.string.multi_select_limit_reached)
                    } else {
                        null
                    }
                    val first = combined.first()
                    selectedImageKey = first.thumbnailKey
                    selectedVideoUrl = first.videoUriString
                    selectedExternalSource = if (first.isVideo) PostItem.SOURCE_GALLERY else ""
                    selectedExternalUrl = ""
                    selectedExternalVideoId = ""
                    videoDurationLabel = first.durationLabel
                    if (combined.size > 1 && mode == ComposerMode.STORY) {
                        mode = ComposerMode.FEED_POST
                    }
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
        modifier = Modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (!isPublishing) onDismiss() },
                    modifier = Modifier.testTag("close_composer")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
                Text(
                    text = when (mode) {
                        ComposerMode.FEED_POST -> stringResource(R.string.create_post_title)
                        ComposerMode.VIDEO_POST -> "New Video"
                        ComposerMode.SHORT_REEL -> "New Short"
                        ComposerMode.STORY -> stringResource(R.string.create_story_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        isPublishing = true
                        val slides = effectiveItems
                        val cover = slides.first()
                        if (mode == ComposerMode.STORY) {
                            val isExternalStoryLink = selectedExternalSource in setOf(
                                PostItem.SOURCE_YOUTUBE,
                                PostItem.SOURCE_INSTAGRAM,
                                PostItem.SOURCE_TIKTOK,
                                PostItem.SOURCE_FACEBOOK
                            )
                            val storyImageKey = if (isExternalStoryLink) selectedImageKey else cover.thumbnailKey
                            val storyVideoUrl = if (isExternalStoryLink) selectedVideoUrl else cover.videoUriString
                            val storyExternalSource = when {
                                isExternalStoryLink -> selectedExternalSource
                                cover.isVideo || storyVideoUrl.isNotBlank() -> PostItem.SOURCE_GALLERY
                                else -> ""
                            }
                            val storyMediaKind = if (storyVideoUrl.isNotBlank() || storyExternalSource.isNotBlank()) {
                                PostItem.MEDIA_VIDEO
                            } else {
                                PostItem.MEDIA_PHOTO
                            }
                            storyMusicPlayer.stop()
                            isPreviewingStoryMusic = false
                            onPublishStory(
                                storyImageKey,
                                caption,
                                storyMediaKind,
                                storyVideoUrl,
                                storyExternalSource,
                                selectedExternalUrl,
                                storyStickers
                            ) { ok ->
                                isPublishing = false
                                if (ok) onDismiss()
                            }
                        } else {
                            val type = when (mode) {
                                ComposerMode.SHORT_REEL -> PostItem.MEDIA_SHORT
                                ComposerMode.VIDEO_POST -> PostItem.MEDIA_VIDEO
                                else -> PostItem.MEDIA_PHOTO
                            }
                            val publishMediaItems = if (slides.size > 1) {
                                slides.mapIndexed { idx, slide ->
                                    PostMediaItem(
                                        orderIndex = idx,
                                        mediaKind = if (slide.isVideo) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO,
                                        mediaKey = slide.thumbnailKey,
                                        videoUrl = slide.videoUriString,
                                        durationLabel = slide.durationLabel
                                    )
                                }
                            } else {
                                emptyList()
                            }
                            val effectiveImageKey = if (selectedExternalSource in setOf(
                                    PostItem.SOURCE_YOUTUBE,
                                    PostItem.SOURCE_INSTAGRAM,
                                    PostItem.SOURCE_TIKTOK,
                                    PostItem.SOURCE_FACEBOOK
                                )
                            ) {
                                selectedImageKey
                            } else {
                                cover.thumbnailKey
                            }
                            val effectiveVideoUrl = if (selectedExternalSource in setOf(
                                    PostItem.SOURCE_YOUTUBE,
                                    PostItem.SOURCE_INSTAGRAM,
                                    PostItem.SOURCE_TIKTOK,
                                    PostItem.SOURCE_FACEBOOK
                                )
                            ) {
                                selectedVideoUrl
                            } else {
                                cover.videoUriString
                            }
                            val effectiveExtSource = if (selectedExternalSource in setOf(
                                    PostItem.SOURCE_YOUTUBE,
                                    PostItem.SOURCE_INSTAGRAM,
                                    PostItem.SOURCE_TIKTOK,
                                    PostItem.SOURCE_FACEBOOK
                                )
                            ) {
                                selectedExternalSource
                            } else if (cover.isVideo) {
                                PostItem.SOURCE_GALLERY
                            } else {
                                ""
                            }
                            storyMusicPlayer.stop()
                            isPreviewingShortSound = false
                            val isShortMode = mode == ComposerMode.SHORT_REEL
                            onPublishPost(
                                caption,
                                location,
                                type,
                                effectiveImageKey,
                                effectiveVideoUrl,
                                effectiveExtSource,
                                selectedExternalUrl,
                                selectedExternalVideoId,
                                selectedSoundTitle,
                                selectedSoundAuthor,
                                selectedSoundSource,
                                selectedSoundExternalUrl,
                                selectedSoundPreviewUrl,
                                selectedSoundArtworkUrl,
                                if (isShortMode) shortDraft.filterPreset else "",
                                if (isShortMode) shortDraft.effectPreset else "",
                                if (isShortMode) shortDraft.overlayText else "",
                                if (isShortMode) shortDraft.overlayTextStyle else "",
                                if (isShortMode) shortDraft.overlaySticker else "",
                                if (isShortMode) shortDraft.remixSourcePostId else "",
                                if (isShortMode) shortDraft.remixAuthorHandle else "",
                                publishMediaItems
                            ) { ok ->
                                isPublishing = false
                                if (ok) onDismiss()
                            }
                        }
                    },
                    enabled = !isPublishing && !isProcessingMedia,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("publish_media_button")
                ) {
                    if (isPublishing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = palette.canvas,
                            strokeWidth = 2.dp
                        )
                    } else {
                        val shareLabel = if (effectiveItems.size > 1 && mode != ComposerMode.STORY) {
                            "${stringResource(R.string.share_action)} (${effectiveItems.size})"
                        } else {
                            stringResource(R.string.share_action)
                        }
                        Text(shareLabel)
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Format selector + Multi-Select toggle (up to 100 items)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == ComposerMode.FEED_POST,
                        onClick = { mode = ComposerMode.FEED_POST },
                        label = { Text("Photo") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas
                        )
                    )
                    FilterChip(
                        selected = mode == ComposerMode.VIDEO_POST,
                        onClick = { mode = ComposerMode.VIDEO_POST },
                        label = { Text("Video") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas
                        )
                    )
                    FilterChip(
                        selected = mode == ComposerMode.SHORT_REEL,
                        onClick = { mode = ComposerMode.SHORT_REEL },
                        label = { Text("Short") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas
                        )
                    )
                    FilterChip(
                        selected = mode == ComposerMode.STORY,
                        onClick = { mode = ComposerMode.STORY },
                        label = { Text("Story") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas
                        )
                    )
                    if (mode != ComposerMode.STORY) {
                        FilterChip(
                            selected = multiSelectEnabled,
                            onClick = {
                                val next = !multiSelectEnabled
                                multiSelectEnabled = next
                                limitNotice = null
                                if (next && selectedItems.isEmpty()) {
                                    selectedItems = listOf(
                                        PickedVisualMediaResult(
                                            thumbnailKey = selectedImageKey,
                                            isVideo = selectedVideoUrl.isNotBlank() &&
                                                (selectedExternalSource.isBlank() || selectedExternalSource == PostItem.SOURCE_GALLERY),
                                            videoUriString = selectedVideoUrl,
                                            durationLabel = videoDurationLabel
                                        )
                                    )
                                } else if (!next && selectedItems.size > 1) {
                                    val first = selectedItems.first()
                                    selectedItems = listOf(first)
                                    selectedImageKey = first.thumbnailKey
                                    selectedVideoUrl = first.videoUriString
                                    videoDurationLabel = first.durationLabel
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Collections,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (multiSelectEnabled) {
                                        "${stringResource(R.string.multi_select_mode)} (${selectedItems.size}/100)"
                                    } else {
                                        "${stringResource(R.string.multi_select_mode)} (100)"
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.actionBlue,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("toggle_multi_select_chip")
                        )
                    }
                }

                // Multi-select status bar & batch progress
                if (isProcessingMedia) {
                    val (done, total) = mediaProcessProgress
                    val fraction = if (total > 0) done.toFloat() / total.toFloat() else 0f
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Preparing media $done / $total…",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.actionBlue
                            )
                        }
                    }
                }

                if (multiSelectEnabled || selectedItems.size > 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Collections,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Selected: ${selectedItems.size} / ${PostItem.MAX_CAROUSEL_ITEMS}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("multi_select_count_badge")
                                )
                                Text(
                                    text = limitNotice ?: stringResource(R.string.multi_select_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (limitNotice != null) palette.heartRed else palette.mutedInk
                                )
                            }
                            if (selectedItems.size < PostItem.MAX_CAROUSEL_ITEMS) {
                                TextButton(
                                    onClick = {
                                        multiSelectEnabled = true
                                        runCatching {
                                            multiMediaPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("add_more_multi_select_button")
                                ) {
                                    Text(stringResource(R.string.add_more_items))
                                }
                            }
                            TextButton(
                                onClick = {
                                    selectedItems = emptyList()
                                    multiSelectEnabled = false
                                    limitNotice = null
                                    selectedImageKey = StarterShowcase.ASSET_COFFEE
                                    selectedVideoUrl = ""
                                    videoDurationLabel = ""
                                },
                                modifier = Modifier.testTag("clear_multi_select_button")
                            ) {
                                Text(stringResource(R.string.clear_selection_action))
                            }
                        }
                    }
                }

                // Selected Photo / Video Preview (Swipeable HorizontalPager for multiple items)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(
                            when (mode) {
                                ComposerMode.FEED_POST -> 1.2f
                                ComposerMode.VIDEO_POST -> 1.45f
                                else -> 0.9f
                            }
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(16.dp))
                ) {
                    val isExternalLinkPost = selectedItems.size <= 1 && selectedExternalSource in setOf(
                        PostItem.SOURCE_YOUTUBE,
                        PostItem.SOURCE_INSTAGRAM,
                        PostItem.SOURCE_TIKTOK,
                        PostItem.SOURCE_FACEBOOK
                    )
                    if (effectiveItems.size > 1 && !isExternalLinkPost) {
                        HorizontalPager(
                            state = previewPagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("composer_carousel_pager")
                        ) { pageIndex ->
                            val slide = effectiveItems.getOrNull(pageIndex) ?: return@HorizontalPager
                            if (slide.isVideo && slide.videoUriString.isNotBlank()) {
                                PixgramVideoPlayer(
                                    videoUriString = slide.videoUriString,
                                    posterImageKey = slide.thumbnailKey,
                                    contentDescription = "Selected video slide ${pageIndex + 1}",
                                    isActive = pageIndex == previewPagerState.currentPage,
                                    externalFallbackUrl = selectedExternalUrl,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                PixgramMediaImage(
                                    imageKey = slide.thumbnailKey,
                                    contentDescription = "Selected slide ${pageIndex + 1}",
                                    contentScale = ContentScale.Crop,
                                    showLoadingIndicator = true,
                                    allowRetryOnError = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Surface(
                            color = palette.overlayScrim,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .testTag("composer_pager_counter")
                        ) {
                            Text(
                                text = "${previewPagerState.currentPage + 1} / ${effectiveItems.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.overlayText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (previewPagerState.currentPage > 0) {
                            Surface(
                                color = palette.overlayScrim,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        coroutineScope.launch {
                                            previewPagerState.animateScrollToPage((previewPagerState.currentPage - 1).coerceAtLeast(0))
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous slide",
                                        tint = palette.overlayText
                                    )
                                }
                            }
                        }

                        if (previewPagerState.currentPage < effectiveItems.lastIndex) {
                            Surface(
                                color = palette.overlayScrim,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        coroutineScope.launch {
                                            previewPagerState.animateScrollToPage(
                                                (previewPagerState.currentPage + 1).coerceAtMost(effectiveItems.lastIndex)
                                            )
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next slide",
                                        tint = palette.overlayText
                                    )
                                }
                            }
                        }
                    } else {
                        val isLocalPlayableVideo = selectedVideoUrl.isNotBlank() &&
                            (selectedExternalSource.isBlank() || selectedExternalSource == PostItem.SOURCE_GALLERY)
                        val activeColorFilter = if (mode == ComposerMode.SHORT_REEL) {
                            resolveFilterColorFilter(shortDraft.filterPreset)
                        } else {
                            null
                        }
                        val activePlaybackSpeed = if (mode == ComposerMode.SHORT_REEL) {
                            resolvePlaybackSpeed(shortDraft.effectPreset)
                        } else {
                            1f
                        }
                        if (isLocalPlayableVideo) {
                            PixgramVideoPlayer(
                                videoUriString = selectedVideoUrl,
                                posterImageKey = selectedImageKey,
                                contentDescription = "Selected video preview",
                                externalFallbackUrl = selectedExternalUrl,
                                playbackSpeed = activePlaybackSpeed,
                                posterColorFilter = activeColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            PixgramMediaImage(
                                imageKey = selectedImageKey,
                                contentDescription = "Selected preview",
                                contentScale = ContentScale.Crop,
                                showLoadingIndicator = true,
                                allowRetryOnError = true,
                                colorFilter = activeColorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (mode == ComposerMode.SHORT_REEL) {
                            ShortVisualOverlays(
                                filterPreset = shortDraft.filterPreset,
                                effectPreset = shortDraft.effectPreset,
                                overlayText = shortDraft.overlayText,
                                overlayTextStyle = shortDraft.overlayTextStyle,
                                overlaySticker = shortDraft.overlaySticker,
                                remixAuthorHandle = shortDraft.remixAuthorHandle,
                                isVideoSurface = isLocalPlayableVideo
                            )
                        }

                        val externalBadge: Pair<String, Color>? = when (selectedExternalSource) {
                            PostItem.SOURCE_YOUTUBE -> "YouTube Import" to Color(0xFFFF0000)
                            PostItem.SOURCE_INSTAGRAM -> "Instagram Import" to Color(0xFFE1306C)
                            PostItem.SOURCE_TIKTOK -> "TikTok Import" to Color(0xFF111111)
                            PostItem.SOURCE_FACEBOOK -> "Facebook Import" to Color(0xFF1877F2)
                            else -> null
                        }
                        if (externalBadge != null) {
                            Surface(
                                color = externalBadge.second.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = externalBadge.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else if (videoDurationLabel.isNotBlank()) {
                            Surface(
                                color = palette.overlayScrim,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Video • $videoDurationLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.overlayText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (mode == ComposerMode.STORY) {
                            if (storyStickers.hasMusic) {
                                StoryMusicStickerPill(
                                    musicTitle = storyStickers.musicTitle,
                                    musicArtist = storyStickers.musicArtist,
                                    musicSource = storyStickers.musicSource,
                                    artworkKey = storyStickers.musicArtworkKey,
                                    isPlaying = isPreviewingStoryMusic,
                                    isMuted = !isPreviewingStoryMusic,
                                    onToggleMute = {
                                        if (isPreviewingStoryMusic) {
                                            storyMusicPlayer.stop()
                                            isPreviewingStoryMusic = false
                                        } else {
                                            isPreviewingStoryMusic = true
                                            storyMusicPlayer.start(
                                                scope = coroutineScope,
                                                seedKey = "${storyStickers.musicTitle}_${storyStickers.musicArtist}",
                                                audioUrl = storyStickers.musicPreviewUrl,
                                                context = context,
                                                onFinished = { isPreviewingStoryMusic = false }
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .testTag("composer_story_music_pill")
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (storyStickers.hasGif) {
                                    StoryGifStickerBadge(
                                        gifKey = storyStickers.gifStickerKey,
                                        gifLabel = storyStickers.gifStickerLabel,
                                        modifier = Modifier.testTag("composer_story_gif_preview")
                                    )
                                }
                                if (storyStickers.locationSticker.isNotBlank() ||
                                    storyStickers.mentionSticker.isNotBlank() ||
                                    storyStickers.moodSticker.isNotBlank()
                                ) {
                                    StoryExtraTagsRow(
                                        locationSticker = storyStickers.locationSticker,
                                        mentionSticker = storyStickers.mentionSticker,
                                        moodSticker = storyStickers.moodSticker
                                    )
                                }
                                if (storyStickers.hasPoll) {
                                    StoryPollStickerCard(
                                        question = storyStickers.pollQuestion,
                                        optionA = storyStickers.pollOptionA,
                                        optionB = storyStickers.pollOptionB,
                                        votesA = 0L,
                                        votesB = 0L,
                                        selectedOption = null,
                                        onVote = {},
                                        interactive = false,
                                        modifier = Modifier.testTag("composer_story_poll_preview")
                                    )
                                }
                                if (storyStickers.hasQuestion) {
                                    StoryQuestionStickerCard(
                                        prompt = storyStickers.questionPrompt,
                                        replyCount = 0,
                                        isOwner = true,
                                        onClick = { activeStickerEditor = "question" },
                                        modifier = Modifier.testTag("composer_story_question_preview")
                                    )
                                }
                                if (storyStickers.hasLink) {
                                    StoryLinkStickerPill(
                                        linkUrl = storyStickers.linkUrl,
                                        linkLabel = storyStickers.linkLabel,
                                        onClick = { activeStickerEditor = "link" },
                                        modifier = Modifier.testTag("composer_story_link_preview")
                                    )
                                }
                            }
                        }
                    }
                }

                // Ordered Filmstrip Tray when Multi-Select has items
                if (selectedItems.isNotEmpty() && (multiSelectEnabled || selectedItems.size > 1)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_multi_filmstrip")
                    ) {
                        itemsIndexed(selectedItems, key = { idx, item -> "${idx}_${item.id}" }) { index, item ->
                            val isCurrentSlide = index == previewPagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isCurrentSlide) 2.5.dp else 0.75.dp,
                                        color = if (isCurrentSlide) palette.actionBlue else palette.hairline,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        val safeIndex = index.coerceIn(0, (effectiveItems.size - 1).coerceAtLeast(0))
                                        coroutineScope.launch {
                                            previewPagerState.animateScrollToPage(safeIndex)
                                        }
                                    }
                            ) {
                                PixgramMediaImage(
                                    imageKey = item.thumbnailKey,
                                    contentDescription = "Selected item ${index + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = if (isCurrentSlide) palette.actionBlue else palette.overlayScrim,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                if (item.isVideo) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Video slide",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                            .size(16.dp)
                                    )
                                }
                                Surface(
                                    color = palette.overlayScrim,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            val updated = selectedItems.toMutableList().apply {
                                                if (index in indices) removeAt(index)
                                            }
                                            selectedItems = updated
                                            limitNotice = null
                                            if (updated.isNotEmpty()) {
                                                val first = updated.first()
                                                selectedImageKey = first.thumbnailKey
                                                selectedVideoUrl = first.videoUriString
                                                videoDurationLabel = first.durationLabel
                                            } else {
                                                selectedImageKey = StarterShowcase.ASSET_COFFEE
                                                selectedVideoUrl = ""
                                                videoDurationLabel = ""
                                            }
                                        }
                                        .testTag("remove_selected_media_$index")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove item ${index + 1}",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Zero-permission Android Photo/Video Pickers (Story Photo + Story Video, or Post Single + Multi-Select)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (mode == ComposerMode.STORY) {
                        OutlinedButton(
                            onClick = {
                                multiSelectEnabled = false
                                runCatching {
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_photo),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                multiSelectEnabled = false
                                runCatching {
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_story_video_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.choose_video_action),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_photo_video),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                multiSelectEnabled = true
                                runCatching {
                                    multiMediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_multiple_media_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Collections,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.pick_multiple_media),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (onOpenYouTubeImport != null || onOpenSocialImport != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onOpenYouTubeImport != null) {
                            OutlinedButton(
                                onClick = onOpenYouTubeImport,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("composer_import_youtube_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SmartDisplay,
                                    contentDescription = null,
                                    tint = Color(0xFFFF0000),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.import_youtube_title),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                        if (onOpenSocialImport != null) {
                            OutlinedButton(
                                onClick = { onOpenSocialImport(SocialImportPlatform.INSTAGRAM) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("composer_import_instagram_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    tint = Color(0xFFE1306C),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.import_instagram_title),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenSocialImport(SocialImportPlatform.TIKTOK) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("composer_import_tiktok_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.import_tiktok_title),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenSocialImport(SocialImportPlatform.FACEBOOK) },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("composer_import_facebook_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = Color(0xFF1877F2),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.import_facebook_title),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Studio Camera Roll Presets (Tap to select, or add multiple in Multi-Select mode)
                Text(
                    text = if (multiSelectEnabled) {
                        "Tap Studio Roll shots to add to multi-select (up to 100)"
                    } else {
                        "Or select from Studio Roll"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(presetShots, key = { it.first }) { (key, label) ->
                        val matchedCount = selectedItems.count { it.thumbnailKey == key }
                        val isChosen = if (multiSelectEnabled) matchedCount > 0 else selectedImageKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(76.dp)
                                .clickable {
                                    if (multiSelectEnabled) {
                                        if (selectedItems.size >= PostItem.MAX_CAROUSEL_ITEMS) {
                                            limitNotice = context.getString(R.string.multi_select_limit_reached)
                                        } else {
                                            val added = PickedVisualMediaResult(
                                                thumbnailKey = key,
                                                isVideo = false
                                            )
                                            val updated = (selectedItems + added).take(PostItem.MAX_CAROUSEL_ITEMS)
                                            selectedItems = updated
                                            selectedImageKey = updated.first().thumbnailKey
                                            selectedVideoUrl = updated.first().videoUriString
                                            limitNotice = if (updated.size >= PostItem.MAX_CAROUSEL_ITEMS) {
                                                context.getString(R.string.multi_select_limit_reached)
                                            } else {
                                                null
                                            }
                                        }
                                    } else {
                                        selectedImageKey = key
                                        selectedVideoUrl = ""
                                        selectedExternalSource = ""
                                        selectedExternalUrl = ""
                                        selectedExternalVideoId = ""
                                        videoDurationLabel = ""
                                        selectedItems = listOf(
                                            PickedVisualMediaResult(
                                                thumbnailKey = key,
                                                isVideo = false
                                            )
                                        )
                                    }
                                }
                                .testTag("studio_roll_item_$key")
                        ) {
                            Box(modifier = Modifier.size(72.dp)) {
                                PixgramMediaImage(
                                    imageKey = key,
                                    contentDescription = label,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isChosen) 2.5.dp else 0.75.dp,
                                            color = if (isChosen) {
                                                if (multiSelectEnabled) palette.actionBlue else palette.ink
                                            } else {
                                                palette.hairline
                                            },
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                )
                                if (multiSelectEnabled) {
                                    Surface(
                                        color = if (matchedCount > 0) palette.actionBlue else palette.overlayScrim,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (matchedCount > 0) {
                                                Text(
                                                    text = "$matchedCount",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = "Add $label",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isChosen) palette.ink else palette.mutedInk,
                                maxLines = 1
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text(stringResource(R.string.caption_hint)) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_caption_input")
                )

                if (mode == ComposerMode.SHORT_REEL) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = if (selectedSoundSource == PostItem.SOUND_SPOTIFY) {
                                        Color(0xFF1DB954)
                                    } else {
                                        palette.ink
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.sound_picker_label),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onOpenAudioLibrary != null) {
                                    OutlinedButton(
                                        onClick = onOpenAudioLibrary,
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("composer_import_spotify_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.import_spotify_music_title),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF1DB954)
                                        )
                                    }
                                }
                            }

                            if (selectedSoundTitle.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.canvas)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PixgramMediaImage(
                                        imageKey = selectedSoundArtworkUrl.ifBlank { StarterShowcase.ASSET_NEON },
                                        contentDescription = selectedSoundTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedSoundTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.ink,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (selectedSoundSource == PostItem.SOUND_SPOTIFY) {
                                                "Spotify • $selectedSoundAuthor"
                                            } else {
                                                selectedSoundAuthor
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selectedSoundSource == PostItem.SOUND_SPOTIFY) {
                                                Color(0xFF1DB954)
                                            } else {
                                                palette.mutedInk
                                            },
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isPreviewingShortSound) {
                                                storyMusicPlayer.stop()
                                                isPreviewingShortSound = false
                                            } else {
                                                isPreviewingShortSound = true
                                                storyMusicPlayer.start(
                                                    scope = coroutineScope,
                                                    seedKey = "${selectedSoundTitle}_${selectedSoundAuthor}",
                                                    audioUrl = selectedSoundPreviewUrl,
                                                    context = context,
                                                    onFinished = { isPreviewingShortSound = false }
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("short_selected_sound_preview_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewingShortSound) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(R.string.preview_sound_action),
                                            tint = palette.ink
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = shortMusicSearchQuery,
                                onValueChange = { shortMusicSearchQuery = it },
                                placeholder = { Text(stringResource(R.string.short_music_search_hint)) },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.short_music_search_action),
                                        tint = palette.mutedInk
                                    )
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (shortMusicSearchQuery.isNotBlank()) {
                                            IconButton(onClick = { shortMusicSearchQuery = "" }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = stringResource(R.string.cd_clear_search),
                                                    tint = palette.mutedInk,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (onSearchSpotifyTracks != null) {
                                                TextButton(
                                                    onClick = { onSearchSpotifyTracks(shortMusicSearchQuery.trim()) },
                                                    modifier = Modifier.testTag("short_music_search_button")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.short_music_search_action),
                                                        color = Color(0xFF1DB954)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = palette.ink,
                                    unfocusedBorderColor = palette.hairline,
                                    focusedContainerColor = palette.canvas,
                                    unfocusedContainerColor = palette.canvas
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("short_music_search_input")
                            )

                            if (isSpotifyLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = Color(0xFF1DB954)
                                )
                            }

                            val musicQ = shortMusicSearchQuery.trim().lowercase()
                            val filteredImportedSounds = remember(importedSounds, musicQ) {
                                val unique = importedSounds.distinctBy { it.soundId.ifBlank { it.id } }
                                if (musicQ.isBlank()) unique
                                else unique.filter {
                                    it.title.lowercase().contains(musicQ) ||
                                        it.artistName.lowercase().contains(musicQ)
                                }
                            }
                            val filteredFeaturedSounds = remember(musicQ) {
                                val unique = StarterShowcase.featuredSounds.distinctBy { it.title }
                                if (musicQ.isBlank()) unique
                                else unique.filter {
                                    it.title.lowercase().contains(musicQ) ||
                                        it.authorHandle.lowercase().contains(musicQ)
                                }
                            }
                            val filteredSpotifySounds = remember(spotifyTracks, musicQ) {
                                if (musicQ.isBlank()) spotifyTracks.take(8)
                                else spotifyTracks.filter {
                                    it.title.lowercase().contains(musicQ) ||
                                        it.artistName.lowercase().contains(musicQ)
                                }.take(8)
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "sound_original_own") {
                                    val isOwnSound = selectedSoundTitle.isBlank()
                                    FilterChip(
                                        selected = isOwnSound,
                                        onClick = {
                                            selectedSoundTitle = ""
                                            selectedSoundAuthor = ""
                                            selectedSoundSource = PostItem.SOUND_ORIGINAL
                                            selectedSoundExternalUrl = ""
                                            selectedSoundPreviewUrl = ""
                                            selectedSoundArtworkUrl = ""
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.GraphicEq,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("Original Sound (Yours)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.ink,
                                            selectedLabelColor = palette.canvas
                                        )
                                    )
                                }
                                if (shortMusicSearchQuery.isNotBlank()) {
                                    item(key = "sound_custom_query") {
                                        val cleanQuery = shortMusicSearchQuery.trim()
                                        val isChosen = selectedSoundTitle == cleanQuery
                                        FilterChip(
                                            selected = isChosen,
                                            onClick = {
                                                selectedSoundTitle = cleanQuery
                                                selectedSoundAuthor = "Audio Track"
                                                selectedSoundSource = PostItem.SOUND_AUDIO
                                                selectedSoundExternalUrl = ""
                                                selectedSoundPreviewUrl = ""
                                                selectedSoundArtworkUrl = StarterShowcase.ASSET_NEON
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    stringResource(R.string.short_music_use_custom, cleanQuery),
                                                    maxLines = 1
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.actionBlue,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("short_music_use_custom_chip")
                                        )
                                    }
                                }
                                items(
                                    filteredSpotifySounds,
                                    key = { "spot_${it.id}" }
                                ) { track ->
                                    val formatted = "${track.title} — ${track.artistName}"
                                    val chosen = selectedSoundTitle == formatted
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            selectedSoundTitle = formatted
                                            selectedSoundAuthor = track.artistName
                                            selectedSoundSource = PostItem.SOUND_SPOTIFY
                                            selectedSoundExternalUrl = track.spotifyUrl
                                            selectedSoundPreviewUrl = track.previewUrl
                                            selectedSoundArtworkUrl = track.artworkUrl
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.MusicNote,
                                                contentDescription = null,
                                                tint = if (chosen) Color.White else Color(0xFF1DB954),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text(formatted, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF1DB954),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("short_spotify_chip_${track.id}")
                                    )
                                }
                                items(
                                    filteredImportedSounds,
                                    key = { "imp_${it.soundId.ifBlank { it.id }}" }
                                ) { imported ->
                                    val formattedTitle = if (imported.source == PostItem.SOUND_SPOTIFY) {
                                        "${imported.title} — ${imported.artistName}"
                                    } else {
                                        imported.title
                                    }
                                    val chosen = selectedSoundTitle == formattedTitle
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            selectedSoundTitle = formattedTitle
                                            selectedSoundAuthor = imported.artistName
                                            selectedSoundSource = imported.source
                                            selectedSoundExternalUrl = imported.externalUrl
                                            selectedSoundPreviewUrl = imported.previewUrl
                                            selectedSoundArtworkUrl = imported.artworkKey
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.MusicNote,
                                                contentDescription = null,
                                                tint = if (chosen) Color.White else Color(0xFF1DB954),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text(formattedTitle) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (imported.source == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.ink,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                                items(
                                    filteredFeaturedSounds,
                                    key = { it.title }
                                ) { track ->
                                    val chosen = selectedSoundTitle == track.title
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            selectedSoundTitle = track.title
                                            selectedSoundAuthor = track.authorHandle
                                            selectedSoundSource = track.source
                                            selectedSoundExternalUrl = track.externalUrl
                                            selectedSoundPreviewUrl = track.previewUrl
                                            selectedSoundArtworkUrl = track.coverAssetKey
                                        },
                                        label = { Text(track.title) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.ink,
                                            selectedLabelColor = palette.canvas
                                        )
                                    )
                                }
                            }
                        }
                    }

                    ShortsStudioToolsCard(
                        draft = shortDraft,
                        onDraftChange = { shortDraft = it },
                        onAppendCaptionTag = { tag ->
                            val clean = caption.trim()
                            if (!clean.contains(tag, ignoreCase = true)) {
                                caption = if (clean.isEmpty()) tag else "$clean $tag"
                            }
                        },
                        onRecordShort = {
                            val recordUri = createShortRecordingUri(context)
                            if (recordUri == null) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.short_camera_unavailable),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                pendingShortRecordingUriString = recordUri.toString()
                                val launched = runCatching {
                                    captureShortVideoLauncher.launch(recordUri)
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    pendingShortRecordingUriString = null
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.short_camera_unavailable),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onUploadShortVideo = {
                            multiSelectEnabled = false
                            runCatching {
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            }
                        },
                        selectedSoundTitle = selectedSoundTitle,
                        isPreviewingSound = isPreviewingShortSound,
                        onToggleSoundPreview = {
                            if (isPreviewingShortSound) {
                                storyMusicPlayer.stop()
                                isPreviewingShortSound = false
                            } else {
                                isPreviewingShortSound = true
                                storyMusicPlayer.start(
                                    scope = coroutineScope,
                                    seedKey = "${selectedSoundTitle}_${selectedSoundAuthor}",
                                    audioUrl = selectedSoundPreviewUrl,
                                    context = context,
                                    onFinished = { isPreviewingShortSound = false }
                                )
                            }
                        }
                    )
                }

                if (mode == ComposerMode.STORY) {
                    // Story Music Picker Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = if (storyStickers.musicSource == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.actionBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.story_music_section),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f)
                                )
                                if (storyStickers.hasMusic) {
                                    TextButton(
                                        onClick = {
                                            if (isPreviewingStoryMusic) {
                                                storyMusicPlayer.stop()
                                                isPreviewingStoryMusic = false
                                            } else {
                                                isPreviewingStoryMusic = true
                                                storyMusicPlayer.start(
                                                    scope = coroutineScope,
                                                    seedKey = "${storyStickers.musicTitle}_${storyStickers.musicArtist}",
                                                    audioUrl = storyStickers.musicPreviewUrl,
                                                    context = context,
                                                    onFinished = { isPreviewingStoryMusic = false }
                                                )
                                            }
                                        },
                                        modifier = Modifier.testTag("story_music_preview_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewingStoryMusic) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (isPreviewingStoryMusic) {
                                                stringResource(R.string.story_music_stop_preview)
                                            } else {
                                                stringResource(R.string.story_music_preview)
                                            }
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            storyMusicPlayer.stop()
                                            isPreviewingStoryMusic = false
                                            storyStickers = storyStickers.copy(
                                                musicTitle = "",
                                                musicArtist = "",
                                                musicSource = "",
                                                musicExternalUrl = "",
                                                musicPreviewUrl = "",
                                                musicArtworkKey = ""
                                            )
                                        },
                                        modifier = Modifier.testTag("story_music_remove_button")
                                    ) {
                                        Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                                    }
                                } else if (onOpenAudioLibrary != null) {
                                    OutlinedButton(
                                        onClick = onOpenAudioLibrary,
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("story_open_audio_library_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.import_spotify_music_title),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF1DB954)
                                        )
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(
                                    importedSounds.distinctBy { it.soundId.ifBlank { it.id } },
                                    key = { "st_imp_${it.soundId.ifBlank { it.id }}" }
                                ) { imported ->
                                    val chosen = storyStickers.musicTitle == imported.title &&
                                        storyStickers.musicArtist == imported.artistName
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            storyStickers = storyStickers.copy(
                                                musicTitle = imported.title,
                                                musicArtist = imported.artistName,
                                                musicSource = imported.source,
                                                musicExternalUrl = imported.externalUrl,
                                                musicPreviewUrl = imported.previewUrl,
                                                musicArtworkKey = imported.artworkKey
                                            )
                                        },
                                        label = { Text("${imported.title} — ${imported.artistName}", maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (imported.source == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.ink,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                                items(
                                    StarterShowcase.featuredSounds.distinctBy { it.title },
                                    key = { "st_feat_${it.title}" }
                                ) { track ->
                                    val chosen = storyStickers.musicTitle == track.title
                                    FilterChip(
                                        selected = chosen,
                                        onClick = {
                                            storyStickers = storyStickers.copy(
                                                musicTitle = track.title,
                                                musicArtist = track.authorHandle,
                                                musicSource = track.source,
                                                musicExternalUrl = track.externalUrl,
                                                musicPreviewUrl = track.previewUrl,
                                                musicArtworkKey = track.coverAssetKey
                                            )
                                        },
                                        label = { Text(track.title, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.ink,
                                            selectedLabelColor = palette.canvas
                                        ),
                                        modifier = Modifier.testTag("story_music_preset_${track.title}")
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = customMusicTitle,
                                    onValueChange = { customMusicTitle = it.take(120) },
                                    placeholder = { Text(stringResource(R.string.story_music_custom_title)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("story_music_custom_title_input")
                                )
                                OutlinedTextField(
                                    value = customMusicArtist,
                                    onValueChange = { customMusicArtist = it.take(80) },
                                    placeholder = { Text(stringResource(R.string.story_music_custom_artist)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("story_music_custom_artist_input")
                                )
                                Button(
                                    onClick = {
                                        if (customMusicTitle.isNotBlank()) {
                                            storyStickers = storyStickers.copy(
                                                musicTitle = customMusicTitle.trim(),
                                                musicArtist = customMusicArtist.trim().ifBlank { "Music" },
                                                musicSource = PostItem.SOUND_AUDIO,
                                                musicExternalUrl = "",
                                                musicPreviewUrl = "",
                                                musicArtworkKey = selectedImageKey
                                            )
                                        }
                                    },
                                    enabled = customMusicTitle.isNotBlank(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("story_music_apply_custom_button")
                                ) {
                                    Text(stringResource(R.string.sticker_apply_action))
                                }
                            }
                        }
                    }

                    // Story Stickers Toolbar (Polls, Questions, GIFs, Links & More)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.story_stickers_section),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = storyStickers.hasPoll,
                                    onClick = { activeStickerEditor = "poll" },
                                    leadingIcon = { Icon(Icons.Filled.Poll, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(stringResource(R.string.sticker_poll_label)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.actionBlue,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sticker_poll_button")
                                )
                                FilterChip(
                                    selected = storyStickers.hasQuestion,
                                    onClick = { activeStickerEditor = "question" },
                                    leadingIcon = { Icon(Icons.Filled.QuestionAnswer, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(stringResource(R.string.sticker_question_label)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.actionBlue,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sticker_question_button")
                                )
                                FilterChip(
                                    selected = storyStickers.hasGif,
                                    onClick = { activeStickerEditor = "gif" },
                                    leadingIcon = { Icon(Icons.Filled.GifBox, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(stringResource(R.string.sticker_gif_label)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.actionBlue,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sticker_gif_button")
                                )
                                FilterChip(
                                    selected = storyStickers.hasLink,
                                    onClick = { activeStickerEditor = "link" },
                                    leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(stringResource(R.string.sticker_link_label)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.actionBlue,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sticker_link_button")
                                )
                                val hasMore = storyStickers.locationSticker.isNotBlank() ||
                                    storyStickers.mentionSticker.isNotBlank() ||
                                    storyStickers.moodSticker.isNotBlank()
                                FilterChip(
                                    selected = hasMore,
                                    onClick = { activeStickerEditor = "more" },
                                    leadingIcon = { Icon(Icons.Filled.Mood, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(stringResource(R.string.sticker_more_label)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.actionBlue,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("sticker_more_button")
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        placeholder = { Text(stringResource(R.string.location_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.ink,
                            unfocusedBorderColor = palette.hairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("composer_location_input")
                    )
                }
            }
        }
    }

    // Sticker Editor Dialogs
    when (activeStickerEditor) {
        "poll" -> {
            var q by remember(storyStickers.pollQuestion) { mutableStateOf(storyStickers.pollQuestion) }
            var a by remember(storyStickers.pollOptionA) { mutableStateOf(storyStickers.pollOptionA.ifBlank { "Yes" }) }
            var b by remember(storyStickers.pollOptionB) { mutableStateOf(storyStickers.pollOptionB.ifBlank { "No" }) }
            AlertDialog(
                onDismissRequest = { activeStickerEditor = null },
                containerColor = palette.canvas,
                title = { Text(stringResource(R.string.sticker_poll_label), color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = q,
                            onValueChange = { q = it.take(140) },
                            placeholder = { Text(stringResource(R.string.sticker_poll_question_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_poll_question_input")
                        )
                        OutlinedTextField(
                            value = a,
                            onValueChange = { a = it.take(60) },
                            placeholder = { Text(stringResource(R.string.sticker_poll_option_a_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_poll_option_a_input")
                        )
                        OutlinedTextField(
                            value = b,
                            onValueChange = { b = it.take(60) },
                            placeholder = { Text(stringResource(R.string.sticker_poll_option_b_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_poll_option_b_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            storyStickers = storyStickers.copy(
                                pollQuestion = q.trim(),
                                pollOptionA = a.trim().ifBlank { "Yes" },
                                pollOptionB = b.trim().ifBlank { "No" }
                            )
                            activeStickerEditor = null
                        },
                        enabled = q.isNotBlank(),
                        modifier = Modifier.testTag("sticker_poll_apply_button")
                    ) {
                        Text(stringResource(R.string.sticker_apply_action))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (storyStickers.hasPoll) {
                            TextButton(
                                onClick = {
                                    storyStickers = storyStickers.copy(pollQuestion = "", pollOptionA = "", pollOptionB = "")
                                    activeStickerEditor = null
                                }
                            ) {
                                Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                            }
                        }
                        TextButton(onClick = { activeStickerEditor = null }) {
                            Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                        }
                    }
                }
            )
        }
        "question" -> {
            var prompt by remember(storyStickers.questionPrompt) {
                mutableStateOf(storyStickers.questionPrompt.ifBlank { "Ask me anything" })
            }
            AlertDialog(
                onDismissRequest = { activeStickerEditor = null },
                containerColor = palette.canvas,
                title = { Text(stringResource(R.string.sticker_question_label), color = palette.ink) },
                text = {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it.take(140) },
                        placeholder = { Text(stringResource(R.string.sticker_question_prompt_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sticker_question_prompt_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            storyStickers = storyStickers.copy(questionPrompt = prompt.trim())
                            activeStickerEditor = null
                        },
                        enabled = prompt.isNotBlank(),
                        modifier = Modifier.testTag("sticker_question_apply_button")
                    ) {
                        Text(stringResource(R.string.sticker_apply_action))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (storyStickers.hasQuestion) {
                            TextButton(
                                onClick = {
                                    storyStickers = storyStickers.copy(questionPrompt = "")
                                    activeStickerEditor = null
                                }
                            ) {
                                Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                            }
                        }
                        TextButton(onClick = { activeStickerEditor = null }) {
                            Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                        }
                    }
                }
            )
        }
        "gif" -> {
            AlertDialog(
                onDismissRequest = { activeStickerEditor = null },
                containerColor = palette.canvas,
                title = { Text(stringResource(R.string.sticker_gif_choose_title), color = palette.ink) },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        StarterShowcase.gifStickerPresets.chunked(2).forEach { rowPresets ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowPresets.forEach { preset ->
                                    val chosen = storyStickers.gifStickerKey == preset.key
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(preset.accentHex).copy(alpha = if (chosen) 1f else 0.85f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (chosen) 2.dp else 0.dp,
                                                color = palette.ink,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                storyStickers = storyStickers.copy(
                                                    gifStickerKey = preset.key,
                                                    gifStickerLabel = preset.label
                                                )
                                                activeStickerEditor = null
                                            }
                                            .testTag("gif_preset_${preset.key}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(preset.glyph, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                preset.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    gifStickerPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sticker_gif_pick_custom")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.sticker_gif_upload_photo))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { activeStickerEditor = null }) {
                        Text(stringResource(R.string.cd_close))
                    }
                },
                dismissButton = {
                    if (storyStickers.hasGif) {
                        TextButton(
                            onClick = {
                                storyStickers = storyStickers.copy(gifStickerKey = "", gifStickerLabel = "")
                                activeStickerEditor = null
                            }
                        ) {
                            Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                        }
                    }
                }
            )
        }
        "link" -> {
            var rawUrl by remember(storyStickers.linkUrl) { mutableStateOf(storyStickers.linkUrl) }
            var label by remember(storyStickers.linkLabel) { mutableStateOf(storyStickers.linkLabel) }
            var linkError by remember { mutableStateOf<String?>(null) }
            val invalidMsg = stringResource(R.string.sticker_link_invalid_url)
            AlertDialog(
                onDismissRequest = { activeStickerEditor = null },
                containerColor = palette.canvas,
                title = { Text(stringResource(R.string.sticker_link_label), color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rawUrl,
                            onValueChange = {
                                rawUrl = it.take(400)
                                linkError = null
                            },
                            placeholder = { Text(stringResource(R.string.sticker_link_url_hint)) },
                            singleLine = true,
                            isError = linkError != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_link_url_input")
                        )
                        if (linkError != null) {
                            Text(linkError ?: "", style = MaterialTheme.typography.labelSmall, color = palette.heartRed)
                        }
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it.take(60) },
                            placeholder = { Text(stringResource(R.string.sticker_link_label_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_link_label_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val normalized = normalizeStoryLinkUrl(rawUrl)
                            if (isValidStoryLinkUrl(normalized)) {
                                storyStickers = storyStickers.copy(
                                    linkUrl = normalized,
                                    linkLabel = label.trim()
                                )
                                activeStickerEditor = null
                            } else {
                                linkError = invalidMsg
                            }
                        },
                        enabled = rawUrl.isNotBlank(),
                        modifier = Modifier.testTag("sticker_link_apply_button")
                    ) {
                        Text(stringResource(R.string.sticker_apply_action))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (storyStickers.hasLink) {
                            TextButton(
                                onClick = {
                                    storyStickers = storyStickers.copy(linkUrl = "", linkLabel = "")
                                    activeStickerEditor = null
                                }
                            ) {
                                Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                            }
                        }
                        TextButton(onClick = { activeStickerEditor = null }) {
                            Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                        }
                    }
                }
            )
        }
        "more" -> {
            var loc by remember(storyStickers.locationSticker) { mutableStateOf(storyStickers.locationSticker) }
            var mention by remember(storyStickers.mentionSticker) { mutableStateOf(storyStickers.mentionSticker) }
            var mood by remember(storyStickers.moodSticker) { mutableStateOf(storyStickers.moodSticker) }
            AlertDialog(
                onDismissRequest = { activeStickerEditor = null },
                containerColor = palette.canvas,
                title = { Text(stringResource(R.string.sticker_more_label), color = palette.ink) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = loc,
                            onValueChange = { loc = it.take(80) },
                            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                            placeholder = { Text(stringResource(R.string.sticker_location_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_location_input")
                        )
                        OutlinedTextField(
                            value = mention,
                            onValueChange = { mention = it.take(40) },
                            leadingIcon = { Icon(Icons.Outlined.AlternateEmail, contentDescription = null) },
                            placeholder = { Text(stringResource(R.string.sticker_mention_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sticker_mention_input")
                        )
                        Text(
                            text = stringResource(R.string.sticker_mood_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mutedInk
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StarterShowcase.moodStickerPresets) { presetMood ->
                                FilterChip(
                                    selected = mood == presetMood,
                                    onClick = { mood = if (mood == presetMood) "" else presetMood },
                                    label = { Text(presetMood) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            storyStickers = storyStickers.copy(
                                locationSticker = loc.trim(),
                                mentionSticker = mention.trim().let {
                                    if (it.isEmpty()) "" else if (it.startsWith("@")) it else "@$it"
                                },
                                moodSticker = mood.trim()
                            )
                            activeStickerEditor = null
                        },
                        modifier = Modifier.testTag("sticker_more_apply_button")
                    ) {
                        Text(stringResource(R.string.sticker_apply_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeStickerEditor = null }) {
                        Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePostOptionsBottomSheet(
    post: FeedPost,
    onShareToStory: () -> Unit,
    onShareExternal: () -> Unit,
    onRemixShort: (() -> Unit)? = null,
    onRepost: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val mediaNoun = when {
        post.mediaType == PostItem.MEDIA_SHORT -> "Short"
        post.isVideoPost -> "video"
        else -> "post"
    }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.size(52.dp)) {
                    PixgramMediaImage(
                        imageKey = post.imageKey,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                    )
                    if (post.isVideoPost) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(3.dp)
                                .size(16.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.share_options_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = "@${post.authorHandle} • ${post.caption.ifBlank { mediaNoun }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onShareToStory()
                    }
                    .testTag("share_to_story_option_${post.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.ink,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = stringResource(R.string.share_to_story_action),
                                tint = palette.canvas,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_to_story_action),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink
                        )
                        Text(
                            text = stringResource(R.string.share_to_story_subtitle, mediaNoun),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                }
            }

            if (onRepost != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onRepost()
                        }
                        .testTag("share_repost_option_${post.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.actionBlue,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = stringResource(R.string.repost_action),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.repost_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Text(
                                text = stringResource(R.string.repost_sheet_subtitle, mediaNoun),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }
                    }
                }
            }

            if (onRemixShort != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onRemixShort()
                        }
                        .testTag("share_remix_option_${post.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.actionBlue,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Loop,
                                    contentDescription = stringResource(R.string.remix_short_action),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.remix_short_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Text(
                                text = stringResource(R.string.remixing_creator_banner, post.authorHandle),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onShareExternal()
                    }
                    .testTag("share_external_option_${post.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.canvas,
                        modifier = Modifier
                            .size(38.dp)
                            .border(0.75.dp, palette.hairline, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.share_externally_action),
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.share_externally_action),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink
                        )
                        Text(
                            text = stringResource(R.string.share_externally_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                }
            }

            if (post.externalUrl.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            if (!safeOpenExternalUrl(context, post.externalUrl)) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.no_app_to_open_link),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        .testTag("share_open_link_option_${post.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.open_external_video_action),
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.open_external_video_action),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

