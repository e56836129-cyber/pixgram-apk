package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.ImportedSoundItem
import com.example.data.model.MAX_NOTE_TEXT_LENGTH
import com.example.data.model.NOTE_EMOJI_PRESETS
import com.example.data.model.NoteBubble
import com.example.data.model.NoteDraft
import com.example.data.model.PostItem
import com.example.data.model.sanitizeNoteDraft
import com.example.data.spotify.SpotifyTrackItem
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NoteAttachmentTab {
    EMOJI,
    MUSIC,
    GIF,
    PHOTO,
    VIDEO
}

@Composable
fun NotesTray(
    avatarKey: String,
    ownNote: NoteBubble?,
    notes: List<NoteBubble>,
    onAddOrEditOwnNote: () -> Unit,
    onNoteClick: (NoteBubble) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val otherNotes = remember(notes, ownNote?.id) {
        notes.filter { !it.isOwnNote && it.id != ownNote?.id }
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notes_tray"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "own_note_item") {
            NoteTrayCircleItem(
                label = stringResource(R.string.your_note_label),
                avatarKey = avatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                note = ownNote,
                isOwnPlaceholder = ownNote == null,
                onClick = {
                    if (ownNote != null) onNoteClick(ownNote) else onAddOrEditOwnNote()
                },
                onQuickAddClick = onAddOrEditOwnNote,
                tag = "own_note_tray_item"
            )
        }

        items(
            items = otherNotes,
            key = { it.id }
        ) { note ->
            NoteTrayCircleItem(
                label = note.authorHandle,
                avatarKey = note.authorAvatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                note = note,
                isOwnPlaceholder = false,
                onClick = { onNoteClick(note) },
                onQuickAddClick = { onNoteClick(note) },
                tag = "note_tray_${note.id}"
            )
        }
    }
}

