package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.FeedPost
import com.example.data.model.NoteBubble
import com.example.data.model.PostItem
import com.example.data.model.StoryCircle
import com.example.data.model.UserProfile
import com.example.ui.components.FeedPostCard
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.Mar10DayBannerCard
import com.example.ui.components.NotesTray
import com.example.ui.components.NotificationStatusCard
import com.example.ui.components.StoriesTray
import com.example.ui.components.rememberSystemNotificationPermissionState
import com.example.ui.theme.BrandWordmarkStyle
import com.example.ui.theme.PixgramTheme

enum class HomeMediaFilter {
    ALL,
    PHOTOS,
    VIDEOS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    currentUserId: String,
    profile: UserProfile?,
    posts: List<FeedPost>,
    stories: List<StoryCircle>,
    searchQuery: String,
    isIncognito: Boolean,
    hasUnreadActivity: Boolean,
    pushNotificationsEnabled: Boolean = false,
    notificationPromptDismissed: Boolean = false,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    onDismissNotificationPrompt: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenActivityTab: () -> Unit,
    onStoryClick: (StoryCircle) -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onShareToStory: (FeedPost) -> Unit = {},
    onRepostPost: (FeedPost, String) -> Unit = { _, _ -> },
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit,
    onToggleDownload: (FeedPost) -> Unit,
    onToggleSubscribe: (FeedPost) -> Unit,
    onRecordWatchHistory: (FeedPost) -> Unit,
    onCreatorClick: (FeedPost) -> Unit = {},
    onDeletePost: (String) -> Unit,
    isRefreshing: Boolean = false,
    feedErrorMessage: String? = null,
    onRefreshFeed: () -> Unit = {},
    onRetryFeed: () -> Unit = {},
    onDismissFeedError: () -> Unit = {},
    onRequestSignIn: (() -> Unit)? = null,
    notes: List<NoteBubble> = emptyList(),
    ownNote: NoteBubble? = null,
    onAddOrEditNote: () -> Unit = {},
    onNoteClick: (NoteBubble) -> Unit = {},
    mar10Coins: Int = 0,
    onTapMar10Coin: () -> Unit = {},
    onOpenMar10Hub: () -> Unit = {},
    onOpenSmartTv: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val systemNotificationsAllowed = rememberSystemNotificationPermissionState()
    val isPushAllowed = systemNotificationsAllowed && pushNotificationsEnabled
    var selectedFilter by remember { mutableStateOf(HomeMediaFilter.ALL) }
    val pullToRefreshState = rememberPullToRefreshState()

    val filteredPosts = remember(posts, searchQuery, selectedFilter) {
        val byQuery = if (searchQuery.isBlank()) {
            posts
        } else {
            val q = searchQuery.trim().lowercase()
            posts.filter {
                it.authorHandle.lowercase().contains(q) ||
                    it.authorName.lowercase().contains(q) ||
                    it.caption.lowercase().contains(q) ||
                    it.location.lowercase().contains(q)
            }
        }
        when (selectedFilter) {
            HomeMediaFilter.ALL -> byQuery
            HomeMediaFilter.PHOTOS -> byQuery.filter { it.mediaType == PostItem.MEDIA_PHOTO }
            HomeMediaFilter.VIDEOS -> byQuery.filter { it.isVideoPost }
        }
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

        // Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = BrandWordmarkStyle,
                color = palette.ink
            )

            Spacer(modifier = Modifier.weight(1f))

