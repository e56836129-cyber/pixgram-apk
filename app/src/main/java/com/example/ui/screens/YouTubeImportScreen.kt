package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartDisplay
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.ImportedVideoItem
import com.example.data.youtube.YouTubeVideoItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.theme.PixgramTheme

private val YouTubeRed = Color(0xFFFF0000)

data class SelectedExternalVideo(
    val title: String,
    val channelName: String,
    val watchUrl: String,
    val thumbnailUrl: String,
    val videoId: String,
    val isShort: Boolean
)

@Composable
fun YouTubeImportScreen(
    importedVideos: List<ImportedVideoItem>,
    youtubeResults: List<YouTubeVideoItem>,
    isLoading: Boolean,
    isSearchConfigured: Boolean,
    isSignedIn: Boolean,
    initialSharedUrl: String = "",
    onOpenYouTubeApp: () -> Unit,
    onImportYouTubeLink: (String) -> Unit,
    onSearchYouTube: (String) -> Unit,
    onSaveYouTubeVideo: (YouTubeVideoItem) -> Unit,
    onDeleteImportedVideo: (String) -> Unit,
    onShareToPixgram: (SelectedExternalVideo) -> Unit,
    onRequireSignIn: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    var linkInput by remember(initialSharedUrl) { mutableStateOf(initialSharedUrl) }
    var searchQuery by remember { mutableStateOf("") }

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
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("youtube_import_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.import_youtube_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pixgram × YouTube App",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                }
                OutlinedButton(
                    onClick = onOpenYouTubeApp,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("launch_youtube_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SmartDisplay,
                        contentDescription = null,
                        tint = YouTubeRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.launch_youtube_app_action),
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Direct YouTube Link & Share-Sheet Import Card
                    item(key = "youtube_link_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(YouTubeRed),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Import from YouTube App",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                        Text(
                                            text = "Supports Videos, Shorts, Playlists & Channels",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = linkInput,
                                    onValueChange = { linkInput = it },
                                    placeholder = { Text(stringResource(R.string.import_youtube_link_hint)) },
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
                                        focusedBorderColor = YouTubeRed,
                                        unfocusedBorderColor = palette.hairline,
                                        focusedContainerColor = palette.canvas,
                                        unfocusedContainerColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("youtube_link_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isSignedIn) {
                                                onRequireSignIn()
                                            } else {
                                                onImportYouTubeLink(linkInput)
                                            }
                                        },
                                        enabled = linkInput.isNotBlank() && !isLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = YouTubeRed,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("youtube_import_link_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.import_youtube_link_action),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.canvas,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.youtube_share_tip),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. YouTube Search (Optional YOUTUBE_API_KEY via AI Studio Secrets)
                    item(key = "youtube_search_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Search YouTube",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = { Text(stringResource(R.string.youtube_search_hint)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = palette.mutedInk
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.ink,
                                            unfocusedBorderColor = palette.hairline,
                                            focusedContainerColor = palette.canvas,
                                            unfocusedContainerColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("youtube_search_input")
                                    )
                                    Button(
                                        onClick = { onSearchYouTube(searchQuery) },
                                        enabled = searchQuery.isNotBlank() && !isLoading,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("youtube_search_button")
                                    ) {
                                        Text("Find")
                                    }
                                }

                                if (!isSearchConfigured) {
                                    Text(
                                        text = stringResource(R.string.youtube_api_setup_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                            }
                        }
                    }

                    // 3. Fetched / Searched YouTube Results
                    if (youtubeResults.isNotEmpty()) {
                        item(key = "youtube_results_header") {
                            Text(
                                text = "Ready to import (${youtubeResults.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                        }
                        items(youtubeResults.distinctBy { it.videoId }, key = { "yt_res_${it.videoId}" }) { video ->
                            YouTubeVideoResultRow(
                                title = video.title,
                                channelName = video.channelName,
                                thumbnailUrl = video.thumbnailUrl,
                                watchUrl = video.watchUrl,
                                isShort = video.isShort,
                                isSaved = importedVideos.any { it.videoId == video.videoId },
                                onOpenInYouTube = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(video.watchUrl)))
                                    }
                                },
                                onSave = {
                                    if (!isSignedIn) onRequireSignIn() else onSaveYouTubeVideo(video)
                                },
                                onShareToPixgram = {
                                    if (!isSignedIn) {
                                        onRequireSignIn()
                                    } else {
                                        onShareToPixgram(
                                            SelectedExternalVideo(
                                                title = video.title,
                                                channelName = video.channelName,
                                                watchUrl = video.watchUrl,
                                                thumbnailUrl = video.thumbnailUrl,
                                                videoId = video.videoId,
                                                isShort = video.isShort
                                            )
                                        )
                                    }
                                },
                                onDelete = null
                            )
                        }
                    }

                    // 4. Saved Imported YouTube Videos
                    item(key = "imported_youtube_header") {
                        Text(
                            text = stringResource(R.string.your_imported_youtube_section),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (importedVideos.isEmpty()) {
                        item(key = "imported_youtube_empty") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No imported YouTube videos yet. Paste any YouTube link above or share directly from the YouTube app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(importedVideos.distinctBy { it.videoId }, key = { "yt_saved_${it.videoId}" }) { saved ->
                            YouTubeVideoResultRow(
                                title = saved.title,
                                channelName = saved.channelName,
                                thumbnailUrl = saved.thumbnailUrl,
                                watchUrl = saved.watchUrl,
                                isShort = saved.isShort,
                                isSaved = true,
                                onOpenInYouTube = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(saved.watchUrl)))
                                    }
                                },
                                onSave = null,
                                onShareToPixgram = {
                                    onShareToPixgram(
                                        SelectedExternalVideo(
                                            title = saved.title,
                                            channelName = saved.channelName,
                                            watchUrl = saved.watchUrl,
                                            thumbnailUrl = saved.thumbnailUrl,
                                            videoId = saved.videoId,
                                            isShort = saved.isShort
                                        )
                                    )
                                },
                                onDelete = { onDeleteImportedVideo(saved.videoId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeVideoResultRow(
    title: String,
    channelName: String,
    thumbnailUrl: String,
    watchUrl: String,
    isShort: Boolean,
    isSaved: Boolean,
    onOpenInYouTube: () -> Unit,
    onSave: (() -> Unit)?,
    onShareToPixgram: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.canvas,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 112.dp, height = 66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenInYouTube)
                ) {
                    PixgramMediaImage(
                        imageKey = thumbnailUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = YouTubeRed.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = if (isShort) "YT Short" else "YouTube",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = channelName,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_youtube_${watchUrl.hashCode()}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove video",
                            tint = palette.mutedInk
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenInYouTube,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.open_youtube_app_action),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.ink
                    )
                }
                if (onSave != null && !isSaved) {
                    OutlinedButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink
                        )
                    }
                }
                Button(
                    onClick = onShareToPixgram,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Text(
                        text = stringResource(R.string.share_to_pixgram_action),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