@Composable
private fun NoteTrayCircleItem(
    label: String,
    avatarKey: String,
    note: NoteBubble?,
    isOwnPlaceholder: Boolean,
    onClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    tag: String
) {
    val palette = PixgramTheme.palette
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(86.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(tag)
    ) {
        // Cloud thought bubble overlapping top of avatar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isOwnPlaceholder) palette.canvas else palette.surfaceElevated,
            border = BorderStroke(
                width = if (note != null) 1.dp else 0.75.dp,
                color = if (note != null) palette.actionBlue.copy(alpha = 0.45f) else palette.hairline
            ),
            shadowElevation = if (note != null) 2.dp else 0.dp,
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 32.dp)
                .clickable(onClick = if (isOwnPlaceholder) onQuickAddClick else onClick)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                if (note == null) {
                    Text(
                        text = stringResource(R.string.note_prompt_placeholder),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val headline = buildString {
                            if (note.emoji.isNotBlank()) {
                                append(note.emoji)
                                if (note.text.isNotBlank()) append(" ")
                            }
                            if (note.text.isNotBlank()) {
                                append(note.text)
                            }
                        }
                        if (headline.isNotBlank()) {
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (note.hasMusic || note.hasGif || note.hasMedia) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (note.hasMusic) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = note.musicTitle,
                                        tint = if (note.musicSource == PostItem.SOUND_SPOTIFY) Color(0xFF1DB954) else palette.actionBlue,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = note.musicTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.actionBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(56.dp)
                                    )
                                } else if (note.hasGif) {
                                    val preset = StarterShowcase.gifStickerPresets.firstOrNull { it.key == note.gifKey }
                                    Text(
                                        text = "${preset?.glyph ?: "🎞️"} GIF",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 1
                                    )
                                } else if (note.hasVideo) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Video",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedInk
                                    )
                                } else if (note.hasPhoto) {
                                    PixgramMediaImage(
                                        imageKey = note.mediaKey,
                                        contentDescription = note.text.ifBlank { "Note photo" },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Text(
                                        text = "Photo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Small thought-cloud connector dot
        Box(
            modifier = Modifier
                .offset(x = (-10).dp, y = (-2).dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isOwnPlaceholder) palette.canvas else palette.surfaceElevated)
                .border(0.75.dp, palette.hairline, CircleShape)
        )

        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            PixgramMediaImage(
                imageKey = avatarKey,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.5.dp,
                        color = if (note != null) palette.actionBlue else palette.hairline,
                        shape = CircleShape
                    )
            )
            if (isOwnPlaceholder) {
                Surface(
                    shape = CircleShape,
                    color = palette.actionBlue,
                    border = BorderStroke(1.5.dp, palette.canvas),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_note_title),
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            } else if (note?.isOwnNote == true) {
                Surface(
                    shape = CircleShape,
                    color = palette.ink,
                    border = BorderStroke(1.5.dp, palette.canvas),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clickable(onClick = onQuickAddClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.edit_note_title),
                            tint = palette.canvas,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.mutedInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddNoteSheet(
    avatarKey: String,
    initialDraft: NoteDraft = NoteDraft(),
    isEditingExisting: Boolean = false,
    importedSounds: List<ImportedSoundItem> = emptyList(),
    spotifyTracks: List<SpotifyTrackItem> = emptyList(),
    onSearchSpotify: ((String) -> Unit)? = null,
    onShareNote: (draft: NoteDraft, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteNote: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val player = remember { SoundPreviewPlayer() }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var activeTab by remember { mutableStateOf(NoteAttachmentTab.EMOJI) }
    var musicQuery by remember { mutableStateOf("") }
    var customMusicTitle by remember { mutableStateOf("") }
    var customMusicArtist by remember { mutableStateOf("") }
    var previewingMusicKey by remember { mutableStateOf<String?>(null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingMedia = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    encodePickedPhotoForFirestore(
                        context = context,
                        uri = uri,
                        maxSide = 720,
                        quality = 74,
                        maxDataUriChars = 240_000
                    )
                }
                isProcessingMedia = false
                if (encoded != null) {
                    draft = draft.copy(
                        mediaKind = PostItem.MEDIA_PHOTO,
                        mediaKey = encoded,
                        videoUrl = ""
                    )
                } else {
                    Toast.makeText(context, context.getString(R.string.photo_pick_error), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingMedia = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    processPickedVisualMedia(context, uri, maxSide = 640, quality = 70)
                }
                isProcessingMedia = false
                if (result != null && result.isVideo) {
                    draft = draft.copy(
                        mediaKind = PostItem.MEDIA_VIDEO,
                        mediaKey = result.thumbnailKey,
                        videoUrl = result.videoUriString
                    )
                } else {
                    Toast.makeText(context, context.getString(R.string.video_pick_error), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isSaving) {
                player.stop()
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("add_note_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(if (isEditingExisting) R.string.edit_note_title else R.string.add_note_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                if (isEditingExisting && onDeleteNote != null) {
                    IconButton(
                        onClick = {
                            player.stop()
                            onDeleteNote()
                        },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("delete_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.note_delete_action),
                            tint = palette.badgeRed
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (!isSaving) {
                            player.stop()
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("close_add_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
            }

            // Live Note Bubble Preview
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(0.75.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PixgramMediaImage(
                        imageKey = avatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                        contentDescription = stringResource(R.string.your_note_label),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (draft.emoji.isNotBlank()) {
                                Text(
                                    text = draft.emoji,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                            Text(
                                text = draft.text.ifBlank {
                                    if (draft.hasContent) "Ready to share" else stringResource(R.string.note_text_hint)
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (draft.text.isBlank() && !draft.hasContent) palette.mutedInk else palette.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (draft.hasMusic || draft.hasGif || draft.hasMedia) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (draft.hasMusic) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.actionBlue.copy(alpha = 0.14f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = palette.actionBlue,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = draft.musicTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.actionBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(96.dp)
                                            )
                                        }
                                    }
                                }
                                if (draft.hasGif) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.canvas
                                    ) {
                                        val preset = StarterShowcase.gifStickerPresets.firstOrNull { it.key == draft.gifKey }
                                        Text(
                                            text = "${preset?.glyph ?: "🎞️"} ${draft.gifLabel.ifBlank { "GIF" }}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (draft.hasMedia) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.canvas
                                    ) {
                                        Text(
                                            text = if (draft.hasVideo) "🎬 Video" else "📸 Photo",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = draft.text,
                onValueChange = { updated ->
                    if (updated.length <= MAX_NOTE_TEXT_LENGTH) {
                        draft = draft.copy(text = updated)
                    }
                },
                label = { Text(stringResource(R.string.note_text_hint)) },
                supportingText = { Text("${draft.text.length}/$MAX_NOTE_TEXT_LENGTH") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_text_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 5 Attachment Mode Tabs: Emoji / Music / GIF / Photo / Video
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabs = listOf(
                    Triple(NoteAttachmentTab.EMOJI, R.string.note_attachment_emoji, Icons.Outlined.AddReaction),
                    Triple(NoteAttachmentTab.MUSIC, R.string.note_attachment_music, Icons.Outlined.MusicNote),
                    Triple(NoteAttachmentTab.GIF, R.string.note_attachment_gif, Icons.Filled.Gif),
                    Triple(NoteAttachmentTab.PHOTO, R.string.note_attachment_photo, Icons.Outlined.PhotoLibrary),
                    Triple(NoteAttachmentTab.VIDEO, R.string.note_attachment_video, Icons.Outlined.Videocam)
                )
                items(tabs, key = { it.first.name }) { (tab, labelRes, icon) ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(stringResource(labelRes)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("note_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Active attachment editor body (bounded scrollable height)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 260.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    NoteAttachmentTab.EMOJI -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = draft.emoji,
                                    onValueChange = { draft = draft.copy(emoji = it.take(16)) },
                                    label = { Text(stringResource(R.string.note_custom_emoji_hint)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("note_emoji_input")
                                )
                                if (draft.emoji.isNotBlank()) {
                                    TextButton(
                                        onClick = { draft = draft.copy(emoji = "") },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(stringResource(R.string.sticker_remove_action))
                                    }
                                }
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(NOTE_EMOJI_PRESETS, key = { it.first }) { (emojiChar, label) ->
                                    val chosen = draft.emoji == emojiChar
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (chosen) palette.ink else palette.surfaceElevated,
                                        border = BorderStroke(0.75.dp, palette.hairline),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                draft = draft.copy(emoji = if (chosen) "" else emojiChar)
                                            }
                                            .testTag("note_emoji_preset_$emojiChar")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(emojiChar, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (chosen) palette.canvas else palette.ink
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    NoteAttachmentTab.MUSIC -> {
                        item {
                            OutlinedTextField(
                                value = musicQuery,
                                onValueChange = { q ->
                                    musicQuery = q
                                    if (q.trim().length >= 2) onSearchSpotify?.invoke(q.trim())
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Search, contentDescription = null)
                                },
                                label = { Text(stringResource(R.string.short_music_search_hint)) },
                                singleLine = true,
                                trailingIcon = {
                                    if (draft.hasMusic) {
                                        IconButton(onClick = {
                                            player.stop()
                                            previewingMusicKey = null
                                            draft = draft.copy(
                                                musicTitle = "",
                                                musicArtist = "",
                                                musicSource = "",
                                                musicExternalUrl = "",
                                                musicPreviewUrl = "",
                                                musicArtworkKey = ""
                                            )
                                        }) {
                                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.story_music_remove))
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("note_music_search_input")
                            )
                        }

                        val q = musicQuery.trim().lowercase()
                        val tracks = buildList {
                            StarterShowcase.featuredSounds.forEach { f ->
                                if (q.isEmpty() || f.title.lowercase().contains(q) || f.authorHandle.lowercase().contains(q)) {
                                    add(
                                        NoteDraft(
                                            musicTitle = f.title,
                                            musicArtist = f.authorHandle,
                                            musicSource = f.source,
                                            musicExternalUrl = f.externalUrl,
                                            musicPreviewUrl = f.previewUrl,
                                            musicArtworkKey = f.coverAssetKey
                                        )
                                    )
                                }
                            }
                            importedSounds.forEach { s ->
                                if (q.isEmpty() || s.title.lowercase().contains(q) || s.artistName.lowercase().contains(q)) {
                                    add(
                                        NoteDraft(
                                            musicTitle = s.title,
                                            musicArtist = s.artistName,
                                            musicSource = s.source,
                                            musicExternalUrl = s.externalUrl,
                                            musicPreviewUrl = s.previewUrl,
                                            musicArtworkKey = s.artworkKey
                                        )
                                    )
                                }
                            }
                            spotifyTracks.forEach { sp ->
                                if (q.isEmpty() || sp.title.lowercase().contains(q) || sp.artistName.lowercase().contains(q)) {
                                    add(
                                        NoteDraft(
                                            musicTitle = sp.title,
                                            musicArtist = sp.artistName,
                                            musicSource = PostItem.SOUND_SPOTIFY,
                                            musicExternalUrl = sp.spotifyUrl,
                                            musicPreviewUrl = sp.previewUrl,
                                            musicArtworkKey = sp.artworkUrl
                                        )
                                    )
                                }
                            }
                        }.distinctBy { "${it.musicTitle}_${it.musicArtist}" }

                        items(tracks, key = { "${it.musicTitle}_${it.musicArtist}" }) { track ->
                            val isSelected = draft.musicTitle == track.musicTitle && draft.musicArtist == track.musicArtist
                            val trackKey = "${track.musicTitle}_${track.musicArtist}"
                            val isPlayingThis = previewingMusicKey == trackKey
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) palette.actionBlue.copy(alpha = 0.14f) else palette.surfaceElevated,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) palette.actionBlue else palette.hairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        draft = draft.copy(
                                            musicTitle = track.musicTitle,
                                            musicArtist = track.musicArtist,
                                            musicSource = track.musicSource,
                                            musicExternalUrl = track.musicExternalUrl,
                                            musicPreviewUrl = track.musicPreviewUrl,
                                            musicArtworkKey = track.musicArtworkKey
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PixgramMediaImage(
                                        imageKey = track.musicArtworkKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                                        contentDescription = track.musicTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.musicTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.musicArtist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isPlayingThis) {
                                                player.stop()
                                                previewingMusicKey = null
                                            } else {
                                                previewingMusicKey = trackKey
                                                player.start(
                                                    scope = scope,
                                                    seedKey = track.musicTitle,
                                                    audioUrl = track.musicPreviewUrl,
                                                    context = context,
                                                    onFinished = { previewingMusicKey = null }
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(R.string.preview_sound_action),
                                            tint = palette.ink
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = palette.actionBlue
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customMusicTitle,
                                    onValueChange = { customMusicTitle = it.take(100) },
                                    label = { Text(stringResource(R.string.story_music_custom_title)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = customMusicArtist,
                                    onValueChange = { customMusicArtist = it.take(60) },
                                    label = { Text(stringResource(R.string.story_music_custom_artist)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                                FilledTonalApplyButton(
                                    enabled = customMusicTitle.isNotBlank(),
                                    label = stringResource(R.string.sticker_apply_action),
                                    onClick = {
                                        draft = draft.copy(
                                            musicTitle = customMusicTitle.trim(),
                                            musicArtist = customMusicArtist.trim().ifEmpty { "Original Audio" },
                                            musicSource = PostItem.SOUND_ORIGINAL,
                                            musicExternalUrl = "",
                                            musicPreviewUrl = "",
                                            musicArtworkKey = StarterShowcase.ASSET_NEON
                                        )
                                    }
                                )
                            }
                        }
                    }

                    NoteAttachmentTab.GIF -> {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (draft.hasGif) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StoryGifStickerBadge(
                                            gifKey = draft.gifKey,
                                            gifLabel = draft.gifLabel
                                        )
                                        TextButton(
                                            onClick = { draft = draft.copy(gifKey = "", gifLabel = "") },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.sticker_remove_action))
                                        }
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(StarterShowcase.gifStickerPresets, key = { it.key }) { preset ->
                                        val selected = draft.gifKey == preset.key
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) Color(preset.accentHex) else palette.surfaceElevated,
                                            border = BorderStroke(0.75.dp, palette.hairline),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    draft = if (selected) {
                                                        draft.copy(gifKey = "", gifLabel = "")
                                                    } else {
                                                        draft.copy(gifKey = preset.key, gifLabel = preset.label)
                                                    }
                                                }
                                                .testTag("note_gif_${preset.key}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(preset.glyph, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = preset.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (selected) Color.White else palette.ink
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    NoteAttachmentTab.PHOTO -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !isProcessingMedia,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("note_pick_photo_button")
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.note_pick_photo_action))
                                }
                                if (draft.hasPhoto) {
                                    TextButton(
                                        onClick = { draft = draft.copy(mediaKind = "", mediaKey = "", videoUrl = "") },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(stringResource(R.string.sticker_remove_action))
                                    }
                                }
                            }
                        }
                        if (isProcessingMedia) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                        if (draft.hasPhoto) {
                            item {
                                PixgramMediaImage(
                                    imageKey = draft.mediaKey,
                                    contentDescription = "Selected Note photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StarterShowcase.bannerBackgroundPresets, key = { it.first }) { (assetKey, title) ->
                                    val selected = draft.hasPhoto && draft.mediaKey == assetKey
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(88.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                draft = draft.copy(
                                                    mediaKind = PostItem.MEDIA_PHOTO,
                                                    mediaKey = assetKey,
                                                    videoUrl = ""
                                                )
                                            }
                                            .padding(4.dp)
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = assetKey,
                                            contentDescription = title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(72.dp, 54.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 0.75.dp,
                                                    color = if (selected) palette.actionBlue else palette.hairline,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    NoteAttachmentTab.VIDEO -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    enabled = !isProcessingMedia,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("note_pick_video_button")
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.note_pick_video_action))
                                }
                                if (draft.hasVideo) {
                                    TextButton(
                                        onClick = { draft = draft.copy(mediaKind = "", mediaKey = "", videoUrl = "") },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(stringResource(R.string.sticker_remove_action))
                                    }
                                }
                            }
                        }
                        if (isProcessingMedia) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                        if (draft.hasVideo) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black)
                                ) {
                                    PixgramVideoPlayer(
                                        videoUriString = draft.videoUrl,
                                        posterImageKey = draft.mediaKey.ifBlank { StarterShowcase.ASSET_NEON },
                                        contentDescription = "Note video preview",
                                        isActive = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            Spacer(modifier = Modifier.height(10.dp))

            val clean = sanitizeNoteDraft(draft)
            Button(
                onClick = {
                    if (!isSaving && clean.hasContent) {
                        player.stop()
                        isSaving = true
                        onShareNote(clean) { ok ->
                            isSaving = false
                            if (ok) onDismiss()
                        }
                    }
                },
                enabled = !isSaving && !isProcessingMedia && clean.hasContent,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_note_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = palette.canvas,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(if (isEditingExisting) R.string.note_update_action else R.string.note_share_action),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FilledTonalApplyButton(
    enabled: Boolean,
    label: String,
    onClick: () -> Unit
) {
    val palette = PixgramTheme.palette
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.actionBlue,
            contentColor = Color.White
        ),
        modifier = Modifier.height(48.dp)
    ) {
        Text(label)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailSheet(
    note: NoteBubble,
    onEditOwnNote: (() -> Unit)? = null,
    onDeleteOwnNote: (() -> Unit)? = null,
    onOpenAuthorProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val player = remember { SoundPreviewPlayer() }
    var isPlayingMusic by remember { mutableStateOf(false) }

    DisposableEffect(note.id) {
        onDispose { player.stop() }
    }

    ModalBottomSheet(
        onDismissRequest = {
            player.stop()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("note_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PixgramMediaImage(
                    imageKey = note.authorAvatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                    contentDescription = note.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.authorName.ifBlank { note.authorHandle },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = "/u/${note.authorHandle} • ${note.timeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                IconButton(onClick = {
                    player.stop()
                    onDismiss()
                }) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
            }

            if (note.emoji.isNotBlank() || note.text.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(0.75.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (note.emoji.isNotBlank()) {
                            Text(
                                text = note.emoji,
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        if (note.text.isNotBlank()) {
                            Text(
                                text = note.text,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink
                            )
                        }
                    }
                }
            }

            if (note.hasMusic) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(0.75.dp, palette.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PixgramMediaImage(
                            imageKey = note.musicArtworkKey.ifBlank { StarterShowcase.ASSET_NEON },
                            contentDescription = note.musicTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.musicTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = note.musicArtist.ifBlank { "Music" },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (isPlayingMusic) {
                                    player.stop()
                                    isPlayingMusic = false
                                } else {
                                    isPlayingMusic = true
                                    player.start(
                                        scope = scope,
                                        seedKey = note.musicTitle,
                                        audioUrl = note.musicPreviewUrl,
                                        context = context,
                                        onFinished = { isPlayingMusic = false }
                                    )
                                }
                            },
                            modifier = Modifier.testTag("note_detail_music_play")
                        ) {
                            Icon(
                                imageVector = if (isPlayingMusic) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.preview_sound_action),
                                tint = palette.actionBlue
                            )
                        }
                        if (note.musicExternalUrl.startsWith("https://")) {
                            IconButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(note.musicExternalUrl) }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = stringResource(R.string.open_in_spotify_action),
                                    tint = Color(0xFF1DB954)
                                )
                            }
                        }
                    }
                }
            }

            if (note.hasGif) {
                StoryGifStickerBadge(
                    gifKey = note.gifKey,
                    gifLabel = note.gifLabel
                )
            }

            if (note.hasVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black)
                ) {
                    PixgramVideoPlayer(
                        videoUriString = note.videoUrl,
                        posterImageKey = note.mediaKey.ifBlank { StarterShowcase.ASSET_NEON },
                        contentDescription = note.text.ifBlank { "Note video" },
                        isActive = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else if (note.hasPhoto) {
                PixgramMediaImage(
                    imageKey = note.mediaKey,
                    contentDescription = note.text.ifBlank { "Note photo" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (note.isOwnNote && onEditOwnNote != null) {
                    OutlinedButton(
                        onClick = {
                            player.stop()
                            onEditOwnNote()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("note_detail_edit_button")
                    ) {
                        Text(stringResource(R.string.edit_note_title))
                    }
                    if (onDeleteOwnNote != null) {
                        Button(
                            onClick = {
                                player.stop()
                                onDeleteOwnNote()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.badgeRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("note_detail_delete_button")
                        ) {
                            Text(stringResource(R.string.note_delete_action))
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            player.stop()
                            onOpenAuthorProfile()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvas
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("note_detail_profile_button")
                    ) {
                        Text("/u/${note.authorHandle} • ${stringResource(R.string.note_view_profile_action)}")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
