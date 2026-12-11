package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FeedPostCard(
    post: FeedPost,
    isOwnPost: Boolean,
    onDoubleTapLike: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onShareToStory: (() -> Unit)? = null,
    onRepost: ((extraCaption: String) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    onToggleBookmark: () -> Unit,
    onToggleWatchLater: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    onToggleSubscribe: () -> Unit,
    onCreatorClick: (() -> Unit)? = null,
    onDeletePost: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showShareOptions by remember { mutableStateOf(false) }
    var showRepostSheet by remember { mutableStateOf(false) }
    var photoViewerStartPage by remember(post.id) { mutableStateOf<Int?>(null) }

    photoViewerStartPage?.let { startIdx ->
        PhotoViewerDialog(
            post = post,
            initialSlideIndex = startIdx,
            onDismiss = { photoViewerStartPage = null }
        )
    }

    if (showShareOptions && onShareToStory != null) {
        SharePostOptionsBottomSheet(
            post = post,
            onShareToStory = onShareToStory,
            onShareExternal = onShare,
            onRepost = if (onRepost != null || onRequestSignIn != null) {
                {
                    if (onRepost != null) {
                        showRepostSheet = true
                    } else {
                        onRequestSignIn?.invoke()
                    }
                }
            } else null,
            onDismiss = { showShareOptions = false }
        )
    }

    if (showRepostSheet && onRepost != null) {
        RepostPostBottomSheet(
            post = post,
            onConfirmRepost = onRepost,
            onDismiss = { showRepostSheet = false }
        )
    }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(700L)
            showDoubleTapHeart = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (post.isLiked) 1.0f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas)
    ) {
        if (post.isRepost) {
            RepostAttributionBanner(
                reposterHandle = post.authorHandle,
                originalAuthorHandle = post.repostOfAuthorHandle.ifBlank { post.authorHandle },
                mediaKindLabel = post.resolveRepostKindLabel(),
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("repost_banner_${post.id}")
            )
        }

        // Author Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onCreatorClick != null) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCreatorClick)
                                .testTag("post_author_${post.id}")
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(1.5.dp, palette.storyRingBrush, CircleShape)
                        .padding(2.5.dp)
                ) {
                    PixgramMediaImage(
                        imageKey = post.authorAvatarKey,
                        contentDescription = "${post.authorName} avatar",
                        modifier = Modifier
                            .size(33.dp)
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorHandle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (post.location.isNotBlank()) {
                        Text(
                            text = post.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!isOwnPost) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleSubscribe)
                        .testTag("follow_button_${post.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (post.isSubscribed) palette.surfaceElevated else palette.ink
                    ) {
                        Text(
                            text = if (post.isSubscribed) {
                                stringResource(R.string.following_action)
                            } else {
                                stringResource(R.string.follow_action)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (post.isSubscribed) palette.ink else palette.canvas,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            } else if (onDeletePost != null) {
                IconButton(
                    onClick = onDeletePost,
                    modifier = Modifier.testTag("delete_post_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_post),
                        tint = palette.mutedInk
                    )
                }
            }

            if (onToggleWatchLater != null || onToggleDownload != null || onShareToStory != null) {
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("post_more_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Post options",
                            tint = palette.ink
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = palette.canvas
                    ) {
                        if (onShareToStory != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.share_to_story_action),
                                        color = palette.ink
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AddCircleOutline,
                                        contentDescription = null,
                                        tint = palette.actionBlue
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onShareToStory()
                                },
                                modifier = Modifier.testTag("menu_share_to_story_${post.id}")
                            )
                        }
                        if (onToggleWatchLater != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (post.isWatchLater) {
                                            stringResource(R.string.remove_watch_later_action)
                                        } else {
                                            stringResource(R.string.watch_later_action)
                                        },
                                        color = palette.ink
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (post.isWatchLater) Icons.Filled.WatchLater else Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = if (post.isWatchLater) palette.actionBlue else palette.ink
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleWatchLater()
                                },
                                modifier = Modifier.testTag("menu_watch_later_${post.id}")
                            )
                        }
                        if (onToggleDownload != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (post.isDownloaded) {
                                            stringResource(R.string.downloaded_offline_action)
                                        } else {
                                            stringResource(R.string.download_offline_action)
                                        },
                                        color = palette.ink
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (post.isDownloaded) Icons.Filled.DownloadDone else Icons.Outlined.DownloadForOffline,
                                        contentDescription = null,
                                        tint = if (post.isDownloaded) palette.actionBlue else palette.ink
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleDownload()
                                },
                                modifier = Modifier.testTag("menu_download_${post.id}")
                            )
                        }
                    }
                }
            }
        }

        // Photo / Video / Short Frame with Double-Tap Heart Burst
            val isRemoteSocialUrl = post.externalSource in setOf(
                PostItem.SOURCE_YOUTUBE,
                PostItem.SOURCE_INSTAGRAM,
                PostItem.SOURCE_TIKTOK,
                PostItem.SOURCE_FACEBOOK
            )
            val carouselSlides = remember(post.id, post.mediaItems, post.imageKey, post.videoUrl) {
                post.effectiveMediaSlides
            }
            val totalCarouselCount = maxOf(post.mediaCount, carouselSlides.size)
            val isTappablePhotoPost = !isRemoteSocialUrl &&
                post.videoUrl.isBlank() &&
                !(post.isMultiItemPost && carouselSlides.size > 1)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (post.mediaType) {
                            PostItem.MEDIA_SHORT -> 0.85f
                            PostItem.MEDIA_VIDEO -> 1.35f
                            else -> 1.0f
                        }
                    )
                    .pointerInput(post.id, isTappablePhotoPost) {
                        detectTapGestures(
                            onDoubleTap = {
                                showDoubleTapHeart = true
                                onDoubleTapLike()
                            },
                            onTap = {
                                if (isTappablePhotoPost) {
                                    photoViewerStartPage = 0
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {

            if (post.isMultiItemPost && carouselSlides.size > 1 && !isRemoteSocialUrl) {
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { carouselSlides.size })
                val pagerScope = rememberCoroutineScope()

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .matchParentSize()
                        .testTag("post_carousel_pager_${post.id}")
                ) { pageIndex ->
                    val slide = carouselSlides.getOrNull(pageIndex) ?: return@HorizontalPager
                    val slideVideoUrl = slide.videoUrl.ifBlank {
                        if (pageIndex == 0) post.videoUrl else ""
                    }
                    if (slideVideoUrl.isNotBlank()) {
                        PixgramVideoPlayer(
                            videoUriString = slideVideoUrl,
                            posterImageKey = slide.mediaKey.ifBlank { post.imageKey },
                            contentDescription = "Slide ${pageIndex + 1} of ${carouselSlides.size}",
                            isActive = pageIndex == pagerState.currentPage,
                            externalFallbackUrl = post.externalUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PixgramMediaImage(
                            imageKey = slide.mediaKey.ifBlank { post.imageKey },
                            contentDescription = "Slide ${pageIndex + 1} of ${carouselSlides.size}",
                            showLoadingIndicator = true,
                            allowRetryOnError = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(post.id, pageIndex) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            showDoubleTapHeart = true
                                            onDoubleTapLike()
                                        },
                                        onTap = {
                                            photoViewerStartPage = pageIndex
                                        }
                                    )
                                },
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // Slide Counter Pill (e.g. "1 / 100")
                Surface(
                    color = palette.overlayScrim,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .testTag("post_carousel_counter_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Collections,
                            contentDescription = null,
                            tint = palette.overlayText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${pagerState.currentPage + 1} / $totalCarouselCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.overlayText
                        )
                    }
                }

                if (pagerState.currentPage > 0) {
                    Surface(
                        color = palette.overlayScrim,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                pagerScope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                }
                            }
                            .testTag("post_carousel_prev_${post.id}")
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

                if (pagerState.currentPage < carouselSlides.lastIndex) {
                    Surface(
                        color = palette.overlayScrim,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 8.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                pagerScope.launch {
                                    pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(carouselSlides.lastIndex))
                                }
                            }
                            .testTag("post_carousel_next_${post.id}")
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

                // Windowed dot indicator (keeps layout crisp even at 100 items)
                val maxDots = 7
                val windowStart = when {
                    carouselSlides.size <= maxDots -> 0
                    pagerState.currentPage <= maxDots / 2 -> 0
                    pagerState.currentPage >= carouselSlides.size - (maxDots / 2) -> carouselSlides.size - maxDots
                    else -> pagerState.currentPage - (maxDots / 2)
                }
                val windowEnd = minOf(carouselSlides.size, windowStart + maxDots)
                Surface(
                    color = palette.overlayScrim.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (dotIndex in windowStart until windowEnd) {
                            val isActive = dotIndex == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .size(if (isActive) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isActive) palette.overlayText else palette.overlayText.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                }
            } else if (post.videoUrl.isNotBlank() && !isRemoteSocialUrl) {
                PixgramVideoPlayer(
                    videoUriString = post.videoUrl,
                    posterImageKey = post.imageKey,
                    contentDescription = post.caption.ifBlank { "Video by ${post.authorHandle}" },
                    externalFallbackUrl = post.externalUrl,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                PixgramMediaImage(
                    imageKey = post.imageKey,
                    contentDescription = post.caption.ifBlank { "Post by ${post.authorHandle}" },
                    showLoadingIndicator = true,
                    allowRetryOnError = true,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop
                )
                if (post.isMultiItemPost) {
                    Surface(
                        color = palette.overlayScrim,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Collections,
                                contentDescription = null,
                                tint = palette.overlayText,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$totalCarouselCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.overlayText
                            )
                        }
                    }
                }
            }

            if (isRemoteSocialUrl) {
                val targetUrl = post.externalUrl.ifBlank { post.videoUrl }
                val badgeColor = when (post.externalSource) {
                    PostItem.SOURCE_YOUTUBE -> Color(0xFFFF0000)
                    PostItem.SOURCE_INSTAGRAM -> Color(0xFFE1306C)
                    PostItem.SOURCE_TIKTOK -> Color(0xFF111111)
                    PostItem.SOURCE_FACEBOOK -> Color(0xFF1877F2)
                    else -> palette.ink
                }
                val badgeLabel = when (post.externalSource) {
                    PostItem.SOURCE_YOUTUBE -> if (post.mediaType == PostItem.MEDIA_SHORT) "YT Short" else "Open in YouTube"
                    PostItem.SOURCE_INSTAGRAM -> if (post.mediaType == PostItem.MEDIA_SHORT) "IG Reel" else "Open in Instagram"
                    PostItem.SOURCE_TIKTOK -> "Open in TikTok"
                    PostItem.SOURCE_FACEBOOK -> if (post.mediaType == PostItem.MEDIA_SHORT) "FB Reel" else "Open in Facebook"
                    else -> "Open Link"
                }
                val openExternalAction = {
                    if (!safeOpenExternalUrl(context, targetUrl)) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.no_app_to_open_link),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                if (targetUrl.isNotBlank() &&
                    (post.mediaType == PostItem.MEDIA_VIDEO || post.mediaType == PostItem.MEDIA_SHORT || post.videoUrl.isNotBlank())
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clip(CircleShape)
                            .clickable(onClick = openExternalAction)
                            .testTag("open_external_play_${post.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = badgeLabel,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = badgeColor.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = openExternalAction)
                        .testTag("open_external_post_${post.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = badgeLabel,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            } else if (post.mediaType == PostItem.MEDIA_SHORT || post.mediaType == PostItem.MEDIA_VIDEO) {
                Surface(
                    color = palette.overlayScrim,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = palette.overlayText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (post.mediaType == PostItem.MEDIA_SHORT) "Short" else "Video",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.overlayText
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showDoubleTapHeart,
                enter = scaleIn(
                    initialScale = 0.4f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                ) + fadeIn(),
                exit = scaleOut(targetScale = 1.25f) + fadeOut()
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = palette.overlayText,
                    modifier = Modifier.size(92.dp)
                )
            }
        }

        // Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier
                    .scale(likeScale)
                    .testTag("like_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_like_post),
                    tint = if (post.isLiked) palette.heartRed else palette.ink,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onOpenComments,
                modifier = Modifier.testTag("comment_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = stringResource(R.string.cd_comment_post),
                    tint = palette.ink,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = {
                    if (onShareToStory != null) {
                        showShareOptions = true
                    } else {
                        onShare()
                    }
                },
                modifier = Modifier.testTag("share_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = stringResource(R.string.cd_share_post),
                    tint = palette.ink,
                    modifier = Modifier.size(23.dp)
                )
            }

            if (onRepost != null || onRequestSignIn != null) {
                IconButton(
                    onClick = {
                        if (onRepost != null) {
                            showRepostSheet = true
                        } else {
                            onRequestSignIn?.invoke()
                        }
                    },
                    modifier = Modifier.testTag("repost_button_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = stringResource(R.string.repost_action),
                        tint = if (post.isReposted) palette.actionBlue else palette.ink,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (post.repostsCount > 0L) {
                    Text(
                        text = formatCount(post.repostsCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (post.isReposted) palette.actionBlue else palette.mutedInk,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (onToggleWatchLater != null) {
                IconButton(
                    onClick = onToggleWatchLater,
                    modifier = Modifier.testTag("watch_later_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isWatchLater) Icons.Filled.WatchLater else Icons.Outlined.Schedule,
                        contentDescription = stringResource(R.string.watch_later_action),
                        tint = if (post.isWatchLater) palette.actionBlue else palette.ink,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            if (onToggleDownload != null) {
                IconButton(
                    onClick = onToggleDownload,
                    modifier = Modifier.testTag("download_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (post.isDownloaded) Icons.Filled.DownloadDone else Icons.Outlined.DownloadForOffline,
                        contentDescription = stringResource(R.string.download_offline_action),
                        tint = if (post.isDownloaded) palette.actionBlue else palette.ink,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.testTag("bookmark_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (post.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.cd_bookmark_post),
                    tint = palette.ink,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        // Likes, Caption & Metadata
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${formatCount(post.likesCount)} likes",
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink
            )

            if (post.caption.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(post.authorHandle)
                            append("  ")
                        }
                        append(post.caption)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.ink
                )
            }

            if (post.commentsCount > 0L) {
                Text(
                    text = "View all ${post.commentsCount} comments",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    modifier = Modifier
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 2.dp)
                )
            }

            Text(
                text = "${post.timeLabel} • ${post.resolvedDateLabel()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal),
                color = palette.mutedInk,
                modifier = Modifier.testTag("post_date_label_${post.id}")
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
    }
}

fun formatCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
