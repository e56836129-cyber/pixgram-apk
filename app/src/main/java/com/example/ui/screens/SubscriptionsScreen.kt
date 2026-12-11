package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.CreatorSpotlight
import com.example.data.model.FeedPost
import com.example.data.model.SubscriptionItem
import com.example.ui.components.FeedPostCard
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.NotificationStatusCard
import com.example.ui.components.PixgramMediaImage
import com.example.ui.theme.PixgramTheme

@Composable
fun SubscriptionsScreen(
    currentUserId: String,
    subscriptions: List<SubscriptionItem>,
    allPosts: List<FeedPost>,
    selectedCreatorFilter: String?,
    onSelectCreatorFilter: (String?) -> Unit,
    onToggleSubscribeCreator: (CreatorSpotlight, Boolean) -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onShareToStory: (FeedPost) -> Unit = {},
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit = {},
    onToggleDownload: (FeedPost) -> Unit = {},
    onToggleSubscribePost: (FeedPost) -> Unit,
    onCreatorClick: (handle: String, name: String, avatarKey: String) -> Unit = { _, _, _ -> },
    pushNotificationsEnabled: Boolean = false,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    onRepostPost: ((FeedPost, String) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val subscribedHandles = remember(subscriptions) {
        subscriptions.map { it.creatorHandle }.toSet()
    }

    val subscribedPosts = remember(allPosts, subscribedHandles, selectedCreatorFilter) {
        allPosts.filter { post ->
            val inSubs = subscribedHandles.contains(post.authorHandle)
            val matchesFilter = selectedCreatorFilter == null || post.authorHandle == selectedCreatorFilter
            inSubs && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.subscriptions_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.ink
            )
            Spacer(modifier = Modifier.weight(1f))
            if (selectedCreatorFilter != null) {
                Text(
                    text = "Show all",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.actionBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectCreatorFilter(null) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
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
                contentPadding = PaddingValues(bottom = 16.dp + LocalPixgramBottomBarPadding.current)
            ) {
                item(key = "subscriptions_notifications_card") {
                    NotificationStatusCard(
                        pushNotificationsEnabled = pushNotificationsEnabled,
                        onSetPushNotificationsEnabled = onSetPushNotificationsEnabled,
                        showTestAndSystemActions = false,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }

                if (subscriptions.isNotEmpty()) {
                    item(key = "subscriptions_strip") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(subscriptions.distinctBy { it.creatorHandle }, key = { it.creatorHandle }) { sub ->
                                val isSelected = selectedCreatorFilter == sub.creatorHandle
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clickable { onSelectCreatorFilter(sub.creatorHandle) }
                                        .testTag("sub_filter_${sub.creatorHandle}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.5.dp,
                                                color = if (isSelected) palette.ink else palette.hairline,
                                                shape = CircleShape
                                            )
                                            .padding(3.dp)
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = sub.avatarKey,
                                            contentDescription = sub.creatorName,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = sub.creatorHandle,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }
                }

                // Discover Creators Card Strip
                item(key = "discover_creators") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.discover_creators),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(StarterShowcase.creators, key = { it.handle }) { creator ->
                                val isFollowing = subscribedHandles.contains(creator.handle)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceElevated,
                                    modifier = Modifier
                                        .width(156.dp)
                                        .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .clickable {
                                                onCreatorClick(creator.handle, creator.displayName, creator.avatarKey)
                                            }
                                            .padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = creator.avatarKey,
                                            contentDescription = creator.displayName,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = creator.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "@${creator.handle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isFollowing) palette.canvas else palette.ink,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .border(
                                                    width = if (isFollowing) 1.dp else 0.dp,
                                                    color = palette.hairline,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onToggleSubscribeCreator(creator, isFollowing) }
                                                .testTag("discover_follow_${creator.handle}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isFollowing) {
                                                        stringResource(R.string.following_action)
                                                    } else {
                                                        stringResource(R.string.follow_action)
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isFollowing) palette.ink else palette.canvas
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                }

                if (subscribedPosts.isEmpty()) {
                    item(key = "subs_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 28.dp, vertical = 42.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.subscriptions_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedInk
                            )
                        }
                    }
                } else {
                    items(subscribedPosts.distinctBy { it.id }, key = { it.id }) { post ->
                        FeedPostCard(
                            post = post,
                            isOwnPost = post.authorId == currentUserId,
                            onDoubleTapLike = { onDoubleTapLike(post) },
                            onToggleLike = { onToggleLike(post) },
                            onOpenComments = { onOpenComments(post) },
                            onShare = { onSharePost(post) },
                            onShareToStory = { onShareToStory(post) },
                            onRepost = onRepostPost?.let { handler -> { note -> handler(post, note) } },
                            onRequestSignIn = onRequestSignIn,
                            onToggleBookmark = { onToggleBookmark(post) },
                            onToggleWatchLater = { onToggleWatchLater(post) },
                            onToggleDownload = { onToggleDownload(post) },
                            onToggleSubscribe = { onToggleSubscribePost(post) },
                            onCreatorClick = {
                                onCreatorClick(post.authorHandle, post.authorName, post.authorAvatarKey)
                            }
                        )
                    }
                }
            }
        }
    }
}
