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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AccountBox
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.BookmarkItem
import com.example.data.model.FeedPost
import com.example.data.model.ImportedVideoItem
import com.example.data.model.PixgramDateUtils
import com.example.data.model.PostItem
import com.example.data.model.StoryCircle
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryItem
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.UserProfile
import com.example.data.social.SocialImportPlatform
import com.example.ui.components.AddToHighlightSheet
import com.example.ui.components.CreateHighlightOverlay
import com.example.ui.components.FeedPostCard
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.PickedVisualMediaResult
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.components.encodePickedPhotoForFirestore
import com.example.ui.components.processPickedVisualMedia
import com.example.ui.components.rememberSystemNotificationPermissionState
import com.example.ui.theme.PixgramTheme
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LibrarySection {
    WATCH_HISTORY,
    LIKED_POSTS,
    DOWNLOADS,
    YOUR_POSTS,
    WATCH_LATER,
    SAVED_BOOKMARKS,
    STORIES_ARCHIVE,
    PHOTOS_VIDEOS
}

@Composable
fun LibraryScreen(
    currentUserId: String,
    profile: UserProfile?,
    userPosts: List<FeedPost>,
    bookmarks: List<BookmarkItem>,
    watchLater: List<BookmarkItem>,
    downloads: List<BookmarkItem>,
    watchHistory: List<BookmarkItem>,
    allPosts: List<FeedPost>,
    likedPostIds: Set<String>,
    subscriptionsCount: Int,
    importedSoundsCount: Int = 0,
    importedVideos: List<ImportedVideoItem> = emptyList(),
    isIncognito: Boolean,
    isPrivateAccount: Boolean = false,
    onCreatePost: () -> Unit,
    onImportGooglePhoto: (String) -> Unit,
    onPickVisualMedia: (PickedVisualMediaResult) -> Unit = {},
    onOpenAudioLibrary: () -> Unit = {},
    onOpenShortsAnalytics: () -> Unit = {},
    onOpenYouTubeImport: () -> Unit = {},
    onOpenSocialImport: (SocialImportPlatform) -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfilePage: () -> Unit = {},
    pushNotificationsEnabled: Boolean = false,
    onOpenNotifications: (() -> Unit)? = null,
    onOpenMessages: (() -> Unit)? = null,
    onClearWatchHistory: () -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onShareToStory: ((FeedPost) -> Unit)? = null,
    onRepostPost: ((FeedPost, String) -> Unit)? = null,
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit,
    onToggleDownload: (FeedPost) -> Unit,
    onToggleSubscribe: (FeedPost) -> Unit,
    onRecordWatchHistory: (FeedPost) -> Unit,
    onDeletePost: (String) -> Unit,
    userOwnStories: List<StoryItem> = emptyList(),
    storyHighlights: List<StoryHighlight> = emptyList(),
    onOpenCreateStory: (() -> Unit)? = null,
    onSaveHighlight: ((
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slide: StorySlide,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null,
    onSaveHighlightSlides: ((
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null,
    onShareSlideToStory: ((StorySlide) -> Unit)? = null,
    onRepostStorySlide: ((StorySlide, String, String) -> Unit)? = null,
    pollVotesByStoryId: Map<String, String> = emptyMap(),
    pollCountAdjustments: Map<String, Pair<Long, Long>> = emptyMap(),
    onVotePoll: ((StorySlide, String) -> Unit)? = null,
    questionAnswersByStoryId: Map<String, List<StoryQuestionAnswerItem>> = emptyMap(),
    onSubmitQuestionAnswer: ((StorySlide, String, (Boolean) -> Unit) -> Unit)? = null,
    onLoadStoryDetails: ((StorySlide) -> Unit)? = null,
    initialSection: LibrarySection? = null,
    isSignedIn: Boolean = true,
    onRequestSignIn: (() -> Unit)? = null,
    onCreateAccount: (() -> Unit)? = null,
    onOpenSignInPage: (() -> Unit)? = null,
    navResetKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var inspectedPost by remember { mutableStateOf<FeedPost?>(null) }
    var mediaFilter by remember { mutableStateOf(HomeMediaFilter.ALL) }

    LaunchedEffect(navResetKey) {
        if (navResetKey > 0) {
            activeSection = null
            inspectedPost = null
        }
    }

    val googlePhotosPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val encoded = try {
                    withContext(Dispatchers.IO) {
                        encodePickedPhotoForFirestore(context, uri)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (encoded != null) {
                    onImportGooglePhoto(encoded)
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

    val visualMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val picked = try {
                    withContext(Dispatchers.IO) {
                        processPickedVisualMedia(context, uri)
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (picked != null) {
                    onPickVisualMedia(picked)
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

    val likedPosts = remember(allPosts, likedPostIds) {
        allPosts.filter { likedPostIds.contains(it.id) }
    }

    val watchLaterIds = remember(watchLater) { watchLater.map { it.postId }.toSet() }
    val downloadIds = remember(downloads) { downloads.map { it.postId }.toSet() }
    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.postId }.toSet() }

    val watchHistoryPosts = remember(watchHistory, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds) {
        resolveCollectionToFeedPosts(watchHistory, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds, "Watched")
    }
    val downloadsPosts = remember(downloads, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds) {
        resolveCollectionToFeedPosts(downloads, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds, "Offline")
    }
    val watchLaterPosts = remember(watchLater, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds) {
        resolveCollectionToFeedPosts(watchLater, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds, "Watch later")
    }
    val savedBookmarksPosts = remember(bookmarks, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds) {
        resolveCollectionToFeedPosts(bookmarks, allPosts, likedPostIds, bookmarkIds, watchLaterIds, downloadIds, "Saved")
    }

    val liveInspected = inspectedPost?.let { target ->
        allPosts.find { it.id == target.id }
            ?: downloadsPosts.find { it.id == target.id }
            ?: watchLaterPosts.find { it.id == target.id }
            ?: watchHistoryPosts.find { it.id == target.id }
            ?: savedBookmarksPosts.find { it.id == target.id }
    }

    if (liveInspected != null) {
        BackHandler { inspectedPost = null }
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.canvas)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { inspectedPost = null },
                    modifier = Modifier.testTag("close_post_detail")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
                Text(
                    text = "@${liveInspected.authorHandle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp + LocalPixgramBottomBarPadding.current)
            ) {
                item {
                    FeedPostCard(
                        post = liveInspected,
                        isOwnPost = liveInspected.authorId == currentUserId,
                        onDoubleTapLike = { onDoubleTapLike(liveInspected) },
                        onToggleLike = { onToggleLike(liveInspected) },
                        onOpenComments = { onOpenComments(liveInspected) },
                        onShare = { onSharePost(liveInspected) },
                        onShareToStory = onShareToStory?.let { handler -> { handler(liveInspected) } },
                        onRepost = onRepostPost?.let { handler -> { note -> handler(liveInspected, note) } },
                        onRequestSignIn = onRequestSignIn,
                        onToggleBookmark = { onToggleBookmark(liveInspected) },
                        onToggleWatchLater = { onToggleWatchLater(liveInspected) },
                        onToggleDownload = { onToggleDownload(liveInspected) },
                        onToggleSubscribe = { onToggleSubscribe(liveInspected) },
                        onDeletePost = if (liveInspected.authorId == currentUserId) {
                            {
                                onDeletePost(liveInspected.id)
                                inspectedPost = null
                            }
                        } else null
                    )
                }
            }
        }
        return
    }

    val currentSection = activeSection
    if (currentSection != null) {
        BackHandler { activeSection = null }
        var activeArchiveStoryId by remember { mutableStateOf<String?>(null) }
        var highlightSlideTarget by remember { mutableStateOf<StorySlide?>(null) }
        var highlightInitialIds by remember { mutableStateOf<Set<String>>(emptySet()) }
        var showCreateHighlightOverlay by remember { mutableStateOf(false) }
        var createHighlightInitialIds by remember { mutableStateOf<Set<String>>(emptySet()) }
        var archiveFilter by remember { mutableStateOf("ALL") }
        var isArchiveSelecting by remember { mutableStateOf(false) }
        var selectedArchiveIds by remember { mutableStateOf<Set<String>>(emptySet()) }
        val resolvedAvatar = profile?.avatarKey?.ifBlank { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val resolvedHandle = profile?.username ?: "creator"
        val liveOwnStories = remember(userOwnStories, resolvedAvatar, resolvedHandle) {
            userOwnStories.map { item ->
                val diffHours = item.createdAt?.let {
                    TimeUnit.MILLISECONDS.toHours((System.currentTimeMillis() - it.toDate().time).coerceAtLeast(0L))
                } ?: 0L
                val timeLabel = when {
                    diffHours < 1L -> "Just now"
                    diffHours < 24L -> "${diffHours}h ago"
                    else -> "${diffHours / 24L}d ago"
                }
                val kindTag = if (item.mediaKind == PostItem.MEDIA_VIDEO || item.videoUrl.isNotBlank()) {
                    "Video Story"
                } else {
                    "Photo Story"
                }
                StoryCircle(
                    id = "archive_live_${item.id}",
                    authorHandle = item.caption.ifBlank { "$kindTag • $timeLabel" },
                    authorAvatarKey = item.imageKey.ifBlank { resolvedAvatar },
                    slides = listOf(
                        StorySlide(
                            id = item.id,
                            imageKey = item.imageKey.ifBlank { resolvedAvatar },
                            caption = item.caption.ifBlank { "$kindTag by @$resolvedHandle" },
                            timeLabel = timeLabel,
                            mediaKind = item.mediaKind.ifBlank { PostItem.MEDIA_PHOTO },
                            videoUrl = item.videoUrl,
                            externalSource = item.externalSource,
                            externalUrl = item.externalUrl,
                            authorId = item.authorId,
                            musicTitle = item.musicTitle,
                            musicArtist = item.musicArtist,
                            musicSource = item.musicSource,
                            musicExternalUrl = item.musicExternalUrl,
                            musicPreviewUrl = item.musicPreviewUrl,
                            musicArtworkKey = item.musicArtworkKey,
                            pollQuestion = item.pollQuestion,
                            pollOptionA = item.pollOptionA,
                            pollOptionB = item.pollOptionB,
                            pollVotesA = item.pollVotesA,
                            pollVotesB = item.pollVotesB,
                            questionPrompt = item.questionPrompt,
                            gifStickerKey = item.gifStickerKey,
                            gifStickerLabel = item.gifStickerLabel,
                            linkUrl = item.linkUrl,
                            linkLabel = item.linkLabel,
                            locationSticker = item.locationSticker,
                            mentionSticker = item.mentionSticker,
                            moodSticker = item.moodSticker
                        )
                    ),
                    isOwnStory = true
                )
            }
        }
        val monthlyStories = remember(resolvedHandle, resolvedAvatar, liveOwnStories) {
            liveOwnStories + StarterShowcase.monthlyArchivedStoriesFor(
                handle = resolvedHandle,
                avatarKey = resolvedAvatar
            )
        }
        val availableArchiveSlides = remember(monthlyStories) {
            monthlyStories.flatMap { it.slides }.distinctBy { it.id.ifBlank { it.imageKey + it.caption } }
        }
        val filteredArchiveStories = remember(monthlyStories, archiveFilter) {
            when (archiveFilter) {
                "PHOTOS" -> monthlyStories.filter { circle -> circle.slides.any { !it.isVideo } }
                "VIDEOS" -> monthlyStories.filter { circle -> circle.slides.any { it.isVideo } }
                "MUSIC" -> monthlyStories.filter { circle -> circle.slides.any { it.hasMusicSticker } }
                else -> monthlyStories
            }
        }

        if (currentSection == LibrarySection.STORIES_ARCHIVE) {
            Box(modifier = modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.canvas)
                        .statusBarsPadding()
                ) {
                    if (isIncognito) {
                        IncognitoStatusStrip()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { activeSection = null },
                            modifier = Modifier.testTag("library_section_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = palette.ink
                            )
                        }
                        Text(
                            text = stringResource(R.string.stories_archive_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (onOpenCreateStory != null || onRequestSignIn != null) {
                            TextButton(
                                onClick = {
                                    if (onOpenCreateStory != null) {
                                        onOpenCreateStory()
                                    } else {
                                        onRequestSignIn?.invoke()
                                    }
                                },
                                modifier = Modifier.testTag("archive_add_story_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.create_story_title),
                                    color = palette.actionBlue
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val filters = listOf(
                                "ALL" to context.getString(R.string.filter_all),
                                "PHOTOS" to context.getString(R.string.filter_photos),
                                "VIDEOS" to context.getString(R.string.filter_videos),
                                "MUSIC" to context.getString(R.string.archive_filter_with_music)
                            )
                            items(filters, key = { it.first }) { (key, label) ->
                                FilterChip(
                                    selected = archiveFilter == key,
                                    onClick = { archiveFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.ink,
                                        selectedLabelColor = palette.canvas
                                    ),
                                    modifier = Modifier.testTag("archive_filter_$key")
                                )
                            }
                        }
                        if (onSaveHighlight != null && filteredArchiveStories.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        isArchiveSelecting = !isArchiveSelecting
                                        if (!isArchiveSelecting) selectedArchiveIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("archive_select_stories_button")
                                ) {
                                    Text(
                                        text = if (isArchiveSelecting) {
                                            stringResource(R.string.archive_done_selecting)
                                        } else {
                                            stringResource(R.string.archive_select_stories)
                                        },
                                        color = palette.ink
                                    )
                                }
                                if (isArchiveSelecting && selectedArchiveIds.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            createHighlightInitialIds = selectedArchiveIds
                                            showCreateHighlightOverlay = true
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.actionBlue,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("archive_save_selected_highlight_button")
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.save_selected_to_highlight,
                                                selectedArchiveIds.size
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            createHighlightInitialIds = emptySet()
                                            showCreateHighlightOverlay = true
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.actionBlue,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("library_create_highlights_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.create_highlights_title),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp + LocalPixgramBottomBarPadding.current)
                    ) {
                        items(filteredArchiveStories.size, key = { filteredArchiveStories[it].id }) { idx ->
                            val story = filteredArchiveStories[idx]
                            val slideId = story.slides.firstOrNull()?.id.orEmpty()
                            val selected = slideId.isNotBlank() && slideId in selectedArchiveIds
                            MonthlyStoryArchiveRow(
                                story = story,
                                isSelectionMode = isArchiveSelecting,
                                isSelected = selected,
                                onToggleSelect = if (isArchiveSelecting && slideId.isNotBlank()) {
                                    {
                                        selectedArchiveIds = if (selected) {
                                            selectedArchiveIds - slideId
                                        } else {
                                            (selectedArchiveIds + slideId).take(50).toSet()
                                        }
                                    }
                                } else null,
                                onClick = {
                                    if (isArchiveSelecting && slideId.isNotBlank()) {
                                        selectedArchiveIds = if (selected) {
                                            selectedArchiveIds - slideId
                                        } else {
                                            (selectedArchiveIds + slideId).take(50).toSet()
                                        }
                                    } else {
                                        activeArchiveStoryId = story.id
                                    }
                                },
                                onAddToHighlight = if (onSaveHighlight != null) {
                                    {
                                        story.slides.firstOrNull()?.let { slide ->
                                            highlightInitialIds = setOf(slide.id)
                                            highlightSlideTarget = slide
                                        }
                                    }
                                } else null,
                                onShareToStory = onShareSlideToStory?.let { handler ->
                                    {
                                        story.slides.firstOrNull()?.let { slide -> handler(slide) }
                                    }
                                }
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }
                }
                if (activeArchiveStoryId != null) {
                    StoryViewerOverlay(
                        stories = monthlyStories,
                        initialStoryId = activeArchiveStoryId ?: "",
                        onStoryViewed = {},
                        allHighlights = storyHighlights,
                        onAddSlideToHighlight = onSaveHighlight,
                        onSaveHighlightSlides = onSaveHighlightSlides,
                        onRequestSignIn = onRequestSignIn,
                        currentUserId = currentUserId,
                        pollVotesByStoryId = pollVotesByStoryId,
                        pollCountAdjustments = pollCountAdjustments,
                        onVotePoll = onVotePoll,
                        questionAnswersByStoryId = questionAnswersByStoryId,
                        onSubmitQuestionAnswer = onSubmitQuestionAnswer,
                        onLoadStoryDetails = onLoadStoryDetails,
                        onShareSlideToStory = onShareSlideToStory,
                        onRepostSlide = onRepostStorySlide,
                        onDismiss = { activeArchiveStoryId = null }
                    )
                }
                val sheetSlide = highlightSlideTarget
                if (sheetSlide != null && onSaveHighlight != null) {
                    AddToHighlightSheet(
                        slide = sheetSlide,
                        existingHighlights = storyHighlights,
                        availableStories = availableArchiveSlides,
                        initialSelectedIds = highlightInitialIds,
                        onSaveSlidesHighlight = onSaveHighlightSlides,
                        onSaveHighlight = onSaveHighlight,
                        onOpenCreateFlow = {
                            createHighlightInitialIds = highlightInitialIds
                            highlightSlideTarget = null
                            highlightInitialIds = emptySet()
                            showCreateHighlightOverlay = true
                        },
                        onDismiss = {
                            highlightSlideTarget = null
                            highlightInitialIds = emptySet()
                            isArchiveSelecting = false
                            selectedArchiveIds = emptySet()
                        }
                    )
                }
                if (showCreateHighlightOverlay && (onSaveHighlightSlides != null || onSaveHighlight != null)) {
                    CreateHighlightOverlay(
                        availableStories = availableArchiveSlides,
                        initialSelectedIds = createHighlightInitialIds,
                        defaultCoverKey = resolvedAvatar,
                        onSaveHighlightSlides = { highlightId, title, coverImageKey, slides, onDone ->
                            val multi = onSaveHighlightSlides
                            if (multi != null) {
                                multi(highlightId, title, coverImageKey, slides, onDone)
                            } else {
                                val first = slides.firstOrNull()
                                val single = onSaveHighlight
                                if (first != null && single != null) {
                                    single(highlightId, title, coverImageKey, first, onDone)
                                } else {
                                    onDone(false)
                                }
                            }
                        },
                        onDismiss = {
                            showCreateHighlightOverlay = false
                            createHighlightInitialIds = emptySet()
                            isArchiveSelecting = false
                            selectedArchiveIds = emptySet()
                        }
                    )
                }
            }
            return
        }

        val sectionTitle = when (currentSection) {
            LibrarySection.WATCH_HISTORY -> stringResource(R.string.library_watch_history_title)
            LibrarySection.LIKED_POSTS -> stringResource(R.string.library_liked_posts_title)
            LibrarySection.DOWNLOADS -> stringResource(R.string.library_downloads_title)
            LibrarySection.YOUR_POSTS -> stringResource(R.string.library_your_posts_title)
            LibrarySection.WATCH_LATER -> stringResource(R.string.library_watch_later_title)
            LibrarySection.SAVED_BOOKMARKS -> stringResource(R.string.library_saved_bookmarks_title)
            LibrarySection.STORIES_ARCHIVE -> stringResource(R.string.stories_archive_title)
            LibrarySection.PHOTOS_VIDEOS -> stringResource(R.string.photos_videos_title)
        }
        val sectionPosts = when (currentSection) {
            LibrarySection.WATCH_HISTORY -> watchHistoryPosts
            LibrarySection.LIKED_POSTS -> likedPosts
            LibrarySection.DOWNLOADS -> downloadsPosts
            LibrarySection.YOUR_POSTS -> userPosts
            LibrarySection.WATCH_LATER -> watchLaterPosts
            LibrarySection.SAVED_BOOKMARKS -> savedBookmarksPosts
            LibrarySection.STORIES_ARCHIVE -> emptyList()
            LibrarySection.PHOTOS_VIDEOS -> when (mediaFilter) {
                HomeMediaFilter.ALL -> allPosts
                HomeMediaFilter.PHOTOS -> allPosts.filter { it.mediaType == PostItem.MEDIA_PHOTO }
                HomeMediaFilter.VIDEOS -> allPosts.filter { it.isVideoPost }
            }
        }
        val emptyPrompt = when (currentSection) {
            LibrarySection.WATCH_HISTORY -> "Posts and Shorts you view will appear in your Watch History."
            LibrarySection.LIKED_POSTS -> "Tap the heart on any post or Short to collect your liked gallery."
            LibrarySection.DOWNLOADS -> "Tap Download Offline on any post or Short to save it for offline viewing."
            LibrarySection.YOUR_POSTS -> "Share a post or import from Google Photos to populate Your posts."
            LibrarySection.WATCH_LATER -> "Tap Watch later on any post or Short to save it for later."
            LibrarySection.SAVED_BOOKMARKS -> "Tap the bookmark icon on any post to save it here."
            LibrarySection.STORIES_ARCHIVE -> ""
            LibrarySection.PHOTOS_VIDEOS -> "Pick a photo or video from your device or import one from YouTube."
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(palette.canvas)
                .statusBarsPadding()
        ) {
            if (isIncognito) {
                IncognitoStatusStrip()
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { activeSection = null },
                    modifier = Modifier.testTag("library_section_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                if (currentSection == LibrarySection.WATCH_HISTORY && sectionPosts.isNotEmpty()) {
                    TextButton(
                        onClick = onClearWatchHistory,
                        modifier = Modifier.testTag("clear_watch_history_button")
                    ) {
                        Text(
                            text = stringResource(R.string.clear_all_action),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.actionBlue
                        )
                    }
                }
                if (currentSection == LibrarySection.YOUR_POSTS) {
                    IconButton(onClick = onCreatePost) {
                        Icon(
                            imageVector = Icons.Outlined.AddBox,
                            contentDescription = stringResource(R.string.cd_create_post),
                            tint = palette.ink
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            if (currentSection == LibrarySection.PHOTOS_VIDEOS) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    visualMediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("library_pick_photo_video_button")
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
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenYouTubeImport,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("library_photos_videos_youtube_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SmartDisplay,
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color(0xFFFF0000),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.import_youtube_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = mediaFilter == HomeMediaFilter.ALL,
                            onClick = { mediaFilter = HomeMediaFilter.ALL },
                            label = { Text(stringResource(R.string.filter_all)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("library_media_filter_all")
                        )
                        FilterChip(
                            selected = mediaFilter == HomeMediaFilter.PHOTOS,
                            onClick = { mediaFilter = HomeMediaFilter.PHOTOS },
                            label = { Text(stringResource(R.string.filter_photos)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("library_media_filter_photos")
                        )
                        FilterChip(
                            selected = mediaFilter == HomeMediaFilter.VIDEOS,
                            onClick = { mediaFilter = HomeMediaFilter.VIDEOS },
                            label = { Text(stringResource(R.string.filter_videos)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("library_media_filter_videos")
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            }

            if (sectionPosts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 2.dp,
                        top = 2.dp,
                        end = 2.dp,
                        bottom = 16.dp + LocalPixgramBottomBarPadding.current
                    ),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val distinctSectionPosts = sectionPosts.distinctBy { it.id }
                    items(distinctSectionPosts, key = { "${currentSection.name}_${it.id}" }) { item ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clickable {
                                    onRecordWatchHistory(item)
                                    inspectedPost = item
                                }
                                .testTag("library_grid_item_${item.id}")
                        ) {
                            PixgramMediaImage(
                                imageKey = item.imageKey,
                                contentDescription = item.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (item.isMultiItemPost) {
                                Surface(
                                    color = palette.overlayScrim,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .testTag("grid_multi_badge_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Collections,
                                            contentDescription = null,
                                            tint = palette.overlayText,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${maxOf(item.mediaCount, item.mediaItems.size)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.overlayText
                                        )
                                    }
                                }
                            } else if (item.isVideoPost) {
                                Surface(
                                    color = palette.overlayScrim,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = palette.overlayText,
                                        modifier = Modifier
                                            .padding(3.dp)
                                            .size(14.dp)
                                    )
                                }
                            } else if (currentSection == LibrarySection.DOWNLOADS || item.isDownloaded) {
                                Surface(
                                    color = palette.overlayScrim,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DownloadDone,
                                        contentDescription = null,
                                        tint = palette.overlayText,
                                        modifier = Modifier
                                            .padding(3.dp)
                                            .size(14.dp)
                                    )
                                }
                            }
                            Surface(
                                color = palette.overlayScrim,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .testTag("library_grid_date_${item.id}")
                            ) {
                                Text(
                                    text = item.resolvedShortDateBadge(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.overlayText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Main Library Page matching reference 99B1239B-4498-438D-A14C-AB6718A1065D_dd7aa826.jpeg
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
    ) {
        if (isIncognito) {
            IncognitoStatusStrip()
        }

        // Bold "Library" Header with quick Search, Create & Settings actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.library_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onOpenMessages != null) {
                IconButton(
                    onClick = onOpenMessages,
                    modifier = Modifier.testTag("library_messages_icon_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.library_messages_title),
                        tint = palette.ink
                    )
                }
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("library_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = palette.ink
                )
            }
            IconButton(
                onClick = onCreatePost,
                modifier = Modifier.testTag("library_create_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddBox,
                    contentDescription = stringResource(R.string.cd_create_post),
                    tint = palette.ink
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("library_settings_icon_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.library_settings_title),
                    tint = palette.ink
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp + LocalPixgramBottomBarPadding.current)
            ) {
                // Compact Creator Profile Header Row -> Opens Profile Page (/u/username)
                item(key = "library_profile_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenProfilePage)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("library_profile_header"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .border(1.75.dp, palette.storyRingBrush, CircleShape)
                                .padding(2.5.dp)
                        ) {
                            PixgramMediaImage(
                                imageKey = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE }
                                    ?: StarterShowcase.ASSET_COFFEE,
                                contentDescription = profile?.displayName ?: "Profile avatar",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "Pixgram Creator",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("/u/${profile?.username ?: "creator"}")
                                    append(" • ")
                                    append(if (isPrivateAccount) "Private" else "Public")
                                    append(" • $subscriptionsCount following")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenSettings)
                                .testTag("library_switch_button")
                        ) {
                            Text(
                                text = "Switch",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.ink,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }

                if (!isSignedIn && onRequestSignIn != null) {
                    item(key = "library_guest_sync_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .border(0.75.dp, palette.hairline, RoundedCornerShape(16.dp))
                                .testTag("library_guest_sync_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.library_guest_sync_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                Text(
                                    text = stringResource(R.string.library_guest_sync_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onRequestSignIn,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("library_guest_sign_in_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sign_in_with_google),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (onCreateAccount != null) {
                                        OutlinedButton(
                                            onClick = onCreateAccount,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("library_guest_create_account_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.create_account_action),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (onOpenSignInPage != null) {
                                    OutlinedButton(
                                        onClick = onOpenSignInPage,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("library_guest_sign_in_page_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.sign_in_page_action),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                }

                if (onOpenMessages != null) {
                    item(key = "row_messages") {
                        LibraryMenuRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = stringResource(R.string.library_messages_title),
                            subtitle = stringResource(R.string.library_messages_sub),
                            count = null,
                            onClick = onOpenMessages,
                            testTagName = "library_row_messages"
                        )
                    }
                }

                // 1. Watch History
                item(key = "row_watch_history") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.library_watch_history_title),
                        subtitle = stringResource(R.string.library_watch_history_sub),
                        count = watchHistoryPosts.size,
                        onClick = { activeSection = LibrarySection.WATCH_HISTORY },
                        testTagName = "library_row_watch_history"
                    )
                }

                // 2. Liked posts
                item(key = "row_liked_posts") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = stringResource(R.string.library_liked_posts_title),
                        subtitle = stringResource(R.string.library_liked_posts_sub),
                        count = likedPosts.size,
                        onClick = { activeSection = LibrarySection.LIKED_POSTS },
                        testTagName = "library_row_liked_posts"
                    )
                }

                // 3. Downloads
                item(key = "row_downloads") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.VerticalAlignBottom,
                        title = stringResource(R.string.library_downloads_title),
                        subtitle = stringResource(R.string.library_downloads_sub),
                        count = downloadsPosts.size,
                        onClick = { activeSection = LibrarySection.DOWNLOADS },
                        testTagName = "library_row_downloads"
                    )
                }

                // 4. Your posts
                item(key = "row_your_posts") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.AccountBox,
                        title = stringResource(R.string.library_your_posts_title),
                        subtitle = stringResource(R.string.library_your_posts_sub),
                        count = userPosts.size,
                        onClick = { activeSection = LibrarySection.YOUR_POSTS },
                        testTagName = "library_row_your_posts"
                    )
                }

                // 5. Watch later
                item(key = "row_watch_later") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.Schedule,
                        title = stringResource(R.string.library_watch_later_title),
                        subtitle = stringResource(R.string.library_watch_later_sub),
                        count = watchLaterPosts.size,
                        onClick = { activeSection = LibrarySection.WATCH_LATER },
                        testTagName = "library_row_watch_later"
                    )
                }

                // 6. Saved bookmarks
                item(key = "row_saved_bookmarks") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = stringResource(R.string.library_saved_bookmarks_title),
                        subtitle = stringResource(R.string.library_saved_bookmarks_sub),
                        count = savedBookmarksPosts.size,
                        onClick = { activeSection = LibrarySection.SAVED_BOOKMARKS },
                        testTagName = "library_row_saved_bookmarks"
                    )
                }

                // 6b. Stories Archive (Own live stories + Stories 6 months ago -> Stories 1 month ago)
                item(key = "row_stories_archive") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.History,
                        title = stringResource(R.string.stories_archive_title),
                        subtitle = stringResource(R.string.library_stories_archive_sub),
                        count = userOwnStories.size + 6,
                        onClick = { activeSection = LibrarySection.STORIES_ARCHIVE },
                        testTagName = "library_row_stories_archive"
                    )
                }

                item(key = "library_divider_extra") {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.hairline,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                // 7. Photos / Videos unified gallery + Android Photo & Video picker
                item(key = "row_photos_videos") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.VideoLibrary,
                        title = stringResource(R.string.photos_videos_title),
                        subtitle = stringResource(R.string.photos_videos_sub),
                        count = allPosts.size,
                        onClick = { activeSection = LibrarySection.PHOTOS_VIDEOS },
                        testTagName = "library_row_photos_videos"
                    )
                }

                // 8. Import YouTube App videos & Shorts
                val youtubeCount = importedVideos.count { it.source == PostItem.SOURCE_YOUTUBE }
                val instagramCount = importedVideos.count { it.source == PostItem.SOURCE_INSTAGRAM }
                val tiktokCount = importedVideos.count { it.source == PostItem.SOURCE_TIKTOK }
                val facebookCount = importedVideos.count { it.source == PostItem.SOURCE_FACEBOOK }

                item(key = "row_import_youtube") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.SmartDisplay,
                        title = stringResource(R.string.import_youtube_title),
                        subtitle = stringResource(R.string.import_youtube_sub),
                        count = youtubeCount,
                        onClick = onOpenYouTubeImport,
                        testTagName = "library_row_import_youtube"
                    )
                }

                // 8b. Import Instagram App
                item(key = "row_import_instagram") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.CameraAlt,
                        title = stringResource(R.string.import_instagram_title),
                        subtitle = stringResource(R.string.import_instagram_sub),
                        count = instagramCount,
                        onClick = { onOpenSocialImport(SocialImportPlatform.INSTAGRAM) },
                        testTagName = "library_row_import_instagram"
                    )
                }

                // 8c. Import TikTok App
                item(key = "row_import_tiktok") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.MusicNote,
                        title = stringResource(R.string.import_tiktok_title),
                        subtitle = stringResource(R.string.import_tiktok_sub),
                        count = tiktokCount,
                        onClick = { onOpenSocialImport(SocialImportPlatform.TIKTOK) },
                        testTagName = "library_row_import_tiktok"
                    )
                }

                // 8d. Import Facebook App
                item(key = "row_import_facebook") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.Public,
                        title = stringResource(R.string.import_facebook_title),
                        subtitle = stringResource(R.string.import_facebook_sub),
                        count = facebookCount,
                        onClick = { onOpenSocialImport(SocialImportPlatform.FACEBOOK) },
                        testTagName = "library_row_import_facebook"
                    )
                }

                // 9. Audio & Original Sound (Import Spotify music & audio clips)
                item(key = "row_audio_library") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.LibraryMusic,
                        title = stringResource(R.string.audio_library_title),
                        subtitle = stringResource(R.string.audio_library_sub),
                        count = importedSoundsCount,
                        onClick = onOpenAudioLibrary,
                        testTagName = "library_row_audio_library"
                    )
                }

                // 9b. Pixgram Shorts Analytics
                item(key = "row_shorts_analytics") {
                    val shortsTotalCount = allPosts.count { it.mediaType == PostItem.MEDIA_SHORT }
                    LibraryMenuRow(
                        icon = Icons.Filled.BarChart,
                        title = stringResource(R.string.shorts_analytics_title),
                        subtitle = stringResource(R.string.shorts_analytics_sub),
                        count = shortsTotalCount,
                        onClick = onOpenShortsAnalytics,
                        testTagName = "library_row_shorts_analytics"
                    )
                }

                // 8. Import Google Photos (zero-permission Android Photo Picker)
                item(key = "row_import_google_photos") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = stringResource(R.string.library_import_google_photos_title),
                        subtitle = stringResource(R.string.library_import_google_photos_sub),
                        count = null,
                        onClick = {
                            runCatching {
                                googlePhotosPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        testTagName = "library_row_import_google_photos"
                    )
                }

                if (onOpenNotifications != null) {
                    item(key = "row_notifications") {
                        val systemAllowed = rememberSystemNotificationPermissionState()
                        val isPushAllowed = systemAllowed && pushNotificationsEnabled
                        LibraryMenuRow(
                            icon = Icons.Outlined.Notifications,
                            title = stringResource(R.string.notifications_title),
                            subtitle = if (isPushAllowed) {
                                stringResource(R.string.push_notifications_allowed)
                            } else {
                                stringResource(R.string.allow_notifications_title)
                            },
                            count = null,
                            onClick = onOpenNotifications,
                            testTagName = "library_row_notifications"
                        )
                    }
                }

                // 8. Settings & Switch accounts
                item(key = "row_settings") {
                    LibraryMenuRow(
                        icon = Icons.Outlined.Settings,
                        title = stringResource(R.string.library_settings_title),
                        subtitle = stringResource(R.string.library_settings_sub),
                        count = null,
                        onClick = onOpenSettings,
                        testTagName = "library_row_settings"
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    count: Int?,
    onClick: () -> Unit,
    testTagName: String
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTagName),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = palette.ink,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (count != null && count > 0) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = palette.mutedInk,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.mutedInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

private fun resolveCollectionToFeedPosts(
    items: List<BookmarkItem>,
    allPosts: List<FeedPost>,
    likedPostIds: Set<String>,
    bookmarkIds: Set<String>,
    watchLaterIds: Set<String>,
    downloadIds: Set<String>,
    fallbackLabel: String
): List<FeedPost> = items.map { item ->
    allPosts.find { it.id == item.postId } ?: FeedPost(
        id = item.postId,
        authorId = "",
        authorHandle = item.authorHandle,
        authorName = item.authorName,
        authorAvatarKey = item.imageKey,
        caption = item.caption,
        location = "",
        mediaType = item.mediaType,
        imageKey = item.imageKey,
        likesCount = 1L,
        commentsCount = 0L,
        createdAt = item.createdAt,
        isCommunityPost = !item.postId.startsWith("starter_"),
        isLiked = likedPostIds.contains(item.postId),
        isBookmarked = bookmarkIds.contains(item.postId),
        isSubscribed = false,
        timeLabel = fallbackLabel,
        dateLabel = PixgramDateUtils.formatExplicitDate(item.createdAt, fallbackLabel),
        isWatchLater = watchLaterIds.contains(item.postId),
        isDownloaded = downloadIds.contains(item.postId)
    )
}
