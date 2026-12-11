package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ImportedVideoItem
import com.example.data.social.SocialImportPlatform
import com.example.data.social.SocialImportedMediaItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.theme.PixgramTheme

private val InstagramMagenta = Color(0xFFE1306C)
private val TikTokInk = Color(0xFF111111)
private val FacebookBlue = Color(0xFF1877F2)

data class SelectedSocialImportMedia(
    val platform: SocialImportPlatform,
    val title: String,
    val creatorName: String,
    val canonicalUrl: String,
    val thumbnailUrl: String,
    val mediaId: String,
    val isShortForm: Boolean,
    val isVideo: Boolean
)

@Composable
fun SocialImportScreen(
    initialPlatform: SocialImportPlatform,
    importedItems: List<ImportedVideoItem>,
    resolvedPreview: SocialImportedMediaItem?,
    isLoading: Boolean,
    isSignedIn: Boolean,
    initialSharedUrl: String = "",
    onOpenPlatformApp: (SocialImportPlatform) -> Unit,
    onImportLink: (String, SocialImportPlatform) -> Unit,
    onDeleteImportedItem: (String) -> Unit,
    onShareToPixgram: (SelectedSocialImportMedia) -> Unit,
    onRequireSignIn: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    var selectedPlatform by remember(initialPlatform) { mutableStateOf(initialPlatform) }
    var linkInput by remember(initialSharedUrl) { mutableStateOf(initialSharedUrl) }

    val filteredImported = remember(importedItems, selectedPlatform) {
        importedItems.filter { it.source.equals(selectedPlatform.sourceKey, ignoreCase = true) }
    }

    val platformAccent = when (selectedPlatform) {
        SocialImportPlatform.INSTAGRAM -> InstagramMagenta
        SocialImportPlatform.TIKTOK -> TikTokInk
        SocialImportPlatform.FACEBOOK -> FacebookBlue
    }
    val openAppLabel = when (selectedPlatform) {
        SocialImportPlatform.INSTAGRAM -> stringResource(R.string.open_instagram_app_action)
        SocialImportPlatform.TIKTOK -> stringResource(R.string.open_tiktok_app_action)
        SocialImportPlatform.FACEBOOK -> stringResource(R.string.open_facebook_app_action)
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
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("social_import_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.import_social_apps_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pixgram × ${selectedPlatform.displayName} App",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                }
                OutlinedButton(
                    onClick = { onOpenPlatformApp(selectedPlatform) },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("open_social_app_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = openAppLabel,
                        tint = platformAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = openAppLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                }
            }

            // Platform Switcher Tabs (Instagram / TikTok / Facebook)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SocialImportPlatform.entries.forEach { platform ->
                    val chosen = selectedPlatform == platform
                    val accent = when (platform) {
                        SocialImportPlatform.INSTAGRAM -> InstagramMagenta
                        SocialImportPlatform.TIKTOK -> TikTokInk
                        SocialImportPlatform.FACEBOOK -> FacebookBlue
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (chosen) accent else palette.surfaceElevated,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedPlatform = platform }
                            .testTag("social_tab_${platform.sourceKey}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = platformIcon(platform),
                                contentDescription = platform.displayName,
                                tint = if (chosen) Color.White else accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = platform.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (chosen) Color.White else palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Android Share Sheet Tip
                    item(key = "social_share_tip") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = platformAccent.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, platformAccent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    tint = platformAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(R.string.social_share_tip),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.ink
                                )
                            }
                        }
                    }

                    // Paste Link & Import Card
                    item(key = "social_link_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Link,
                                        contentDescription = null,
                                        tint = platformAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when (selectedPlatform) {
                                            SocialImportPlatform.INSTAGRAM -> stringResource(R.string.import_instagram_title)
                                            SocialImportPlatform.TIKTOK -> stringResource(R.string.import_tiktok_title)
                                            SocialImportPlatform.FACEBOOK -> stringResource(R.string.import_facebook_title)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }

                                OutlinedTextField(
                                    value = linkInput,
                                    onValueChange = { linkInput = it },
                                    placeholder = {
                                        Text(
                                            text = when (selectedPlatform) {
                                                SocialImportPlatform.INSTAGRAM -> "https://www.instagram.com/reel/..."
                                                SocialImportPlatform.TIKTOK -> "https://www.tiktok.com/@user/video/..."
                                                SocialImportPlatform.FACEBOOK -> "https://www.facebook.com/reel/..."
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = platformAccent,
                                        unfocusedBorderColor = palette.hairline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("social_link_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            if (!isSignedIn) {
                                                onRequireSignIn()
                                            } else {
                                                onImportLink(linkInput, selectedPlatform)
                                            }
                                        },
                                        enabled = linkInput.isNotBlank() && !isLoading,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = platformAccent,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("social_import_link_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text("${stringResource(R.string.social_import_action)} ${selectedPlatform.displayName}")
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onOpenPlatformApp(selectedPlatform) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("social_launch_app_cta")
                                    ) {
                                        Text(
                                            text = openAppLabel,
                                            color = palette.ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Resolved Preview Card (when just fetched)
                    if (resolvedPreview != null && resolvedPreview.platform == selectedPlatform) {
                        item(key = "resolved_preview_card") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.canvas,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, platformAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .testTag("social_resolved_preview")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(palette.surfaceElevated)
                                        ) {
                                            PixgramMediaImage(
                                                imageKey = resolvedPreview.thumbnailUrl,
                                                contentDescription = resolvedPreview.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (resolvedPreview.isVideo) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .size(26.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = resolvedPreview.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "@${resolvedPreview.creatorName} • ${resolvedPreview.platform.displayName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onOpenPlatformApp(selectedPlatform) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(openAppLabel, color = palette.ink)
                                        }
                                        Button(
                                            onClick = {
                                                onShareToPixgram(
                                                    SelectedSocialImportMedia(
                                                        platform = resolvedPreview.platform,
                                                        title = resolvedPreview.title,
                                                        creatorName = resolvedPreview.creatorName,
                                                        canonicalUrl = resolvedPreview.canonicalUrl,
                                                        thumbnailUrl = resolvedPreview.thumbnailUrl,
                                                        mediaId = resolvedPreview.mediaId,
                                                        isShortForm = resolvedPreview.isShortForm,
                                                        isVideo = resolvedPreview.isVideo
                                                    )
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.ink,
                                                contentColor = palette.canvas
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("social_preview_share_button")
                                        ) {
                                            Text(stringResource(R.string.share_to_pixgram_action))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Imported Items Saved to Library for Selected Platform
                    item(key = "saved_social_header") {
                        Text(
                            text = "${stringResource(R.string.your_imported_social_section)} ${selectedPlatform.displayName} (${filteredImported.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink
                        )
                    }

                    if (filteredImported.isEmpty()) {
                        item(key = "saved_social_empty") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No ${selectedPlatform.displayName} posts or videos imported yet. Paste a link above or tap Share → Pixgram inside the ${selectedPlatform.displayName} app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredImported.distinctBy { it.id }, key = { "soc_${it.id}" }) { saved ->
                            SocialImportedItemRow(
                                platform = selectedPlatform,
                                accentColor = platformAccent,
                                item = saved,
                                onOpenExternal = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(saved.watchUrl.ifBlank { selectedPlatform.webUrl })
                                            )
                                        )
                                    }
                                },
                                onShareToPixgram = {
                                    onShareToPixgram(
                                        SelectedSocialImportMedia(
                                            platform = selectedPlatform,
                                            title = saved.title,
                                            creatorName = saved.channelName,
                                            canonicalUrl = saved.watchUrl,
                                            thumbnailUrl = saved.thumbnailUrl,
                                            mediaId = saved.videoId,
                                            isShortForm = saved.isShort,
                                            isVideo = saved.isShort || saved.watchUrl.contains("/watch") || saved.watchUrl.contains("/video")
                                        )
                                    )
                                },
                                onDelete = { onDeleteImportedItem(saved.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialImportedItemRow(
    platform: SocialImportPlatform,
    accentColor: Color,
    item: ImportedVideoItem,
    onOpenExternal: () -> Unit,
    onShareToPixgram: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceElevated,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
            .testTag("social_imported_row_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 88.dp, height = 56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.ink)
                ) {
                    PixgramMediaImage(
                        imageKey = item.thumbnailUrl.ifBlank { platform.fallbackAsset },
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${item.channelName} • ${platform.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_post),
                        tint = palette.mutedInk
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenExternal,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Open in ${platform.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onShareToPixgram,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_share_to_pixgram_${item.id}")
                ) {
                    Text(
                        text = stringResource(R.string.share_to_pixgram_action),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun platformIcon(platform: SocialImportPlatform): ImageVector = when (platform) {
    SocialImportPlatform.INSTAGRAM -> Icons.Outlined.CameraAlt
    SocialImportPlatform.TIKTOK -> Icons.Outlined.MusicNote
    SocialImportPlatform.FACEBOOK -> Icons.Outlined.Public
}
