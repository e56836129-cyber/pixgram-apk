package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import kotlinx.coroutines.delay

@Composable
fun PhotoViewerDialog(
    post: FeedPost,
    initialSlideIndex: Int = 0,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        PhotoViewerOverlay(
            post = post,
            initialSlideIndex = initialSlideIndex,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun PhotoViewerOverlay(
    post: FeedPost,
    initialSlideIndex: Int = 0,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val slides = remember(post.id, post.mediaItems, post.imageKey, post.videoUrl) {
        post.effectiveMediaSlides
    }
    val safeStart = initialSlideIndex.coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { slides.size.coerceAtLeast(1) })
    var isSlideshowPlaying by remember(post.id) { mutableStateOf(false) }

    LaunchedEffect(isSlideshowPlaying, slides.size, pagerState.currentPage) {
        if (isSlideshowPlaying && slides.size > 1) {
            delay(3500L)
            val next = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(next)
        } else if (isSlideshowPlaying && slides.size <= 1) {
            isSlideshowPlaying = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("photo_viewer_pager_${post.id}")
        ) { pageIndex ->
            val slide = slides.getOrNull(pageIndex)
            val slideVideoUrl = slide?.videoUrl?.ifBlank {
                if (pageIndex == 0) post.videoUrl else ""
            }.orEmpty()
            if (slide != null && slideVideoUrl.isNotBlank()) {
                PixgramVideoPlayer(
                    videoUriString = slideVideoUrl,
                    posterImageKey = slide.mediaKey.ifBlank { post.imageKey },
                    contentDescription = post.caption.ifBlank { "Slide ${pageIndex + 1}" },
                    isActive = pageIndex == pagerState.currentPage,
                    externalFallbackUrl = post.externalUrl,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
                var offset by remember(pageIndex) { mutableStateOf(Offset.Zero) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pageIndex) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.25f
                                    }
                                }
                            )
                        }
                        .then(
                            if (scale > 1.05f) {
                                Modifier.pointerInput(pageIndex, scale) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                        scale = nextScale
                                        if (nextScale <= 1.05f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            offset = Offset(
                                                x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                                y = (offset.y + pan.y).coerceIn(-600f, 600f)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PixgramMediaImage(
                        imageKey = slide?.mediaKey?.ifBlank { post.imageKey } ?: post.imageKey,
                        contentDescription = post.caption.ifBlank { "Photo by ${post.authorHandle}" },
                        contentScale = ContentScale.Fit,
                        showLoadingIndicator = true,
                        allowRetryOnError = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
            }
        }

        // Top Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_photo_viewer")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "@${post.authorHandle}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleText = if (slides.size > 1) {
                    "${pagerState.currentPage + 1} / ${slides.size} • ${post.resolvedDateLabel()}"
                } else {
                    post.resolvedDateLabel()
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("photo_viewer_date_label")
                )
            }
            if (slides.size > 1) {
                FilledTonalIconButton(
                    onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("photo_slideshow_toggle")
                ) {
                    Icon(
                        imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isSlideshowPlaying) {
                            stringResource(R.string.cd_pause_slideshow)
                        } else {
                            stringResource(R.string.cd_play_slideshow)
                        }
                    )
                }
            }
        }

        if (post.caption.isNotBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                }
            }
        }
    }
}
