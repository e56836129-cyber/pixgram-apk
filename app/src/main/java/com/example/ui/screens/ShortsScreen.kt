package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import com.example.ui.ShortsErrorReason
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.PixgramVideoPlayer
import com.example.ui.components.RepostAttributionBanner
import com.example.ui.components.RepostPostBottomSheet
import com.example.ui.components.SharePostOptionsBottomSheet
import com.example.ui.components.ShortVisualOverlays
import com.example.ui.components.formatCount
import com.example.ui.components.resolveFilterColorFilter
import com.example.ui.components.resolvePlaybackSpeed
import com.example.ui.components.safeOpenExternalUrl
import com.example.ui.resolveShortsErrorReason
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.launch

@Composable
fun ShortsScreen(
    currentUserId: String,
    shorts: List<FeedPost>,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onShareToStory: (FeedPost) -> Unit = {},
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit = {},
    onToggleDownload: (FeedPost) -> Unit = {},
    onRecordWatchHistory: (FeedPost) -> Unit = {},
    onToggleSubscribe: (FeedPost) -> Unit,
    onCreatorClick: (FeedPost) -> Unit = {},
    onOpenCreatorByHandle: (handle: String, avatarKey: String) -> Unit = { _, _ -> },
    onUseSound: (SelectedAudioTrack) -> Unit = {},
    onRemixShort: (FeedPost) -> Unit = {},
    onRepostPost: ((FeedPost, String) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    onOpenAnalytics: () -> Unit = {},
    onOpenAudioLibrary: () -> Unit = {},
    onOpenYouTubeImport: () -> Unit = {},
    onOpenSocialImport: () -> Unit = {},
    onOpenSmartTv: (() -> Unit)? = null,
    onCreateShort: () -> Unit,
    feedErrorMessage: String? = null,
    shortsErrorReason: ShortsErrorReason? = null,
    isRefreshing: Boolean = false,
    onRetryFeed: () -> Unit = {},
    onDismissFeedError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val bottomBarPadding = LocalPixgramBottomBarPadding.current
    var activeSoundTarget by remember { mutableStateOf<OriginalSoundTarget?>(null) }
    var shareTargetShort by remember { mutableStateOf<FeedPost?>(null) }
    var repostTargetShort by remember { mutableStateOf<FeedPost?>(null) }
    val resolvedErrorReason = shortsErrorReason ?: resolveShortsErrorReason(
        failureKind = null,
        errorMessage = feedErrorMessage,
        rawError = null
    )

    if (shorts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.ink)
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!feedErrorMessage.isNullOrBlank()) {
                ShortsErrorBannerCard(
                    reason = resolvedErrorReason,
                    rawErrorMessage = feedErrorMessage,
                    isRefreshing = isRefreshing,
                    onRetry = onRetryFeed,
                    onDismiss = null,
                    onRequestSignIn = onRequestSignIn,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Text(
                        text = stringResource(R.string.shorts_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.overlayText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.shorts_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.overlayText.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onRetryFeed,
                            enabled = !isRefreshing,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.overlayText),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("shorts_retry_button")
                        ) {
                            Text(stringResource(R.string.shorts_retry_uppercase))
                        }
                        Button(
                            onClick = onCreateShort,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("shorts_empty_create_button")
                        ) {
                            Text(stringResource(R.string.create_short_title))
                        }
                    }
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { shorts.size })
    LaunchedEffect(pagerState.currentPage, shorts) {
        shorts.getOrNull(pagerState.currentPage)?.let { currentShort ->
            onRecordWatchHistory(currentShort)
        }
    }
    val motionTransition = rememberInfiniteTransition(label = "shortsMotion")
    val zoomScale by motionTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kenBurnsZoom"
    )
    val discRotation by motionTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "soundDiscSpin"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.ink)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val short = shorts[page]
            val isExternalVideoLink = short.externalSource in setOf(
                PostItem.SOURCE_YOUTUBE,
                PostItem.SOURCE_INSTAGRAM,
                PostItem.SOURCE_TIKTOK,
                PostItem.SOURCE_FACEBOOK
            )
            val isPlayableVideo = short.videoUrl.isNotBlank() && !isExternalVideoLink
            val shortColorFilter = remember(short.filterPreset) {
                resolveFilterColorFilter(short.filterPreset)
            }
            val shortPlaybackSpeed = remember(short.effectPreset) {
                resolvePlaybackSpeed(short.effectPreset)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (isPlayableVideo) {
                    PixgramVideoPlayer(
                        videoUriString = short.videoUrl,
                        posterImageKey = short.imageKey,
                        contentDescription = short.caption,
                        isActive = page == pagerState.currentPage && shareTargetShort == null && activeSoundTarget == null,
                        externalFallbackUrl = short.externalUrl,
                        playbackSpeed = shortPlaybackSpeed,
                        posterColorFilter = shortColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PixgramMediaImage(
                        imageKey = short.imageKey,
                        contentDescription = short.caption,
                        contentScale = ContentScale.Crop,
                        colorFilter = shortColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                            }
                    )
                    if (isExternalVideoLink && short.externalUrl.isNotBlank()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(60.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (!safeOpenExternalUrl(context, short.externalUrl)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.no_app_to_open_link),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .testTag("short_external_play_${short.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_video),
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                ShortVisualOverlays(
                    filterPreset = short.filterPreset,
                    effectPreset = short.effectPreset,
                    overlayText = short.overlayText,
                    overlayTextStyle = short.overlayTextStyle,
                    overlaySticker = short.overlaySticker,
                    remixAuthorHandle = short.remixAuthorHandle,
                    onRemixSourceClick = if (short.remixAuthorHandle.isNotBlank()) {
                        {
                            val sourceIdx = shorts.indexOfFirst { it.id == short.remixSourcePostId }
                            if (sourceIdx >= 0) {
                                scope.launch { pagerState.animateScrollToPage(sourceIdx) }
                            } else {
                                onOpenCreatorByHandle(short.remixAuthorHandle, short.authorAvatarKey)
                            }
                        }
                    } else null,
                    isVideoSurface = isPlayableVideo
                )

                // Top & bottom subtle gradients for legible overlay text
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                            )
                        )
                )

                // Right Vertical Engagement Rail
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, top = 84.dp, bottom = 20.dp + bottomBarPadding)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onToggleLike(short) },
                            modifier = Modifier.testTag("short_like_${short.id}")
                        ) {
                            Icon(
                                imageVector = if (short.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = stringResource(R.string.cd_like_post),
                                tint = if (short.isLiked) palette.heartRed else palette.overlayText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = formatCount(short.likesCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onOpenComments(short) },
                            modifier = Modifier.testTag("short_comment_${short.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = stringResource(R.string.cd_comment_post),
                                tint = palette.overlayText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = formatCount(short.commentsCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onToggleBookmark(short) },
                            modifier = Modifier.testTag("short_bookmark_${short.id}")
                        ) {
                            Icon(
                                imageVector = if (short.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(R.string.cd_bookmark_post),
                                tint = if (short.isBookmarked) palette.actionBlue else palette.overlayText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = if (short.isBookmarked) {
                                stringResource(R.string.saved_short_action)
                            } else {
                                stringResource(R.string.save_short_action)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onRemixShort(short) },
                            modifier = Modifier.testTag("short_remix_${short.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Loop,
                                contentDescription = stringResource(R.string.remix_short_action),
                                tint = palette.overlayText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.remix_short_action),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }

                    if (onRepostPost != null || onRequestSignIn != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = {
                                    if (onRepostPost != null) {
                                        repostTargetShort = short
                                    } else {
                                        onRequestSignIn?.invoke()
                                    }
                                },
                                modifier = Modifier.testTag("short_repost_${short.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = stringResource(R.string.repost_action),
                                    tint = if (short.isReposted) palette.actionBlue else palette.overlayText,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = if (short.repostsCount > 0L) {
                                    formatCount(short.repostsCount)
                                } else {
                                    stringResource(R.string.repost_action)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (short.isReposted) palette.actionBlue else palette.overlayText
                            )
                        }
                    }

                    IconButton(
                        onClick = { onToggleWatchLater(short) },
                        modifier = Modifier.testTag("short_watch_later_${short.id}")
                    ) {
                        Icon(
                            imageVector = if (short.isWatchLater) Icons.Filled.WatchLater else Icons.Outlined.Schedule,
                            contentDescription = stringResource(R.string.watch_later_action),
                            tint = if (short.isWatchLater) palette.actionBlue else palette.overlayText,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { onToggleDownload(short) },
                        modifier = Modifier.testTag("short_download_${short.id}")
                    ) {
                        Icon(
                            imageVector = if (short.isDownloaded) Icons.Filled.DownloadDone else Icons.Outlined.DownloadForOffline,
                            contentDescription = stringResource(R.string.download_offline_action),
                            tint = if (short.isDownloaded) palette.actionBlue else palette.overlayText,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { shareTargetShort = short },
                            modifier = Modifier.testTag("short_share_${short.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = stringResource(R.string.cd_share_post),
                                tint = palette.overlayText,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.share_action),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }

                    // Spinning Original Sound / Spotify Album Disc
                    val resolvedSoundTitle = StarterShowcase.resolveSoundTitle(short)
                    val resolvedSoundAuthor = StarterShowcase.resolveSoundAuthor(short)
                    val resolvedSoundSource = StarterShowcase.resolveSoundSource(short)
                    val resolvedSoundArtwork = StarterShowcase.resolveSoundArtwork(short)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .graphicsLayer { rotationZ = discRotation }
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(
                                2.dp,
                                if (resolvedSoundSource == PostItem.SOUND_SPOTIFY) {
                                    Color(0xFF1DB954)
                                } else {
                                    palette.overlayText.copy(alpha = 0.85f)
                                },
                                CircleShape
                            )
                            .clickable {
                                activeSoundTarget = OriginalSoundTarget(
                                    title = resolvedSoundTitle,
                                    authorHandle = resolvedSoundAuthor,
                                    coverImageKey = resolvedSoundArtwork,
                                    source = resolvedSoundSource,
                                    externalUrl = short.soundExternalUrl,
                                    previewUrl = short.soundPreviewUrl
                                )
                            }
                            .testTag("short_sound_disc_${short.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        PixgramMediaImage(
                            imageKey = resolvedSoundArtwork,
                            contentDescription = resolvedSoundTitle,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                // Bottom Left Creator Info & Caption
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 78.dp, bottom = 24.dp + bottomBarPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (short.isRepost) {
                        RepostAttributionBanner(
                            reposterHandle = short.authorHandle,
                            originalAuthorHandle = short.repostOfAuthorHandle.ifBlank { short.authorHandle },
                            mediaKindLabel = short.resolveRepostKindLabel()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCreatorClick(short) }
                                .testTag("short_creator_${short.id}")
                        ) {
                            PixgramMediaImage(
                                imageKey = short.authorAvatarKey,
                                contentDescription = short.authorHandle,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, palette.overlayText, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "@${short.authorHandle}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.overlayText
                            )
                        }
                        if (short.authorId != currentUserId) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (short.isSubscribed) {
                                    palette.overlayText.copy(alpha = 0.22f)
                                } else {
                                    palette.overlayText
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onToggleSubscribe(short) }
                                    .testTag("short_follow_${short.id}")
                            ) {
                                Text(
                                    text = if (short.isSubscribed) {
                                        stringResource(R.string.subscribed_action)
                                    } else {
                                        stringResource(R.string.subscribe_action)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (short.isSubscribed) palette.overlayText else palette.ink,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (short.caption.isNotBlank()) {
                        Text(
                            text = short.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.overlayText,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = buildString {
                            append(short.timeLabel)
                            append(" • ")
                            append(short.resolvedDateLabel())
                            if (short.location.isNotBlank()) {
                                append(" • ")
                                append(short.location)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.overlayText.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("short_date_label_${short.id}")
                    )

                    val isExternalSource = short.externalSource in setOf(
                        PostItem.SOURCE_YOUTUBE,
                        PostItem.SOURCE_INSTAGRAM,
                        PostItem.SOURCE_TIKTOK,
                        PostItem.SOURCE_FACEBOOK
                    )
                    if (isExternalSource && short.externalUrl.isNotBlank()) {
                        val badgeColor = when (short.externalSource) {
                            PostItem.SOURCE_INSTAGRAM -> Color(0xFFE1306C)
                            PostItem.SOURCE_TIKTOK -> Color(0xFF111111)
                            PostItem.SOURCE_FACEBOOK -> Color(0xFF1877F2)
                            else -> Color(0xFFFF0000)
                        }
                        val badgeText = when (short.externalSource) {
                            PostItem.SOURCE_INSTAGRAM -> stringResource(R.string.open_in_instagram_action)
                            PostItem.SOURCE_TIKTOK -> stringResource(R.string.open_in_tiktok_action)
                            PostItem.SOURCE_FACEBOOK -> stringResource(R.string.open_in_facebook_action)
                            else -> stringResource(R.string.open_youtube_app_action)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeColor.copy(alpha = 0.90f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (!safeOpenExternalUrl(context, short.externalUrl)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.no_app_to_open_link),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .testTag("short_open_external_${short.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SmartDisplay,
                                    contentDescription = badgeText,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Original Sound & Use Sound Controls
                    val resolvedSoundTitle = StarterShowcase.resolveSoundTitle(short)
                    val resolvedSoundAuthor = StarterShowcase.resolveSoundAuthor(short)
                    val resolvedSoundSource = StarterShowcase.resolveSoundSource(short)
                    val resolvedSoundArtwork = StarterShowcase.resolveSoundArtwork(short)
                    val isSpotifyTrack = resolvedSoundSource == PostItem.SOUND_SPOTIFY
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.48f),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    activeSoundTarget = OriginalSoundTarget(
                                        title = resolvedSoundTitle,
                                        authorHandle = resolvedSoundAuthor,
                                        coverImageKey = resolvedSoundArtwork,
                                        source = resolvedSoundSource,
                                        externalUrl = short.soundExternalUrl,
                                        previewUrl = short.soundPreviewUrl
                                    )
                                }
                                .testTag("short_original_sound_${short.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = stringResource(R.string.original_sound_title),
                                    tint = if (isSpotifyTrack) Color(0xFF1DB954) else palette.overlayText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSpotifyTrack) "Spotify • $resolvedSoundTitle" else resolvedSoundTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.overlayText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.overlayText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onUseSound(
                                        SelectedAudioTrack(
                                            title = resolvedSoundTitle,
                                            authorHandle = resolvedSoundAuthor,
                                            source = resolvedSoundSource,
                                            externalUrl = short.soundExternalUrl,
                                            previewUrl = short.soundPreviewUrl,
                                            artworkUrl = resolvedSoundArtwork
                                        )
                                    )
                                }
                                .testTag("short_use_sound_${short.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.use_sound_action),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Overlay Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nav_shorts),
                style = MaterialTheme.typography.titleLarge,
                color = palette.overlayText
            )
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenSmartTv != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.54f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenSmartTv)
                            .testTag("shorts_smart_tv_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tv,
                                contentDescription = stringResource(R.string.pixgram_smart_tv_title),
                                tint = Color(0xFF90CAF9),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "TV",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.overlayText
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.54f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAnalytics)
                        .testTag("shorts_analytics_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = stringResource(R.string.shorts_analytics_title),
                            tint = Color(0xFF80D8FF),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.shorts_analytics_action),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.overlayText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenSocialImport)
                        .testTag("shorts_social_import_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.import_social_apps_title),
                            tint = Color(0xFFE1306C),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "IG/TT/FB",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.overlayText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenYouTubeImport)
                        .testTag("shorts_youtube_import_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SmartDisplay,
                            contentDescription = stringResource(R.string.import_youtube_title),
                            tint = Color(0xFFFF0000),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "YouTube",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.overlayText
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.48f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenAudioLibrary)
                        .testTag("shorts_audio_import_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = stringResource(R.string.import_spotify_music_title),
                            tint = Color(0xFF1DB954),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Spotify",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.overlayText
                        )
                    }
                }
            }
            IconButton(
                onClick = onCreateShort,
                modifier = Modifier.testTag("shorts_create_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.create_short_title),
                    tint = palette.overlayText
                )
            }
        }

        if (!feedErrorMessage.isNullOrBlank()) {
            ShortsErrorBannerCard(
                reason = resolvedErrorReason,
                rawErrorMessage = feedErrorMessage,
                isRefreshing = isRefreshing,
                onRetry = onRetryFeed,
                onDismiss = onDismissFeedError,
                onRequestSignIn = onRequestSignIn,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 14.dp, end = 14.dp)
            )
        }

        val soundRoute = activeSoundTarget
        if (soundRoute != null) {
            OriginalSoundScreen(
                soundTarget = soundRoute,
                allShorts = shorts,
                onUseSound = { track ->
                    activeSoundTarget = null
                    onUseSound(track)
                },
                onOpenAudioLibrary = {
                    activeSoundTarget = null
                    onOpenAudioLibrary()
                },
                onOpenCreatorProfile = { handle, avatarKey ->
                    activeSoundTarget = null
                    onOpenCreatorByHandle(handle, avatarKey)
                },
                onSelectShort = { chosenShort ->
                    activeSoundTarget = null
                    val targetIdx = shorts.indexOfFirst { it.id == chosenShort.id }
                    if (targetIdx >= 0) {
                        scope.launch { pagerState.scrollToPage(targetIdx) }
                    }
                },
                onBack = { activeSoundTarget = null }
            )
        }

        val currentShareTarget = shareTargetShort
        if (currentShareTarget != null) {
            SharePostOptionsBottomSheet(
                post = currentShareTarget,
                onShareToStory = { onShareToStory(currentShareTarget) },
                onShareExternal = { onSharePost(currentShareTarget) },
                onRemixShort = { onRemixShort(currentShareTarget) },
                onRepost = if (onRepostPost != null || onRequestSignIn != null) {
                    {
                        if (onRepostPost != null) {
                            repostTargetShort = currentShareTarget
                        } else {
                            onRequestSignIn?.invoke()
                        }
                    }
                } else null,
                onDismiss = { shareTargetShort = null }
            )
        }

        val currentRepostTarget = repostTargetShort
        if (currentRepostTarget != null && onRepostPost != null) {
            RepostPostBottomSheet(
                post = currentRepostTarget,
                onConfirmRepost = { note -> onRepostPost(currentRepostTarget, note) },
                onDismiss = { repostTargetShort = null }
            )
        }
    }
}

@Composable
private fun ShortsErrorBannerCard(
    reason: ShortsErrorReason,
    rawErrorMessage: String,
    isRefreshing: Boolean,
    onRetry: () -> Unit,
    onDismiss: (() -> Unit)?,
    onRequestSignIn: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val reasonIcon = when (reason) {
        ShortsErrorReason.NO_INTERNET -> Icons.Outlined.WifiOff
        ShortsErrorReason.SERVER_ERROR -> Icons.Outlined.CloudOff
        ShortsErrorReason.TRY_AGAIN -> Icons.Outlined.ErrorOutline
    }
    val reasonLabel = when (reason) {
        ShortsErrorReason.NO_INTERNET -> stringResource(R.string.shorts_error_no_internet)
        ShortsErrorReason.SERVER_ERROR -> stringResource(R.string.shorts_error_server)
        ShortsErrorReason.TRY_AGAIN -> stringResource(R.string.try_again_action)
    }
    val showSignInAction = onRequestSignIn != null &&
        rawErrorMessage.contains("sign in", ignoreCase = true)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF1A1B20).copy(alpha = 0.94f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("shorts_error_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = reasonIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.shorts_error_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = reasonLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.testTag("shorts_error_reason_text")
                    )
                }
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shorts_dismiss_error_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSignInAction) {
                    OutlinedButton(
                        onClick = { onRequestSignIn?.invoke() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("shorts_sign_in_button")
                    ) {
                        Text(stringResource(R.string.sign_in_page_action))
                    }
                }
                Button(
                    onClick = onRetry,
                    enabled = !isRefreshing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF141519)
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("shorts_retry_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF141519)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.shorts_retry_uppercase),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