            if (onOpenSmartTv != null) {
                IconButton(
                    onClick = onOpenSmartTv,
                    modifier = Modifier.testTag("home_smart_tv_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tv,
                        contentDescription = stringResource(R.string.pixgram_smart_tv_title),
                        tint = palette.ink
                    )
                }
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = palette.ink
                )
            }

            IconButton(
                onClick = onOpenCreatePost,
                modifier = Modifier.testTag("home_create_post_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddBox,
                    contentDescription = stringResource(R.string.cd_create_post),
                    tint = palette.ink
                )
            }

            IconButton(
                onClick = onOpenActivityTab,
                modifier = Modifier.testTag("home_activity_button")
            ) {
                Box {
                    Icon(
                        imageVector = if (isPushAllowed) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
                        contentDescription = if (isPushAllowed) {
                            stringResource(R.string.push_notifications_allowed)
                        } else {
                            stringResource(R.string.allow_notifications_title)
                        },
                        tint = if (isPushAllowed) palette.actionBlue else palette.ink
                    )
                    if (hasUnreadActivity || !isPushAllowed) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = 1.dp, y = (-1).dp)
                                .clip(CircleShape)
                                .background(palette.badgeRed)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_accounts_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = stringResource(R.string.switch_accounts_title),
                    tint = palette.ink
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshFeed,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    containerColor = palette.surfaceElevated,
                    color = palette.ink,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .testTag("home_feed_list"),
                contentPadding = PaddingValues(bottom = 16.dp + LocalPixgramBottomBarPadding.current)
            ) {
                if (searchQuery.isBlank()) {
                    item(key = "notes_tray") {
                        NotesTray(
                            avatarKey = profile?.avatarKey ?: "",
                            ownNote = ownNote,
                            notes = notes,
                            onAddOrEditOwnNote = onAddOrEditNote,
                            onNoteClick = onNoteClick
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                    item(key = "stories_tray") {
                        StoriesTray(
                            userHandle = profile?.username ?: stringResource(R.string.your_story),
                            userAvatarKey = profile?.avatarKey ?: "",
                            stories = stories,
                            onAddStoryClick = onOpenCreateStory,
                            onStoryClick = onStoryClick
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                    item(key = "mar10_celebration_banner") {
                        Mar10DayBannerCard(
                            coinCount = mar10Coins,
                            onTapCoin = onTapMar10Coin,
                            onOpenHub = onOpenMar10Hub,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                    item(key = "media_filter_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = selectedFilter == HomeMediaFilter.ALL,
                                onClick = { selectedFilter = HomeMediaFilter.ALL },
                                label = { Text(stringResource(R.string.filter_all)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.ink,
                                    selectedLabelColor = palette.canvas
                                ),
                                modifier = Modifier.testTag("home_filter_all")
                            )
                            FilterChip(
                                selected = selectedFilter == HomeMediaFilter.PHOTOS,
                                onClick = { selectedFilter = HomeMediaFilter.PHOTOS },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(stringResource(R.string.filter_photos)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.ink,
                                    selectedLabelColor = palette.canvas,
                                    selectedLeadingIconColor = palette.canvas
                                ),
                                modifier = Modifier.testTag("home_filter_photos")
                            )
                            FilterChip(
                                selected = selectedFilter == HomeMediaFilter.VIDEOS,
                                onClick = { selectedFilter = HomeMediaFilter.VIDEOS },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.SmartDisplay,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(stringResource(R.string.filter_videos)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.ink,
                                    selectedLabelColor = palette.canvas,
                                    selectedLeadingIconColor = palette.canvas
                                ),
                                modifier = Modifier.testTag("home_filter_videos")
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                    if (!notificationPromptDismissed) {
                        item(key = "home_notification_prompt") {
                            NotificationStatusCard(
                                pushNotificationsEnabled = pushNotificationsEnabled,
                                onSetPushNotificationsEnabled = onSetPushNotificationsEnabled,
                                onDismissCard = onDismissNotificationPrompt,
                                showTestAndSystemActions = isPushAllowed,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }
                    if (feedErrorMessage != null) {
                        item(key = "home_feed_sync_error") {
                            FeedRefreshErrorBanner(
                                message = feedErrorMessage,
                                onRetry = onRetryFeed,
                                onDismiss = onDismissFeedError,
                                onSignIn = onRequestSignIn,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }
                }

                if (filteredPosts.isEmpty()) {
                    item(key = "empty_search") {
                        NoResultsEmptyState(
                            subtitle = "Try searching another creator handle or location."
                        )
                    }
                } else {
                    items(filteredPosts.distinctBy { it.id }, key = { it.id }) { post ->
                        FeedPostCard(
                            post = post,
                            isOwnPost = post.authorId == currentUserId,
                            onDoubleTapLike = {
                                onRecordWatchHistory(post)
                                onDoubleTapLike(post)
                            },
                            onToggleLike = {
                                onRecordWatchHistory(post)
                                onToggleLike(post)
                            },
                            onOpenComments = {
                                onRecordWatchHistory(post)
                                onOpenComments(post)
                            },
                            onShare = { onSharePost(post) },
                            onShareToStory = { onShareToStory(post) },
                            onRepost = { note -> onRepostPost(post, note) },
                            onToggleBookmark = { onToggleBookmark(post) },
                            onToggleWatchLater = { onToggleWatchLater(post) },
                            onToggleDownload = { onToggleDownload(post) },
                            onToggleSubscribe = { onToggleSubscribe(post) },
                            onCreatorClick = { onCreatorClick(post) },
                            onDeletePost = if (post.authorId == currentUserId) {
                                { onDeletePost(post.id) }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeGuestScreen(
    isIncognito: Boolean,
    pushNotificationsEnabled: Boolean = false,
    notificationPromptDismissed: Boolean = false,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    onDismissNotificationPrompt: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShorts: () -> Unit,
    onRequestSignIn: () -> Unit,
    onCreateAccount: () -> Unit = {},
    onOpenSignInPage: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    feedErrorMessage: String? = null,
    onRefreshFeed: () -> Unit = {},
    onRetryFeed: () -> Unit = {},
    onDismissFeedError: () -> Unit = {},
    notes: List<NoteBubble> = StarterShowcase.starterNotes,
    onAddOrEditNote: () -> Unit = onRequestSignIn,
    onNoteClick: (NoteBubble) -> Unit = {},
    mar10Coins: Int = 0,
    onTapMar10Coin: () -> Unit = {},
    onOpenMar10Hub: () -> Unit = {},
    onOpenSmartTv: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val systemNotificationsAllowed = rememberSystemNotificationPermissionState()
    val isPushAllowed = systemNotificationsAllowed && pushNotificationsEnabled
    val pullToRefreshState = rememberPullToRefreshState()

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
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = BrandWordmarkStyle,
                color = palette.ink
            )
            Spacer(modifier = Modifier.weight(1f))
            if (onOpenSmartTv != null) {
                IconButton(
                    onClick = onOpenSmartTv,
                    modifier = Modifier.testTag("guest_home_smart_tv_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tv,
                        contentDescription = stringResource(R.string.pixgram_smart_tv_title),
                        tint = palette.ink
                    )
                }
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Icon(
                    imageVector = if (isPushAllowed) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
                    contentDescription = stringResource(R.string.notifications_title),
                    tint = palette.ink
                )
            }
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = palette.ink
                )
            }
            IconButton(
                onClick = onRequestSignIn,
                modifier = Modifier.testTag("home_create_post_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddBox,
                    contentDescription = stringResource(R.string.cd_create_post),
                    tint = palette.ink
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_accounts_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountCircle,
                    contentDescription = stringResource(R.string.switch_accounts_title),
                    tint = palette.ink
                )
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefreshFeed,
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    containerColor = palette.surfaceElevated,
                    color = palette.ink,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = LocalPixgramBottomBarPadding.current),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.widthIn(max = 600.dp)) {
                    Column {
                        NotesTray(
                            avatarKey = StarterShowcase.ASSET_COFFEE,
                            ownNote = null,
                            notes = notes,
                            onAddOrEditOwnNote = onAddOrEditNote,
                            onNoteClick = onNoteClick
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        Mar10DayBannerCard(
                            coinCount = mar10Coins,
                            onTapCoin = onTapMar10Coin,
                            onOpenHub = onOpenMar10Hub,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                }
                if (!notificationPromptDismissed || isPushAllowed) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        NotificationStatusCard(
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            onSetPushNotificationsEnabled = onSetPushNotificationsEnabled,
                            onDismissCard = if (!isPushAllowed) onDismissNotificationPrompt else null,
                            showTestAndSystemActions = isPushAllowed,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }
                }

                if (feedErrorMessage != null) {
                    FeedRefreshErrorBanner(
                        message = feedErrorMessage,
                        onRetry = onRetryFeed,
                        onDismiss = onDismissFeedError,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                NoResultsEmptyState(
                    subtitle = stringResource(R.string.home_no_results_subtitle),
                    actionContent = {
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onOpenShorts,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("guest_explore_shorts_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.explore_shorts),
                                    color = palette.ink
                                )
                            }
                            Button(
                                onClick = onRequestSignIn,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.ink,
                                    contentColor = palette.canvas
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("guest_home_sign_in_button")
                            ) {
                                Text(text = stringResource(R.string.sign_in_with_google))
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (onOpenSignInPage != null) {
                                OutlinedButton(
                                    onClick = onOpenSignInPage,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("guest_sign_in_page_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.sign_in_page_action),
                                        color = palette.ink
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onCreateAccount,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("guest_create_account_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.create_account_action),
                                    color = palette.ink
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FeedRefreshErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val needsSignInAction = onSignIn != null && message.contains("sign in", ignoreCase = true)
    Surface(
        color = palette.surfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, palette.hairline),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("home_feed_sync_error_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.badgeRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = palette.badgeRed,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.feed_sync_offline_notice),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk
                )
            }
            if (needsSignInAction) {
                TextButton(
                    onClick = { onSignIn?.invoke() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_feed_sign_in_button")
                ) {
                    Text(
                        text = stringResource(R.string.sign_in_page_action),
                        color = palette.actionBlue
                    )
                }
            }
            TextButton(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("home_feed_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.retry_action),
                    color = palette.actionBlue
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_feed_dismiss_error_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = palette.mutedInk
                )
            }
        }
    }
}

@Composable
private fun NoResultsEmptyState(
    subtitle: String,
    actionContent: (@Composable () -> Unit)? = null
) {
    val palette = PixgramTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(palette.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.mutedInk,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.no_results_found),
            style = MaterialTheme.typography.titleMedium,
            color = palette.ink
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedInk,
            textAlign = TextAlign.Center
        )
        actionContent?.invoke()
    }
}
