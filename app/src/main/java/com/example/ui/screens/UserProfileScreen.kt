package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.model.StoryCircle
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryItem
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.UserProfile
import com.example.ui.components.AddToHighlightSheet
import com.example.ui.components.AllProfileLinksSheet
import com.example.ui.components.CreateHighlightOverlay
import com.example.ui.components.EditHighlightCoverSheet
import com.example.ui.components.FeedPostCard
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.ProfileLinksSummarySection
import com.example.ui.components.ProfileMusicCard
import com.example.ui.components.RepostStoryBottomSheet
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.components.safeStartShareChooser
import com.example.ui.theme.PixgramTheme
import java.util.concurrent.TimeUnit

data class ProfileRouteTarget(
    val handle: String,
    val displayName: String,
    val avatarKey: String,
    val bio: String = "",
    val bannerImageKey: String = "",
    val isOwnProfile: Boolean = false
)

@Composable
fun UserProfileScreen(
    target: ProfileRouteTarget,
    currentUserId: String,
    ownProfile: UserProfile?,
    allPosts: List<FeedPost>,
    isSubscribed: Boolean,
    isIncognito: Boolean,
    isPrivateAccount: Boolean = false,
    onToggleSubscribe: () -> Unit,
    onOpenEditProfile: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit,
    onToggleDownload: (FeedPost) -> Unit,
    onRecordWatchHistory: (FeedPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onBack: () -> Unit,
    allStories: List<StoryCircle> = emptyList(),
    userOwnStories: List<StoryItem> = emptyList(),
    storyHighlights: List<StoryHighlight> = emptyList(),
    onOpenCreateStory: (() -> Unit)? = null,
    onStoryViewed: (String) -> Unit = {},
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
    onUpdateHighlightCover: ((
        highlightId: String,
        newCoverImageKey: String,
        newTitle: String,
        onDone: (Boolean) -> Unit
    ) -> Unit)? = null,
    onDeleteHighlight: ((highlightId: String, onDone: (Boolean) -> Unit) -> Unit)? = null,
    onShareToStory: ((FeedPost) -> Unit)? = null,
    onShareSlideToStory: ((StorySlide) -> Unit)? = null,
    pollVotesByStoryId: Map<String, String> = emptyMap(),
    pollCountAdjustments: Map<String, Pair<Long, Long>> = emptyMap(),
    onVotePoll: ((StorySlide, String) -> Unit)? = null,
    questionAnswersByStoryId: Map<String, List<StoryQuestionAnswerItem>> = emptyMap(),
    onSubmitQuestionAnswer: ((StorySlide, String, (Boolean) -> Unit) -> Unit)? = null,
    onLoadStoryDetails: ((StorySlide) -> Unit)? = null,
    onRepostPost: ((FeedPost, String) -> Unit)? = null,
    onRepostStorySlide: ((StorySlide, String, String) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = PixgramTheme.palette

    val resolvedHandle = if (target.isOwnProfile && ownProfile != null) {
        ownProfile.username
    } else {
        target.handle
    }
    val resolvedName = if (target.isOwnProfile && ownProfile != null) {
        ownProfile.displayName
    } else {
        target.displayName
    }
    val resolvedAvatar = if (target.isOwnProfile && ownProfile?.avatarKey?.isNotBlank() == true) {
        ownProfile.avatarKey
    } else {
        target.avatarKey.ifBlank { StarterShowcase.ASSET_COFFEE }
    }
    val resolvedBannerImage = if (target.isOwnProfile && ownProfile != null) {
        ownProfile.bannerImageKey
    } else {
        target.bannerImageKey
    }.trim()
    val resolvedBio = when {
        target.isOwnProfile && ownProfile != null -> ownProfile.bio
        target.bio.isNotBlank() -> target.bio
        else -> StarterShowcase.creators.find { it.handle == resolvedHandle }?.tagline
            ?: "Visual creator on /u/$resolvedHandle"
    }
    val resolvedAvatarCaption = when {
        target.isOwnProfile && ownProfile != null -> ownProfile.avatarCaption
        else -> ""
    }
    val resolvedLinks = remember(target.isOwnProfile, ownProfile?.profileLinks) {
        if (target.isOwnProfile && ownProfile != null) ownProfile.profileLinks else emptyList()
    }
    val resolvedMusicTitle = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicTitle else ""
    val resolvedMusicArtist = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicArtist else ""
    val resolvedMusicSource = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicSource else ""
    val resolvedMusicExternalUrl = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicExternalUrl else ""
    val resolvedMusicPreviewUrl = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicPreviewUrl else ""
    val resolvedMusicArtworkKey = if (target.isOwnProfile && ownProfile != null) ownProfile.profileMusicArtworkKey else ""

    val creatorPosts = remember(allPosts, resolvedHandle, target.isOwnProfile, currentUserId) {
        allPosts.filter { post ->
            if (target.isOwnProfile && currentUserId.isNotBlank()) {
                post.authorId == currentUserId || post.authorHandle.equals(resolvedHandle, ignoreCase = true)
            } else {
                post.authorHandle.equals(resolvedHandle, ignoreCase = true)
            }
        }
    }
    val creatorPhotos = remember(creatorPosts) {
        creatorPosts.filter { it.mediaType == PostItem.MEDIA_PHOTO }
    }
    val creatorVideos = remember(creatorPosts) {
        creatorPosts.filter { it.isVideoPost }
    }
    val creatorReposts = remember(creatorPosts) {
        creatorPosts.filter { it.isRepost }
    }
    val liveOwnArchiveCircles = remember(target.isOwnProfile, userOwnStories, resolvedHandle, resolvedAvatar) {
        if (!target.isOwnProfile || userOwnStories.isEmpty()) {
            emptyList()
        } else {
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
                    id = "user_story_${item.id}",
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
    }
    val archivedMonthlyStories = remember(resolvedHandle, resolvedAvatar, liveOwnArchiveCircles) {
        liveOwnArchiveCircles + StarterShowcase.monthlyArchivedStoriesFor(resolvedHandle, resolvedAvatar)
    }
    val activeChannelStories = remember(allStories, resolvedHandle, target.isOwnProfile, liveOwnArchiveCircles, resolvedAvatar) {
        val matching = allStories.filter {
            it.authorHandle.equals(resolvedHandle, ignoreCase = true) ||
                (target.isOwnProfile && it.isOwnStory)
        }
        if (matching.isNotEmpty()) {
            matching
        } else if (liveOwnArchiveCircles.isNotEmpty()) {
            listOf(
                StoryCircle(
                    id = "channel_story_$resolvedHandle",
                    authorHandle = resolvedHandle,
                    authorAvatarKey = resolvedAvatar,
                    slides = liveOwnArchiveCircles.flatMap { it.slides },
                    isOwnStory = target.isOwnProfile
                )
            )
        } else {
            emptyList()
        }
    }
    val channelHighlights = remember(storyHighlights, resolvedHandle, target.isOwnProfile, resolvedAvatar) {
        val remote = storyHighlights.filter {
            it.authorHandle.equals(resolvedHandle, ignoreCase = true) ||
                (target.isOwnProfile && it.isOwnHighlight)
        }
        if (remote.isNotEmpty()) {
            remote
        } else if (!target.isOwnProfile) {
            StarterShowcase.starterHighlightsFor(resolvedHandle, resolvedAvatar)
        } else {
            emptyList()
        }
    }

    val availableHighlightPool = remember(activeChannelStories, archivedMonthlyStories) {
        (activeChannelStories.flatMap { it.slides } + archivedMonthlyStories.flatMap { it.slides })
            .distinctBy { it.id.ifBlank { it.imageKey + it.caption } }
    }

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var archiveFilter by remember { mutableStateOf("ALL") }
    var isArchiveSelecting by remember { mutableStateOf(false) }
    var selectedArchiveIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var activeViewerBundle by remember { mutableStateOf<Pair<List<StoryCircle>, String>?>(null) }
    var addHighlightTargetSlide by remember { mutableStateOf<StorySlide?>(null) }
    var addHighlightInitialIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCreateHighlightOverlay by remember { mutableStateOf(false) }
    var createHighlightInitialIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var editHighlightTarget by remember { mutableStateOf<StoryHighlight?>(null) }
    var inspectedPost by remember { mutableStateOf<FeedPost?>(null) }
    var showProfilePictureDialog by remember { mutableStateOf(false) }
    var showAllLinksSheet by remember { mutableStateOf(false) }
    var archiveRepostTarget by remember { mutableStateOf<Pair<StorySlide, String>?>(null) }

    val openChannelStory: () -> Unit = {
        val targetList = activeChannelStories.ifEmpty { archivedMonthlyStories }
        val firstId = targetList.firstOrNull()?.id.orEmpty()
        if (firstId.isNotBlank()) {
            activeViewerBundle = targetList to firstId
        }
    }

    val liveInspected = inspectedPost?.let { post ->
        allPosts.find { it.id == post.id } ?: post
    }

    if (liveInspected != null) {
        BackHandler { inspectedPost = null }
        Surface(
            modifier = modifier.fillMaxSize(),
            color = palette.canvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { inspectedPost = null }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = palette.ink
                        )
                    }
                    Text(
                        text = "/u/${liveInspected.authorHandle}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        FeedPostCard(
                            post = liveInspected,
                            isOwnPost = liveInspected.authorId == currentUserId && currentUserId.isNotBlank(),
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
                            onToggleSubscribe = onToggleSubscribe,
                            onDeletePost = if (liveInspected.authorId == currentUserId && currentUserId.isNotBlank()) {
                                {
                                    onDeletePost(liveInspected.id)
                                    inspectedPost = null
                                }
                            } else null
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                if (isIncognito) {
                    IncognitoStatusStrip()
                }

                // Top /u/username Navigation Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.ink
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "/u/$resolvedHandle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("user_route_title")
                        )
                        Text(
                            text = stringResource(R.string.profile_page_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedInk
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSubscribed) palette.surfaceElevated else palette.ink,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onToggleSubscribe)
                            .testTag("profile_header_follow_button")
                    ) {
                        Text(
                            text = if (isSubscribed) {
                                stringResource(R.string.following_action)
                            } else {
                                stringResource(R.string.follow_action)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSubscribed) palette.ink else palette.canvas,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            safeStartShareChooser(
                                context = context,
                                shareText = "Check out /u/$resolvedHandle ($resolvedName) on Pixgram",
                                chooserTitle = "Share profile"
                            )
                        },
                        modifier = Modifier.testTag("profile_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share_profile_action),
                            tint = palette.ink
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = palette.ink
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
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        // Profile Identity Block
                        item(key = "profile_header") {
                            if (resolvedBannerImage.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(148.dp)
                                        .testTag("profile_banner_image")
                                ) {
                                    PixgramMediaImage(
                                        imageKey = resolvedBannerImage,
                                        contentDescription = stringResource(R.string.edit_profile_banner_title),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.42f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = if (resolvedBannerImage.isNotBlank()) 0.dp else 16.dp,
                                        bottom = 16.dp
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(y = if (resolvedBannerImage.isNotBlank()) (-28).dp else 0.dp)
                                            .size(82.dp)
                                            .background(palette.canvas, CircleShape)
                                            .padding(2.dp)
                                            .border(2.25.dp, palette.storyRingBrush, CircleShape)
                                            .padding(3.5.dp)
                                            .clip(CircleShape)
                                            .clickable { showProfilePictureDialog = true }
                                            .testTag("profile_picture_preview_trigger")
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = resolvedAvatar,
                                            contentDescription = resolvedName,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(20.dp))

                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = if (resolvedBannerImage.isNotBlank()) 10.dp else 0.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        ProfileMetric(count = creatorPhotos.size.toString(), label = "Photos")
                                        ProfileMetric(count = creatorVideos.size.toString(), label = "Videos")
                                        ProfileMetric(count = archivedMonthlyStories.size.toString(), label = "Stories")
                                    }
                                }

                                Spacer(modifier = Modifier.height(if (resolvedBannerImage.isNotBlank()) 0.dp else 12.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = resolvedName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = palette.surfaceElevated
                                    ) {
                                        Text(
                                            text = "/u/$resolvedHandle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (target.isOwnProfile) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isPrivateAccount) palette.ink else palette.surfaceElevated,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable(onClick = onOpenSettings)
                                                .testTag("profile_privacy_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isPrivateAccount) Icons.Outlined.Lock else Icons.Outlined.Public,
                                                    contentDescription = stringResource(R.string.account_privacy_title),
                                                    tint = if (isPrivateAccount) palette.canvas else palette.ink,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (isPrivateAccount) {
                                                        stringResource(R.string.private_account_badge)
                                                    } else {
                                                        stringResource(R.string.public_account_badge)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isPrivateAccount) palette.canvas else palette.ink
                                                )
                                            }
                                        }
                                    }
                                }

                                if (resolvedBio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = resolvedBio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )
                                }

                                if (resolvedAvatarCaption.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier
                                            .clickable { showProfilePictureDialog = true }
                                            .testTag("profile_avatar_caption_badge")
                                    ) {
                                        Text(
                                            text = "Profile photo: $resolvedAvatarCaption",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.ink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                if (resolvedLinks.isNotEmpty()) {
                                    ProfileLinksSummarySection(
                                        links = resolvedLinks,
                                        onOpenAllLinks = { showAllLinksSheet = true },
                                        modifier = Modifier.padding(top = 10.dp)
                                    )
                                }

                                if (resolvedMusicTitle.isNotBlank()) {
                                    ProfileMusicCard(
                                        title = resolvedMusicTitle,
                                        artist = resolvedMusicArtist,
                                        source = resolvedMusicSource,
                                        externalUrl = resolvedMusicExternalUrl,
                                        previewUrl = resolvedMusicPreviewUrl,
                                        artworkKey = resolvedMusicArtworkKey,
                                        modifier = Modifier.padding(top = 10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onToggleSubscribe,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSubscribed) palette.surfaceElevated else palette.ink,
                                                contentColor = if (isSubscribed) palette.ink else palette.canvas
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("profile_follow_button")
                                        ) {
                                            Text(
                                                text = if (isSubscribed) {
                                                    stringResource(R.string.following_action)
                                                } else {
                                                    stringResource(R.string.follow_action)
                                                }
                                            )
                                        }
                                        if (target.isOwnProfile && onOpenEditProfile != null) {
                                            OutlinedButton(
                                                onClick = onOpenEditProfile,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("profile_edit_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.edit_profile),
                                                    color = palette.ink
                                                )
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = openChannelStory,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("channel_view_story_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = palette.ink,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(R.string.view_story_action),
                                                    color = palette.ink
                                                )
                                            }
                                        }
                                    }

                                    if (target.isOwnProfile && onOpenEditProfile != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = openChannelStory,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("channel_view_story_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.view_story_action),
                                                    color = palette.ink
                                                )
                                            }
                                            if (onOpenCreateStory != null) {
                                                OutlinedButton(
                                                    onClick = onOpenCreateStory,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("channel_add_story_button")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.create_story_title),
                                                        color = palette.ink
                                                    )
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = { selectedSubTab = 3 },
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("profile_stories_shortcut")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.stories_archive_title),
                                                        color = palette.ink
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Story Highlights Strip (custom covers + Add Highlight for own channel)
                        if (channelHighlights.isNotEmpty() || (target.isOwnProfile && onSaveHighlight != null)) {
                            item(key = "channel_highlights_strip") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.story_highlights_title),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (target.isOwnProfile && onSaveHighlight != null) {
                                            item(key = "add_new_highlight_circle") {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .width(78.dp)
                                                        .clickable {
                                                            createHighlightInitialIds = emptySet()
                                                            showCreateHighlightOverlay = true
                                                        }
                                                        .testTag("add_channel_highlight_button")
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(64.dp)
                                                            .clip(CircleShape)
                                                            .background(palette.surfaceElevated)
                                                            .border(1.5.dp, palette.hairline, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Add,
                                                            contentDescription = stringResource(R.string.new_highlight_label),
                                                            tint = palette.ink,
                                                            modifier = Modifier.size(26.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(5.dp))
                                                    Text(
                                                        text = stringResource(R.string.new_highlight_label),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }

                                        items(channelHighlights, key = { it.id }) { highlight ->
                                            val circle = remember(highlight) { highlight.toStoryCircle() }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(80.dp)
                                                    .clickable {
                                                        val circles = channelHighlights.map { it.toStoryCircle() }
                                                        activeViewerBundle = circles to circle.id
                                                    }
                                                    .testTag("profile_highlight_${highlight.id}")
                                            ) {
                                                Box(modifier = Modifier.size(64.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .border(1.75.dp, palette.storyRingBrush, CircleShape)
                                                            .padding(3.dp)
                                                    ) {
                                                        PixgramMediaImage(
                                                            imageKey = highlight.coverImageKey,
                                                            contentDescription = highlight.title,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .clip(CircleShape)
                                                        )
                                                    }
                                                    if (highlight.isOwnHighlight && onUpdateHighlightCover != null) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = palette.canvas,
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .size(22.dp)
                                                                .border(0.75.dp, palette.hairline, CircleShape)
                                                                .clip(CircleShape)
                                                                .clickable { editHighlightTarget = highlight }
                                                                .testTag("highlight_edit_cover_${highlight.id}")
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Edit,
                                                                    contentDescription = stringResource(R.string.edit_highlight_title),
                                                                    tint = palette.ink,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(5.dp))
                                                Text(
                                                    text = highlight.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Monthly Story Archive Highlights Strip (Stories 6 months ago -> Stories 1 month ago)
                        item(key = "monthly_stories_strip") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.stories_archive_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(archivedMonthlyStories, key = { it.id }) { story ->
                                        val firstSlide = story.slides.firstOrNull()
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(86.dp)
                                                .clickable { activeViewerBundle = archivedMonthlyStories to story.id }
                                                .testTag("profile_archive_chip_${story.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .border(1.75.dp, palette.storyRingBrush, CircleShape)
                                                    .padding(3.dp)
                                            ) {
                                                PixgramMediaImage(
                                                    imageKey = firstSlide?.imageKey ?: resolvedAvatar,
                                                    contentDescription = story.authorHandle,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(CircleShape)
                                                )
                                                if (firstSlide?.isVideo == true) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = null,
                                                        tint = palette.overlayText,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .size(16.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = story.authorHandle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.ink,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Segmented Tabs: All / Photos / Videos / Stories Archive
                        item(key = "profile_tabs") {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                ProfileSubTab(
                                    selected = selectedSubTab == 0,
                                    icon = Icons.Outlined.GridOn,
                                    label = stringResource(R.string.filter_all),
                                    onClick = { selectedSubTab = 0 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_tab_posts")
                                )
                                ProfileSubTab(
                                    selected = selectedSubTab == 1,
                                    icon = Icons.Outlined.PhotoLibrary,
                                    label = stringResource(R.string.filter_photos),
                                    onClick = { selectedSubTab = 1 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_tab_photos")
                                )
                                ProfileSubTab(
                                    selected = selectedSubTab == 2,
                                    icon = Icons.Outlined.VideoLibrary,
                                    label = stringResource(R.string.filter_videos),
                                    onClick = { selectedSubTab = 2 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_tab_videos")
                                )
                                ProfileSubTab(
                                    selected = selectedSubTab == 3,
                                    icon = Icons.Outlined.History,
                                    label = "Stories",
                                    onClick = { selectedSubTab = 3 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_tab_stories")
                                )
                                ProfileSubTab(
                                    selected = selectedSubTab == 4,
                                    icon = Icons.Outlined.Repeat,
                                    label = stringResource(R.string.profile_reposts_tab),
                                    onClick = { selectedSubTab = 4 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_tab_reposts")
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }

                        if (selectedSubTab == 3) {
                            item(key = "profile_archive_controls") {
                                val filteredArchivePreview = remember(archivedMonthlyStories, archiveFilter) {
                                    when (archiveFilter) {
                                        "PHOTOS" -> archivedMonthlyStories.filter { circle -> circle.slides.any { !it.isVideo } }
                                        "VIDEOS" -> archivedMonthlyStories.filter { circle -> circle.slides.any { it.isVideo } }
                                        "MUSIC" -> archivedMonthlyStories.filter { circle -> circle.slides.any { it.hasMusicSticker } }
                                        else -> archivedMonthlyStories
                                    }
                                }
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
                                                modifier = Modifier.testTag("profile_archive_filter_$key")
                                            )
                                        }
                                    }
                                    if (target.isOwnProfile && onSaveHighlight != null && filteredArchivePreview.isNotEmpty()) {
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
                                                    .testTag("profile_archive_select_toggle")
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
                                                        .testTag("profile_archive_save_selected")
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
                                                        .testTag("profile_create_highlights_button")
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
                            }

                            val displayedArchiveStories = when (archiveFilter) {
                                "PHOTOS" -> archivedMonthlyStories.filter { circle -> circle.slides.any { !it.isVideo } }
                                "VIDEOS" -> archivedMonthlyStories.filter { circle -> circle.slides.any { it.isVideo } }
                                "MUSIC" -> archivedMonthlyStories.filter { circle -> circle.slides.any { it.hasMusicSticker } }
                                else -> archivedMonthlyStories
                            }
                            items(displayedArchiveStories, key = { "row_${it.id}" }) { story ->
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
                                            activeViewerBundle = archivedMonthlyStories to story.id
                                        }
                                    },
                                    onAddToHighlight = if (onSaveHighlight != null) {
                                        {
                                            story.slides.firstOrNull()?.let { slide ->
                                                addHighlightInitialIds = setOf(slide.id)
                                                addHighlightTargetSlide = slide
                                            }
                                        }
                                    } else null,
                                    onShareToStory = onShareSlideToStory?.let { handler ->
                                        {
                                            story.slides.firstOrNull()?.let { slide -> handler(slide) }
                                        }
                                    },
                                    onRepost = if (onRepostStorySlide != null || onRequestSignIn != null) {
                                        {
                                            val slide = story.slides.firstOrNull()
                                            if (onRepostStorySlide != null && slide != null) {
                                                archiveRepostTarget = slide to story.authorHandle
                                            } else {
                                                onRequestSignIn?.invoke()
                                            }
                                        }
                                    } else null
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                            }
                        } else {
                            val gridList = when (selectedSubTab) {
                                1 -> creatorPhotos
                                2 -> creatorVideos
                                4 -> creatorReposts
                                else -> creatorPosts
                            }
                            if (gridList.isEmpty()) {
                                item(key = "empty_grid") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(40.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = when (selectedSubTab) {
                                                1 -> "No photos on /u/$resolvedHandle yet."
                                                2 -> "No videos or Shorts on /u/$resolvedHandle yet."
                                                4 -> stringResource(R.string.no_reposts_yet)
                                                else -> "No posts on /u/$resolvedHandle yet."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.mutedInk,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                val rows = gridList.chunked(3)
                                items(rows.size, key = { idx -> "grid_row_$idx" }) { rowIdx ->
                                    val rowItems = rows[rowIdx]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 1.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        for (col in 0 until 3) {
                                            val item = rowItems.getOrNull(col)
                                            if (item != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clickable {
                                                            onRecordWatchHistory(item)
                                                            inspectedPost = item
                                                        }
                                                        .testTag("profile_grid_item_${item.id}")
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
                                                                .testTag("profile_grid_multi_badge_${item.id}")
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
                                                    } else if (item.isRepost) {
                                                        Surface(
                                                            color = palette.overlayScrim,
                                                            shape = CircleShape,
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(6.dp)
                                                                .testTag("profile_grid_repost_badge_${item.id}")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Repeat,
                                                                contentDescription = stringResource(R.string.repost_action),
                                                                tint = palette.overlayText,
                                                                modifier = Modifier
                                                                    .padding(4.dp)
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
                                                            .testTag("profile_grid_date_${item.id}")
                                                    ) {
                                                        Text(
                                                            text = item.resolvedShortDateBadge(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.overlayText,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val viewerPair = activeViewerBundle
            if (viewerPair != null) {
                StoryViewerOverlay(
                    stories = viewerPair.first,
                    initialStoryId = viewerPair.second,
                    onStoryViewed = onStoryViewed,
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
                    onDismiss = { activeViewerBundle = null }
                )
            }
        }
    }

    val slideToHighlight = addHighlightTargetSlide
    if (slideToHighlight != null && onSaveHighlight != null) {
        AddToHighlightSheet(
            slide = slideToHighlight,
            existingHighlights = storyHighlights,
            availableStories = availableHighlightPool,
            initialSelectedIds = addHighlightInitialIds,
            onSaveSlidesHighlight = onSaveHighlightSlides,
            onSaveHighlight = onSaveHighlight,
            onOpenCreateFlow = {
                createHighlightInitialIds = addHighlightInitialIds
                addHighlightTargetSlide = null
                addHighlightInitialIds = emptySet()
                showCreateHighlightOverlay = true
            },
            onDismiss = {
                addHighlightTargetSlide = null
                addHighlightInitialIds = emptySet()
                isArchiveSelecting = false
                selectedArchiveIds = emptySet()
            }
        )
    }

    if (showCreateHighlightOverlay && (onSaveHighlightSlides != null || onSaveHighlight != null)) {
        val poolForOverlay = remember(availableHighlightPool, resolvedAvatar) {
            availableHighlightPool.ifEmpty {
                listOf(
                    StorySlide(
                        id = "default_hl_${System.currentTimeMillis()}",
                        imageKey = resolvedAvatar,
                        caption = "Channel highlight",
                        timeLabel = "Just now"
                    )
                )
            }
        }
        CreateHighlightOverlay(
            availableStories = poolForOverlay,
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

    val highlightToEdit = editHighlightTarget
    if (highlightToEdit != null && onUpdateHighlightCover != null) {
        EditHighlightCoverSheet(
            highlight = highlightToEdit,
            onUpdateCover = onUpdateHighlightCover,
            onDeleteHighlight = onDeleteHighlight,
            onDismiss = { editHighlightTarget = null }
        )
    }

    if (showProfilePictureDialog) {
        AlertDialog(
            onDismissRequest = { showProfilePictureDialog = false },
            containerColor = palette.canvas,
            title = {
                Text(
                    text = stringResource(R.string.profile_picture_label),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PixgramMediaImage(
                        imageKey = resolvedAvatar,
                        contentDescription = resolvedName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(180.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, palette.storyRingBrush, CircleShape)
                    )
                    Text(
                        text = if (resolvedAvatarCaption.isNotBlank()) {
                            resolvedAvatarCaption
                        } else {
                            "/u/$resolvedHandle"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            showProfilePictureDialog = false
                            openChannelStory()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.actionBlue,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("avatar_dialog_view_story_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.view_story_action))
                    }
                }
            },
            confirmButton = {
                if (target.isOwnProfile && onOpenEditProfile != null) {
                    Button(
                        onClick = {
                            showProfilePictureDialog = false
                            onOpenEditProfile()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvas
                        )
                    ) {
                        Text(stringResource(R.string.edit_profile))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfilePictureDialog = false }) {
                    Text(stringResource(R.string.cd_close), color = palette.mutedInk)
                }
            }
        )
    }
    if (showAllLinksSheet && resolvedLinks.isNotEmpty()) {
        AllProfileLinksSheet(
            displayName = resolvedName,
            links = resolvedLinks,
            onDismiss = { showAllLinksSheet = false }
        )
    }

    val archiveRepostPair = archiveRepostTarget
    if (archiveRepostPair != null && onRepostStorySlide != null) {
        RepostStoryBottomSheet(
            slide = archiveRepostPair.first,
            authorHandle = archiveRepostPair.second,
            onConfirmRepost = { note ->
                onRepostStorySlide(archiveRepostPair.first, archiveRepostPair.second, note)
            },
            onDismiss = { archiveRepostTarget = null }
        )
    }
}

@Composable
fun MonthlyStoryArchiveRow(
    story: StoryCircle,
    onClick: () -> Unit,
    onAddToHighlight: (() -> Unit)? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: (() -> Unit)? = null,
    onShareToStory: (() -> Unit)? = null,
    onRepost: (() -> Unit)? = null
) {
    val palette = PixgramTheme.palette
    val firstSlide = story.slides.firstOrNull()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("story_archive_row_${story.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            IconButton(
                onClick = { onToggleSelect?.invoke() ?: onClick() },
                modifier = Modifier.testTag("archive_select_check_${story.id}")
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Select story",
                    tint = if (isSelected) palette.actionBlue else palette.mutedInk,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .border(1.75.dp, palette.storyRingBrush, CircleShape)
                .padding(3.dp)
        ) {
            PixgramMediaImage(
                imageKey = firstSlide?.imageKey ?: story.authorAvatarKey,
                contentDescription = story.authorHandle,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
            if (firstSlide?.isVideo == true) {
                Surface(
                    color = palette.overlayScrim,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = palette.overlayText,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = story.authorHandle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (firstSlide != null) {
                Text(
                    text = firstSlide.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${firstSlide.resolvedDateLabel()} • ${firstSlide.timeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("archive_row_date_${story.id}")
                )
                if (firstSlide.hasMusicSticker || firstSlide.hasAnyExtraSticker) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (firstSlide.hasMusicSticker) {
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(50))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = firstSlide.musicTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (firstSlide.hasAnyExtraSticker) {
                            val stickerTag = when {
                                firstSlide.hasPollSticker -> stringResource(R.string.sticker_poll_label)
                                firstSlide.hasQuestionSticker -> stringResource(R.string.sticker_question_label)
                                firstSlide.hasGifSticker -> stringResource(R.string.sticker_gif_label)
                                firstSlide.hasLinkSticker -> stringResource(R.string.sticker_link_label)
                                else -> stringResource(R.string.story_stickers_section)
                            }
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(50))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = palette.ink,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stickerTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.ink,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (onRepost != null) {
            IconButton(
                onClick = onRepost,
                modifier = Modifier.testTag("archive_repost_story_${story.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = stringResource(R.string.repost_story_action),
                    tint = palette.actionBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (onShareToStory != null) {
            IconButton(
                onClick = onShareToStory,
                modifier = Modifier.testTag("archive_share_story_${story.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.archive_share_to_story),
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (onAddToHighlight != null) {
            IconButton(
                onClick = onAddToHighlight,
                modifier = Modifier.testTag("archive_add_highlight_${story.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesomeMotion,
                    contentDescription = stringResource(R.string.add_to_highlights_action),
                    tint = palette.actionBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (onShareToStory == null) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesomeMotion,
                contentDescription = "Open story highlight",
                tint = palette.mutedInk,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProfileMetric(count: String, label: String) {
    val palette = PixgramTheme.palette
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedInk
        )
    }
}

@Composable
private fun ProfileSubTab(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.ink else palette.mutedInk,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) palette.ink else palette.mutedInk
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) palette.ink else palette.canvas)
        )
    }
}
