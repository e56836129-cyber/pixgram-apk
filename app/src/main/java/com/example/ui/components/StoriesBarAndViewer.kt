package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Repeat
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.model.PostItem
import com.example.data.model.StoryCircle
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.computePollPercentages
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StoriesTray(
    userHandle: String,
    userAvatarKey: String,
    stories: List<StoryCircle>,
    onAddStoryClick: () -> Unit,
    onStoryClick: (StoryCircle) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.canvas),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "your_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable(onClick = onAddStoryClick)
                    .testTag("add_story_button")
            ) {
                Box(modifier = Modifier.size(68.dp)) {
                    PixgramMediaImage(
                        imageKey = userAvatarKey.ifEmpty { StarterShowcase.ASSET_COFFEE },
                        contentDescription = stringResource(R.string.your_story),
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.Center)
                            .clip(CircleShape)
                            .border(1.dp, palette.hairline, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(palette.actionBlue)
                            .border(2.dp, palette.canvas, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.create_story_title),
                            tint = palette.overlayText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = userHandle.ifBlank { stringResource(R.string.your_story) },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        items(stories.distinctBy { it.id }, key = { it.id }) { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onStoryClick(story) }
                    .testTag("story_circle_${story.authorHandle}")
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .then(
                            if (story.isViewed) {
                                Modifier.border(1.5.dp, palette.hairline, CircleShape)
                            } else {
                                Modifier.border(2.25.dp, palette.storyRingBrush, CircleShape)
                            }
                        )
                        .padding(3.5.dp)
                ) {
                    PixgramMediaImage(
                        imageKey = story.authorAvatarKey,
                        contentDescription = "${story.authorHandle} story",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = story.authorHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun StoryViewerOverlay(
    stories: List<StoryCircle>,
    initialStoryId: String,
    onStoryViewed: (String) -> Unit,
    onDismiss: () -> Unit,
    allHighlights: List<StoryHighlight> = emptyList(),
    onAddSlideToHighlight: ((
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slide: StorySlide,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    currentUserId: String = "",
    pollVotesByStoryId: Map<String, String> = emptyMap(),
    pollCountAdjustments: Map<String, Pair<Long, Long>> = emptyMap(),
    onVotePoll: ((storySlide: StorySlide, option: String) -> Unit)? = null,
    questionAnswersByStoryId: Map<String, List<StoryQuestionAnswerItem>> = emptyMap(),
    onSubmitQuestionAnswer: ((storySlide: StorySlide, answerText: String, onDone: (Boolean) -> Unit) -> Unit)? = null,
    onLoadStoryDetails: ((storySlide: StorySlide) -> Unit)? = null,
    onShareSlideToStory: ((StorySlide) -> Unit)? = null,
    onRepostSlide: ((slide: StorySlide, authorHandle: String, extraCaption: String) -> Unit)? = null,
    onSaveHighlightSlides: ((
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()
    val startIndex = remember(initialStoryId, stories) {
        stories.indexOfFirst { it.id == initialStoryId }.coerceAtLeast(0)
    }
    var storyIndex by remember { mutableIntStateOf(startIndex) }
    var slideIndex by remember { mutableIntStateOf(0) }
    var isHighlightSheetOpen by remember { mutableStateOf(false) }
    var isQuestionDialogOpen by remember { mutableStateOf(false) }
    var isRepostSheetOpen by remember { mutableStateOf(false) }
    var questionDraftText by remember { mutableStateOf("") }
    var isSubmittingQuestion by remember { mutableStateOf(false) }
    var isMusicMuted by remember { mutableStateOf(false) }
    var isMusicPlaying by remember { mutableStateOf(false) }
    val musicPlayer = remember { SoundPreviewPlayer() }

    val isPaused = isHighlightSheetOpen || isQuestionDialogOpen || isRepostSheetOpen
    val currentStory = stories.getOrNull(storyIndex)
    val slides = currentStory?.slides.orEmpty()
    val currentSlide = slides.getOrNull(slideIndex)

    DisposableEffect(Unit) {
        onDispose {
            musicPlayer.stop()
        }
    }

    LaunchedEffect(currentStory, currentSlide) {
        if (currentStory == null || currentSlide == null) {
            onDismiss()
        }
    }

    if (currentStory == null || currentSlide == null) {
        return
    }

    LaunchedEffect(currentSlide.id) {
        onLoadStoryDetails?.invoke(currentSlide)
    }

    LaunchedEffect(currentSlide.id, currentSlide.musicTitle, currentSlide.musicPreviewUrl, isPaused, isMusicMuted) {
        if (currentSlide.hasMusicSticker && !isPaused && !isMusicMuted) {
            isMusicPlaying = true
            musicPlayer.start(
                scope = coroutineScope,
                seedKey = "${currentSlide.musicTitle}_${currentSlide.musicArtist}",
                audioUrl = currentSlide.musicPreviewUrl,
                context = context,
                onFinished = { isMusicPlaying = false }
            )
        } else {
            musicPlayer.stop()
            isMusicPlaying = false
        }
    }

    val isExternalVideo = remember(currentSlide.videoUrl, currentSlide.externalSource) {
        currentSlide.externalSource in setOf(
            PostItem.SOURCE_YOUTUBE,
            PostItem.SOURCE_INSTAGRAM,
            PostItem.SOURCE_TIKTOK,
            PostItem.SOURCE_FACEBOOK
        ) || isExternalSocialPageUrl(currentSlide.videoUrl)
    }
    val hasPlayableDirectVideo = remember(currentSlide.isVideo, currentSlide.videoUrl, isExternalVideo) {
        currentSlide.isVideo &&
            currentSlide.videoUrl.isNotBlank() &&
            !isExternalVideo &&
            isDirectPlayableVideoUri(currentSlide.videoUrl)
    }
    val slideDurationMs = if (currentSlide.isVideo) 12_000 else 5_500
    val progress = remember(storyIndex, slideIndex) { Animatable(0f) }

    LaunchedEffect(storyIndex, slideIndex) {
        onStoryViewed(currentStory.id)
        progress.snapTo(0f)
    }

    LaunchedEffect(storyIndex, slideIndex, isPaused) {
        if (isPaused) return@LaunchedEffect
        val remainingFraction = (1f - progress.value).coerceIn(0f, 1f)
        val remainingMs = (slideDurationMs * remainingFraction).toInt().coerceAtLeast(350)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
        )
        if (!isPaused) {
            if (slideIndex + 1 < slides.size) {
                slideIndex += 1
            } else if (storyIndex + 1 < stories.size) {
                storyIndex += 1
                slideIndex = 0
            } else {
                onDismiss()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.ink)
            .safeDrawingPadding()
            .pointerInput(storyIndex, slideIndex, isPaused) {
                detectTapGestures { offset ->
                    if (isPaused) return@detectTapGestures
                    val isLeftTap = offset.x < size.width * 0.35f
                    if (isLeftTap) {
                        if (slideIndex > 0) {
                            slideIndex -= 1
                        } else if (storyIndex > 0) {
                            storyIndex -= 1
                            slideIndex = 0
                        }
                    } else {
                        if (slideIndex + 1 < slides.size) {
                            slideIndex += 1
                        } else if (storyIndex + 1 < stories.size) {
                            storyIndex += 1
                            slideIndex = 0
                        } else {
                            onDismiss()
                        }
                    }
                }
            }
    ) {
        if (hasPlayableDirectVideo) {
            PixgramVideoPlayer(
                videoUriString = currentSlide.videoUrl,
                posterImageKey = currentSlide.imageKey,
                contentDescription = currentSlide.caption.ifBlank { "${currentStory.authorHandle} story video" },
                isActive = !isPaused,
                externalFallbackUrl = currentSlide.externalUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
        } else {
            PixgramMediaImage(
                imageKey = currentSlide.imageKey,
                contentDescription = currentSlide.caption.ifBlank { "${currentStory.authorHandle} story" },
                contentScale = ContentScale.Crop,
                showLoadingIndicator = true,
                allowRetryOnError = true,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
            val externalTargetUrl = currentSlide.externalUrl.ifBlank { currentSlide.videoUrl }
            if (isExternalVideo && externalTargetUrl.isNotBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.58f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(62.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (!safeOpenExternalUrl(context, externalTargetUrl)) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.no_app_to_open_link),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        .testTag("story_external_play_button")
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.overlayScrim.copy(alpha = 0.45f))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                slides.forEachIndexed { idx, _ ->
                    val fraction = when {
                        idx < slideIndex -> 1f
                        idx == slideIndex -> progress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.overlayText.copy(alpha = 0.35f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(palette.overlayText)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixgramMediaImage(
                    imageKey = currentStory.authorAvatarKey,
                    contentDescription = currentStory.authorHandle,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = currentStory.authorHandle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.overlayText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentSlide.isVideo) {
                            Surface(
                                color = palette.overlayText.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.overlayText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${currentSlide.timeLabel} • ${currentSlide.resolvedDateLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.overlayText.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("story_viewer_date_label")
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_story_viewer")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.overlayText
                    )
                }
            }

            if (currentSlide.hasMusicSticker) {
                Spacer(modifier = Modifier.height(8.dp))
                StoryMusicStickerPill(
                    musicTitle = currentSlide.musicTitle,
                    musicArtist = currentSlide.musicArtist,
                    musicSource = currentSlide.musicSource,
                    artworkKey = currentSlide.musicArtworkKey,
                    isPlaying = isMusicPlaying,
                    isMuted = isMusicMuted,
                    onToggleMute = { isMusicMuted = !isMusicMuted },
                    onOpenExternal = if (currentSlide.musicExternalUrl.isNotBlank()) {
                        {
                            if (!safeOpenExternalUrl(context, currentSlide.musicExternalUrl)) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.no_app_to_open_link),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } else null,
                    modifier = Modifier.testTag("story_viewer_music_sticker")
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (currentSlide.gifStickerKey.isNotBlank()) {
                StoryGifStickerBadge(
                    gifKey = currentSlide.gifStickerKey,
                    gifLabel = currentSlide.gifStickerLabel,
                    modifier = Modifier.testTag("story_viewer_gif_sticker")
                )
            }

            if (currentSlide.locationSticker.isNotBlank() ||
                currentSlide.mentionSticker.isNotBlank() ||
                currentSlide.moodSticker.isNotBlank()
            ) {
                StoryExtraTagsRow(
                    locationSticker = currentSlide.locationSticker,
                    mentionSticker = currentSlide.mentionSticker,
                    moodSticker = currentSlide.moodSticker,
                    modifier = Modifier.testTag("story_viewer_extra_stickers")
                )
            }

            if (currentSlide.hasPollSticker) {
                val adj = pollCountAdjustments[currentSlide.id] ?: (0L to 0L)
                val totalVotesA = (currentSlide.pollVotesA + adj.first).coerceAtLeast(0L)
                val totalVotesB = (currentSlide.pollVotesB + adj.second).coerceAtLeast(0L)
                StoryPollStickerCard(
                    question = currentSlide.pollQuestion,
                    optionA = currentSlide.pollOptionA,
                    optionB = currentSlide.pollOptionB,
                    votesA = totalVotesA,
                    votesB = totalVotesB,
                    selectedOption = pollVotesByStoryId[currentSlide.id],
                    onVote = { option ->
                        if (onVotePoll != null) {
                            onVotePoll(currentSlide, option)
                        } else {
                            onRequestSignIn?.invoke()
                        }
                    },
                    modifier = Modifier.testTag("story_viewer_poll_sticker")
                )
            }

            if (currentSlide.hasQuestionSticker) {
                val replies = questionAnswersByStoryId[currentSlide.id].orEmpty()
                val isOwnerSlide = currentUserId.isNotBlank() && currentSlide.authorId == currentUserId
                StoryQuestionStickerCard(
                    prompt = currentSlide.questionPrompt,
                    replyCount = replies.size,
                    isOwner = isOwnerSlide,
                    onClick = { isQuestionDialogOpen = true },
                    modifier = Modifier.testTag("story_viewer_question_sticker")
                )
            }

            if (currentSlide.hasLinkSticker) {
                StoryLinkStickerPill(
                    linkUrl = currentSlide.linkUrl,
                    linkLabel = currentSlide.linkLabel,
                    onClick = {
                        if (!safeOpenExternalUrl(context, currentSlide.linkUrl)) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.no_app_to_open_link),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.testTag("story_viewer_link_sticker")
                )
            }

            if (currentSlide.caption.isNotBlank()) {
                Surface(
                    color = palette.overlayScrim,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = currentSlide.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.overlayText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (onAddSlideToHighlight != null ||
                onRequestSignIn != null ||
                onShareSlideToStory != null ||
                (isExternalVideo && currentSlide.externalUrl.isNotBlank())
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isExternalVideo && currentSlide.externalUrl.isNotBlank()) {
                        Surface(
                            color = palette.overlayScrim,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    if (!safeOpenExternalUrl(context, currentSlide.externalUrl)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.no_app_to_open_link),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .testTag("story_open_external_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = stringResource(R.string.open_external_video_action),
                                    tint = palette.overlayText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.open_external_video_action),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.overlayText
                                )
                            }
                        }
                    }

                    if (onRepostSlide != null || onRequestSignIn != null) {
                        Surface(
                            color = palette.overlayScrim,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, palette.overlayText.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .clickable {
                                    if (onRepostSlide != null) {
                                        isRepostSheetOpen = true
                                    } else {
                                        onRequestSignIn?.invoke()
                                    }
                                }
                                .testTag("story_repost_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Repeat,
                                    contentDescription = stringResource(R.string.repost_story_action),
                                    tint = palette.overlayText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.repost_action),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.overlayText
                                )
                            }
                        }
                    }

                    if (onShareSlideToStory != null) {
                        Surface(
                            color = palette.overlayScrim,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, palette.overlayText.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .clickable { onShareSlideToStory(currentSlide) }
                                .testTag("story_reshare_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddCircleOutline,
                                    contentDescription = stringResource(R.string.archive_share_to_story),
                                    tint = palette.overlayText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.archive_share_to_story),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.overlayText
                                )
                            }
                        }
                    }

                    if (onAddSlideToHighlight != null || onRequestSignIn != null) {
                        Surface(
                            color = palette.overlayScrim,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, palette.overlayText.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .clickable {
                                    if (onAddSlideToHighlight != null) {
                                        isHighlightSheetOpen = true
                                    } else {
                                        onRequestSignIn?.invoke()
                                    }
                                }
                                .testTag("story_add_highlight_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                                    contentDescription = stringResource(R.string.add_to_highlights_action),
                                    tint = palette.overlayText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.add_to_highlights_action),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.overlayText
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isQuestionDialogOpen && currentSlide.hasQuestionSticker) {
            val answers = questionAnswersByStoryId[currentSlide.id].orEmpty()
            AlertDialog(
                onDismissRequest = { if (!isSubmittingQuestion) isQuestionDialogOpen = false },
                containerColor = palette.canvas,
                title = {
                    Text(
                        text = currentSlide.questionPrompt,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (onSubmitQuestionAnswer != null || onRequestSignIn != null) {
                            OutlinedTextField(
                                value = questionDraftText,
                                onValueChange = { questionDraftText = it.take(200) },
                                placeholder = { Text(stringResource(R.string.sticker_question_reply_hint)) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("story_question_reply_input")
                            )
                        }
                        if (answers.isNotEmpty()) {
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                answers.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                            Text(
                                                text = "@${item.responderHandle}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.actionBlue
                                            )
                                            Text(
                                                text = item.answerText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.ink
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.sticker_question_no_replies),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (onSubmitQuestionAnswer == null) {
                                isQuestionDialogOpen = false
                                onRequestSignIn?.invoke()
                                return@Button
                            }
                            if (questionDraftText.isNotBlank()) {
                                isSubmittingQuestion = true
                                onSubmitQuestionAnswer(currentSlide, questionDraftText) { ok ->
                                    isSubmittingQuestion = false
                                    if (ok) {
                                        questionDraftText = ""
                                    }
                                }
                            }
                        },
                        enabled = !isSubmittingQuestion && (questionDraftText.isNotBlank() || onSubmitQuestionAnswer == null),
                        modifier = Modifier.testTag("story_question_reply_submit")
                    ) {
                        Text(stringResource(R.string.sticker_question_send_reply))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { if (!isSubmittingQuestion) isQuestionDialogOpen = false },
                        modifier = Modifier.testTag("story_question_reply_close")
                    ) {
                        Text(stringResource(R.string.cd_close), color = palette.mutedInk)
                    }
                }
            )
        }

        var showFullCreateHighlight by remember { mutableStateOf(false) }

        if (isHighlightSheetOpen && onAddSlideToHighlight != null) {
            AddToHighlightSheet(
                slide = currentSlide,
                existingHighlights = allHighlights,
                availableStories = slides,
                onSaveSlidesHighlight = onSaveHighlightSlides,
                onSaveHighlight = onAddSlideToHighlight,
                onOpenCreateFlow = if (onSaveHighlightSlides != null) {
                    {
                        isHighlightSheetOpen = false
                        showFullCreateHighlight = true
                    }
                } else null,
                onDismiss = { isHighlightSheetOpen = false }
            )
        }

        if (showFullCreateHighlight && onSaveHighlightSlides != null) {
            CreateHighlightOverlay(
                availableStories = slides,
                initialSelectedIds = setOf(currentSlide.id),
                defaultCoverKey = currentSlide.imageKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                onSaveHighlightSlides = onSaveHighlightSlides,
                onDismiss = { showFullCreateHighlight = false }
            )
        }

        if (isRepostSheetOpen && onRepostSlide != null) {
            RepostStoryBottomSheet(
                slide = currentSlide,
                authorHandle = currentStory.authorHandle,
                onConfirmRepost = { note ->
                    onRepostSlide(currentSlide, currentStory.authorHandle, note)
                },
                onDismiss = { isRepostSheetOpen = false }
            )
        }
    }
}

@Composable
fun StoryMusicStickerPill(
    musicTitle: String,
    musicArtist: String,
    musicSource: String,
    artworkKey: String = "",
    isPlaying: Boolean = true,
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    onOpenExternal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val isSpotify = musicSource == PostItem.SOUND_SPOTIFY
    val pulseTransition = rememberInfiniteTransition(label = "music_pulse")
    val eqScale by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "music_eq"
    )
    Surface(
        color = palette.overlayScrim.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .then(if (onToggleMute != null) Modifier.clickable(onClick = onToggleMute) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (artworkKey.isNotBlank()) {
                PixgramMediaImage(
                    imageKey = artworkKey,
                    contentDescription = musicTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = if (isSpotify) Color(0xFF1DB954) else palette.actionBlue,
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = musicTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    if (isSpotify) append("Spotify • ")
                    append(musicArtist.ifBlank { "Music" })
                    if (isMuted) append(" • Muted")
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSpotify) Color(0xFF1DB954) else Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (isMuted) Icons.Filled.VolumeOff else if (isPlaying) Icons.Filled.GraphicEq else Icons.Filled.VolumeUp,
                contentDescription = if (isMuted) stringResource(R.string.story_music_muted) else stringResource(R.string.story_music_preview),
                tint = if (isMuted) Color.White.copy(alpha = 0.7f) else Color.White,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer(
                        scaleX = if (isPlaying && !isMuted) eqScale else 1f,
                        scaleY = if (isPlaying && !isMuted) eqScale else 1f
                    )
            )
            if (onOpenExternal != null) {
                IconButton(
                    onClick = onOpenExternal,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = stringResource(R.string.open_in_spotify_action),
                        tint = Color(0xFF1DB954),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StoryGifStickerBadge(
    gifKey: String,
    gifLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val preset = remember(gifKey) {
        StarterShowcase.gifStickerPresets.firstOrNull { it.key == gifKey }
    }
    val pulseTransition = rememberInfiniteTransition(label = "gif_pulse")
    val bounceScale by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "gif_bounce"
    )
    Surface(
        color = if (preset != null) Color(preset.accentHex).copy(alpha = 0.92f) else palette.overlayScrim.copy(alpha = 0.9f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .graphicsLayer(scaleX = bounceScale, scaleY = bounceScale)
            .border(1.25.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (preset == null) {
                PixgramMediaImage(
                    imageKey = gifKey,
                    contentDescription = gifLabel.ifBlank { "GIF sticker" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Text(
                    text = preset.glyph,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Column {
                Text(
                    text = "GIF",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = gifLabel.ifBlank { preset?.label ?: "Animated Sticker" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun StoryPollStickerCard(
    question: String,
    optionA: String,
    optionB: String,
    votesA: Long,
    votesB: Long,
    selectedOption: String?,
    onVote: (String) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    val palette = PixgramTheme.palette
    val hasVoted = selectedOption == "A" || selectedOption == "B" || (votesA + votesB) > 0L
    val (pctA, pctB) = computePollPercentages(votesA, votesB)
    Surface(
        color = palette.canvas.copy(alpha = 0.95f),
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth(0.9f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Poll,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = question,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    maxLines = 2
                )
            }
            listOf(Triple("A", optionA, pctA), Triple("B", optionB, pctB)).forEach { (key, label, pct) ->
                val isSelected = selectedOption == key
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) palette.actionBlue.copy(alpha = 0.16f) else palette.surfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) palette.actionBlue else palette.hairline,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .then(if (interactive) Modifier.clickable { onVote(key) } else Modifier)
                        .testTag("poll_option_${key}_button")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (hasVoted) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .fillMaxWidth(pct / 100f)
                                    .background(
                                        if (isSelected) palette.actionBlue.copy(alpha = 0.22f)
                                        else palette.mutedInk.copy(alpha = 0.12f)
                                    )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasVoted) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) palette.actionBlue else palette.ink
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoryQuestionStickerCard(
    prompt: String,
    replyCount: Int,
    isOwner: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    Surface(
        color = palette.canvas.copy(alpha = 0.95f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth(0.88f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QuestionAnswer,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
            }
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isOwner || replyCount > 0) {
                        stringResource(R.string.sticker_question_view_replies, replyCount)
                    } else {
                        stringResource(R.string.sticker_question_tap_to_reply)
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.actionBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun StoryLinkStickerPill(
    linkUrl: String,
    linkLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val hostText = remember(linkUrl, linkLabel) {
        linkLabel.ifBlank {
            linkUrl.removePrefix("https://").substringBefore("/").ifBlank { "Open Link" }
        }
    }
    Surface(
        color = palette.canvas.copy(alpha = 0.95f),
        shape = RoundedCornerShape(50),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Link,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = hostText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.actionBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = stringResource(R.string.open_external_video_action),
                tint = palette.actionBlue,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryExtraTagsRow(
    locationSticker: String,
    mentionSticker: String,
    moodSticker: String,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (locationSticker.isNotBlank()) {
            Surface(color = palette.overlayScrim.copy(alpha = 0.85f), shape = RoundedCornerShape(50)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(locationSticker, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
        if (mentionSticker.isNotBlank()) {
            val formattedMention = if (mentionSticker.startsWith("@")) mentionSticker else "@$mentionSticker"
            Surface(color = palette.overlayScrim.copy(alpha = 0.85f), shape = RoundedCornerShape(50)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AlternateEmail,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(formattedMention, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
        if (moodSticker.isNotBlank()) {
            Surface(color = palette.overlayScrim.copy(alpha = 0.85f), shape = RoundedCornerShape(50)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mood,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(moodSticker, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToHighlightSheet(
    slide: StorySlide,
    existingHighlights: List<StoryHighlight>,
    initialHighlightId: String? = null,
    availableStories: List<StorySlide> = emptyList(),
    initialSelectedIds: Set<String> = emptySet(),
    onSaveSlidesHighlight: ((
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null,
    onSaveHighlight: (
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slide: StorySlide,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onOpenCreateFlow: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ownHighlights = remember(existingHighlights) {
        existingHighlights.filter { it.isOwnHighlight }
    }
    val selectablePool = remember(slide, availableStories) {
        (listOf(slide) + availableStories).distinctBy { it.id.ifBlank { it.imageKey + it.caption } }
    }
    var selectedSlideIds by remember(slide.id, initialSelectedIds, selectablePool) {
        mutableStateOf(
            if (initialSelectedIds.isNotEmpty()) {
                initialSelectedIds
            } else {
                setOf(slide.id)
            }
        )
    }
    val chosenSlides = remember(selectablePool, selectedSlideIds, slide) {
        selectablePool.filter { it.id in selectedSlideIds }.ifEmpty { listOf(slide) }
    }

    var selectedHighlightId by remember(initialHighlightId) { mutableStateOf(initialHighlightId) }
    var highlightTitle by remember(initialHighlightId) {
        mutableStateOf(
            ownHighlights.firstOrNull { it.id == initialHighlightId }?.title ?: "Highlights"
        )
    }
    var coverImageKey by remember(slide.id, initialHighlightId) {
        mutableStateOf(
            ownHighlights.firstOrNull { it.id == initialHighlightId }?.coverImageKey
                ?: chosenSlides.firstOrNull()?.imageKey?.ifBlank { StarterShowcase.ASSET_COFFEE }
                ?: StarterShowcase.ASSET_COFFEE
        )
    }
    var isEncodingCover by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val coverPresets = remember(chosenSlides) {
        buildList {
            chosenSlides.forEachIndexed { idx, s ->
                if (s.imageKey.isNotBlank()) {
                    add(s.imageKey to if (idx == 0) "Story frame" else "Story ${idx + 1}")
                }
            }
            add(StarterShowcase.ASSET_COFFEE to "Cafe")
            add(StarterShowcase.ASSET_COAST to "Coast")
            add(StarterShowcase.ASSET_ARCHITECTURE to "Studio")
            add(StarterShowcase.ASSET_NEON to "Night")
        }.distinctBy { it.first }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isEncodingCover = true
                val encoded = try {
                    withContext(Dispatchers.IO) {
                        encodePickedPhotoForFirestore(context, uri, maxSide = 480, quality = 75)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                } finally {
                    isEncodingCover = false
                }
                if (encoded != null) {
                    coverImageKey = encoded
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

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.add_to_highlights_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                if (onOpenCreateFlow != null) {
                    TextButton(
                        onClick = onOpenCreateFlow,
                        modifier = Modifier.testTag("highlight_open_full_flow_button")
                    ) {
                        Text(
                            text = stringResource(R.string.new_highlight_screen_title),
                            color = palette.actionBlue,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            // Highlight Cover Preview + Add Cover Image button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .border(2.dp, palette.storyRingBrush, CircleShape)
                        .padding(3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PixgramMediaImage(
                        imageKey = coverImageKey,
                        contentDescription = stringResource(R.string.highlight_cover_image_label),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                    if (isEncodingCover) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.ink
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.highlight_cover_image_label),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        enabled = !isEncodingCover && !isSaving,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("highlight_pick_cover_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhotoLibrary,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.add_cover_image_action),
                            color = palette.ink,
                            maxLines = 1
                        )
                    }
                }
            }

            // Quick cover presets
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(coverPresets, key = { it.first }) { (key, label) ->
                    val selected = coverImageKey == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { coverImageKey = key }
                            .testTag("highlight_cover_preset_$label")
                    ) {
                        PixgramMediaImage(
                            imageKey = key,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) palette.actionBlue else palette.hairline,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) palette.ink else palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (ownHighlights.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.choose_highlight_collection),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "new_highlight_chip") {
                        FilterChip(
                            selected = selectedHighlightId == null,
                            onClick = { selectedHighlightId = null },
                            label = { Text(stringResource(R.string.new_highlight_label)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("highlight_create_new_chip")
                        )
                    }
                    items(ownHighlights, key = { it.id }) { item ->
                        val chosen = selectedHighlightId == item.id
                        FilterChip(
                            selected = chosen,
                            onClick = {
                                selectedHighlightId = item.id
                                highlightTitle = item.title
                                coverImageKey = item.coverImageKey.ifBlank { coverImageKey }
                            },
                            label = { Text(item.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("highlight_existing_chip_${item.id}")
                        )
                    }
                }
            }

            if (selectablePool.size > 1) {
                Text(
                    text = stringResource(R.string.select_stories_for_highlight, chosenSlides.size),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectablePool, key = { it.id.ifBlank { it.imageKey + it.caption } }) { item ->
                        val checked = item.id in selectedSlideIds
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable {
                                    val next = if (checked && selectedSlideIds.size > 1) {
                                        selectedSlideIds - item.id
                                    } else {
                                        (selectedSlideIds + item.id).take(50).toSet()
                                    }
                                    selectedSlideIds = next
                                }
                                .testTag("highlight_select_story_${item.id}")
                        ) {
                            Box(modifier = Modifier.size(64.dp)) {
                                PixgramMediaImage(
                                    imageKey = item.imageKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                                    contentDescription = item.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (checked) 2.5.dp else 1.dp,
                                            color = if (checked) palette.actionBlue else palette.hairline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                )
                                Surface(
                                    color = if (checked) palette.actionBlue else palette.overlayScrim,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.timeLabel.ifBlank { "Story" },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (checked) palette.ink else palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (selectedHighlightId == null) {
                OutlinedTextField(
                    value = highlightTitle,
                    onValueChange = { highlightTitle = it },
                    label = { Text(stringResource(R.string.highlight_title_label)) },
                    placeholder = { Text(stringResource(R.string.highlight_title_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("highlight_title_input")
                )
            }

            Button(
                onClick = {
                    isSaving = true
                    val cleanTitle = highlightTitle.trim().ifBlank { "Highlights" }
                    val multiHandler = onSaveSlidesHighlight
                    if (multiHandler != null) {
                        multiHandler(
                            selectedHighlightId,
                            cleanTitle,
                            coverImageKey,
                            chosenSlides
                        ) { ok ->
                            isSaving = false
                            if (ok) onDismiss()
                        }
                    } else {
                        onSaveHighlight(
                            selectedHighlightId,
                            cleanTitle,
                            coverImageKey,
                            chosenSlides.firstOrNull() ?: slide
                        ) { ok ->
                            isSaving = false
                            if (ok) onDismiss()
                        }
                    }
                },
                enabled = !isSaving && !isEncodingCover && chosenSlides.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_highlight_confirm_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.canvas
                    )
                } else {
                    Text(
                        if (chosenSlides.size > 1) {
                            stringResource(R.string.save_selected_to_highlight, chosenSlides.size)
                        } else {
                            stringResource(R.string.save_highlight_action)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHighlightCoverSheet(
    highlight: StoryHighlight,
    onUpdateCover: (highlightId: String, newCoverImageKey: String, newTitle: String, onDone: (Boolean) -> Unit) -> Unit,
    onDeleteHighlight: ((highlightId: String, onDone: (Boolean) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(highlight.id) { mutableStateOf(highlight.title) }
    var coverKey by remember(highlight.id) { mutableStateOf(highlight.coverImageKey) }
    var isEncoding by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isEncoding = true
                val encoded = try {
                    withContext(Dispatchers.IO) {
                        encodePickedPhotoForFirestore(context, uri, maxSide = 480, quality = 75)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                } finally {
                    isEncoding = false
                }
                if (encoded != null) {
                    coverKey = encoded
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

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.edit_highlight_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .border(2.dp, palette.storyRingBrush, CircleShape)
                        .padding(3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PixgramMediaImage(
                        imageKey = coverKey,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                    if (isEncoding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.ink
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            coverPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    enabled = !isEncoding && !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("highlight_edit_pick_cover_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.add_cover_image_action),
                        color = palette.ink,
                        maxLines = 1
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(R.string.highlight_title_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("highlight_edit_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onDeleteHighlight != null) {
                    OutlinedButton(
                        onClick = {
                            isSaving = true
                            onDeleteHighlight(highlight.id) { ok ->
                                isSaving = false
                                if (ok) onDismiss()
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("highlight_edit_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.delete_highlight_action),
                            tint = palette.heartRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        isSaving = true
                        onUpdateCover(
                            highlight.id,
                            coverKey,
                            title.trim().ifBlank { "Highlights" }
                        ) { ok ->
                            isSaving = false
                            if (ok) onDismiss()
                        }
                    },
                    enabled = !isSaving && !isEncoding,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("highlight_edit_save_button")
                ) {
                    Text(stringResource(R.string.save_profile))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
