package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.LoginDeviceSession
import com.example.data.local.PixgramPlatformKind
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.PixgramVideoPlayer
import com.example.ui.components.formatCount

private enum class SmartTvChannel(val label: String) {
    FOR_YOU("For You"),
    SHORTS_TV("Shorts TV"),
    WATCH_LATER("Watch Later"),
    PAIR_AND_REMOTE("TV Pairing & Remote")
}

private val TvCanvas = Color(0xFF0A0C12)
private val TvSurface = Color(0xFF151923)
private val TvSurfaceFocused = Color(0xFF1F2636)
private val TvAccent = Color(0xFF6EA8FE)
private val TvTextPrimary = Color(0xFFF6F8FC)
private val TvTextMuted = Color(0xFFA2ACC2)
private val TvHairline = Color(0xFF283042)

@Composable
fun PixgramSmartTvScreen(
    feedPosts: List<FeedPost>,
    shortsPosts: List<FeedPost>,
    tvAutoplayEnabled: Boolean,
    onSetTvAutoplayEnabled: (Boolean) -> Unit,
    linkedTvSessions: List<LoginDeviceSession>,
    onPairSmartTv: (tvName: String, pairingCode: String) -> Unit,
    onDisconnectTvSession: (String) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedChannel by remember { mutableStateOf(SmartTvChannel.FOR_YOU) }
    val allPlayableItems = remember(feedPosts, shortsPosts) {
        (shortsPosts + feedPosts).distinctBy { it.id }
    }
    val channelItems = remember(selectedChannel, allPlayableItems, shortsPosts, feedPosts) {
        when (selectedChannel) {
            SmartTvChannel.FOR_YOU -> allPlayableItems
            SmartTvChannel.SHORTS_TV -> shortsPosts.ifEmpty { allPlayableItems }
            SmartTvChannel.WATCH_LATER -> allPlayableItems.filter { it.isWatchLater }.ifEmpty { allPlayableItems }
            SmartTvChannel.PAIR_AND_REMOTE -> allPlayableItems
        }
    }

    var activeIndex by remember(selectedChannel, channelItems.size) {
        mutableIntStateOf(0)
    }
    val safeIndex = activeIndex.coerceIn(0, (channelItems.size - 1).coerceAtLeast(0))
    val activePost = channelItems.getOrNull(safeIndex)

    var tvDeviceName by remember { mutableStateOf("Living Room Google TV") }
    var tvPairCode by remember {
        mutableStateOf(AccountPreferencesStore.generatePlatformPairingCode(PixgramPlatformKind.SMART_TV))
    }
    var tvStatusBanner by remember { mutableStateOf<String?>(null) }

    val stepPrevious: () -> Unit = {
        if (channelItems.isNotEmpty()) {
            activeIndex = if (safeIndex <= 0) channelItems.lastIndex else safeIndex - 1
        }
    }
    val stepNext: () -> Unit = {
        if (channelItems.isNotEmpty()) {
            activeIndex = if (safeIndex >= channelItems.lastIndex) 0 else safeIndex + 1
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.MediaNext, Key.ChannelUp -> {
                            stepNext()
                            true
                        }
                        Key.MediaPrevious, Key.ChannelDown -> {
                            stepPrevious()
                            true
                        }
                        else -> false
                    }
                } else false
            },
        color = TvCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // 10-Foot TV Header & Channels
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("smart_tv_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.smart_tv_exit_action),
                        tint = TvTextPrimary
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Tv,
                    contentDescription = null,
                    tint = TvAccent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pixgram_smart_tv_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TvTextPrimary
                    )
                    Text(
                        text = if (linkedTvSessions.isNotEmpty()) {
                            "${linkedTvSessions.size} TV paired • 10-foot Leanback mode"
                        } else {
                            "10-foot Theater & Living Room TV Companion"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TvTextMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.smart_tv_autoplay_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = TvTextMuted
                    )
                    Switch(
                        checked = tvAutoplayEnabled,
                        onCheckedChange = onSetTvAutoplayEnabled,
                        modifier = Modifier.testTag("smart_tv_autoplay_switch")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartTvChannel.entries.forEach { channel ->
                    FilterChip(
                        selected = selectedChannel == channel,
                        onClick = { selectedChannel = channel },
                        label = {
                            Text(
                                text = channel.label,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = TvSurface,
                            labelColor = TvTextMuted,
                            selectedContainerColor = TvAccent,
                            selectedLabelColor = TvCanvas
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedChannel == channel,
                            borderColor = TvHairline
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("smart_tv_channel_${channel.name.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!tvStatusBanner.isNullOrBlank()) {
                    item(key = "tv_status_banner") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TvAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, TvAccent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = TvAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tvStatusBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TvTextPrimary
                                )
                            }
                        }
                    }
                }

                if (selectedChannel != SmartTvChannel.PAIR_AND_REMOTE && activePost != null) {
                    item(key = "tv_theater_stage") {
                        TvTheaterStageCard(
                            post = activePost,
                            tvAutoplayEnabled = tvAutoplayEnabled,
                            onPrevious = stepPrevious,
                            onNext = stepNext,
                            onToggleLike = { onToggleLike(activePost) },
                            onToggleBookmark = { onToggleBookmark(activePost) },
                            onToggleWatchLater = { onToggleWatchLater(activePost) }
                        )
                    }

                    item(key = "tv_channel_shelf") {
                        Text(
                            text = "${selectedChannel.label} Queue (${channelItems.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TvTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(channelItems, key = { it.id }) { item ->
                                val idx = channelItems.indexOfFirst { it.id == item.id }
                                val isSelected = idx == safeIndex
                                var isFocused by remember { mutableStateOf(false) }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isFocused || isSelected) TvSurfaceFocused else TvSurface,
                                    border = BorderStroke(
                                        width = if (isFocused || isSelected) 2.dp else 1.dp,
                                        color = if (isFocused || isSelected) TvAccent else TvHairline
                                    ),
                                    modifier = Modifier
                                        .width(210.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .focusable()
                                        .clickable {
                                            if (idx >= 0) activeIndex = idx
                                        }
                                        .testTag("smart_tv_tile_${item.id}")
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(118.dp)
                                                .background(Color.Black)
                                        ) {
                                            PixgramMediaImage(
                                                imageKey = item.imageKey,
                                                contentDescription = item.caption,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (item.isVideoPost) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .size(38.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.PlayArrow,
                                                            contentDescription = null,
                                                            tint = TvTextPrimary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "@${item.authorHandle}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = TvTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.caption.ifBlank { "Pixgram TV" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TvTextMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "tv_pairing_and_remote") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = TvSurface,
                        border = BorderStroke(1.dp, TvHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LiveTv,
                                    contentDescription = null,
                                    tint = TvAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.smart_tv_remote_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TvTextPrimary
                                    )
                                    Text(
                                        text = "Control queue & link Android TV, Google TV, Samsung, LG or Apple TV.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TvTextMuted
                                    )
                                }
                            }

                            if (activePost != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = stepPrevious,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TvTextPrimary),
                                        border = BorderStroke(1.dp, TvHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("smart_tv_remote_prev_button")
                                    ) {
                                        Icon(Icons.Filled.SkipPrevious, contentDescription = null)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Prev")
                                    }
                                    Button(
                                        onClick = {
                                            tvStatusBanner = "Playing @${activePost.authorHandle} on Smart TV."
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TvAccent,
                                            contentColor = TvCanvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("smart_tv_remote_cast_button")
                                    ) {
                                        Icon(Icons.Outlined.CastConnected, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cast Now")
                                    }
                                    OutlinedButton(
                                        onClick = stepNext,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TvTextPrimary),
                                        border = BorderStroke(1.dp, TvHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("smart_tv_remote_next_button")
                                    ) {
                                        Text("Next")
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Filled.SkipNext, contentDescription = null)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "Living Room Google TV",
                                    "Samsung QLED TV",
                                    "LG OLED webOS",
                                    "Apple TV 4K"
                                ).forEach { tvPreset ->
                                    FilterChip(
                                        selected = tvDeviceName == tvPreset,
                                        onClick = { tvDeviceName = tvPreset },
                                        label = { Text(tvPreset) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = TvCanvas,
                                            labelColor = TvTextMuted,
                                            selectedContainerColor = TvAccent.copy(alpha = 0.22f),
                                            selectedLabelColor = TvTextPrimary
                                        )
                                    )
                                }
                            }

                            val tvFieldColors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TvTextPrimary,
                                unfocusedTextColor = TvTextPrimary,
                                focusedBorderColor = TvAccent,
                                unfocusedBorderColor = TvHairline,
                                focusedLabelColor = TvAccent,
                                unfocusedLabelColor = TvTextMuted
                            )
                            OutlinedTextField(
                                value = tvDeviceName,
                                onValueChange = { tvDeviceName = it },
                                label = { Text("Smart TV name") },
                                singleLine = true,
                                colors = tvFieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("smart_tv_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = tvPairCode,
                                    onValueChange = { tvPairCode = it.uppercase().take(12) },
                                    label = { Text("TV link code") },
                                    singleLine = true,
                                    colors = tvFieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("smart_tv_pair_code_input")
                                )
                                OutlinedButton(
                                    onClick = {
                                        tvPairCode = AccountPreferencesStore.generatePlatformPairingCode(
                                            PixgramPlatformKind.SMART_TV
                                        )
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TvTextPrimary),
                                    border = BorderStroke(1.dp, TvHairline),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("smart_tv_new_code_button")
                                ) {
                                    Text(stringResource(R.string.web_generate_code_action))
                                }
                            }
                            Button(
                                onClick = {
                                    if (!AccountPreferencesStore.isValidPairingCode(tvPairCode)) {
                                        tvStatusBanner = "Enter a valid 6+ character TV code."
                                    } else {
                                        onPairSmartTv(tvDeviceName, tvPairCode)
                                        tvStatusBanner = "Paired $tvDeviceName with Pixgram Smart TV."
                                        tvPairCode = AccountPreferencesStore.generatePlatformPairingCode(
                                            PixgramPlatformKind.SMART_TV
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TvAccent,
                                    contentColor = TvCanvas
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("smart_tv_pair_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.smart_tv_pair_action),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (linkedTvSessions.isNotEmpty()) {
                    item(key = "tv_paired_list_header") {
                        Text(
                            text = "Paired Smart TVs (${linkedTvSessions.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TvTextPrimary
                        )
                    }
                    items(linkedTvSessions, key = { it.sessionId }) { session ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TvSurface,
                            border = BorderStroke(1.dp, TvHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tv,
                                    contentDescription = null,
                                    tint = TvAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.deviceName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TvTextPrimary
                                    )
                                    Text(
                                        text = session.platformLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TvTextMuted
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onDisconnectTvSession(session.sessionId)
                                        tvStatusBanner = "Unlinked ${session.deviceName}."
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("smart_tv_unlink_${session.sessionId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                        contentDescription = null,
                                        tint = Color(0xFFFF7B7B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Unlink", color = Color(0xFFFF7B7B))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvTheaterStageCard(
    post: FeedPost,
    tvAutoplayEnabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleWatchLater: () -> Unit
) {
    val isDirectVideo = post.videoUrl.isNotBlank() && post.externalSource !in setOf(
        PostItem.SOURCE_YOUTUBE,
        PostItem.SOURCE_INSTAGRAM,
        PostItem.SOURCE_TIKTOK,
        PostItem.SOURCE_FACEBOOK
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = TvSurface,
        border = BorderStroke(1.dp, TvHairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_tv_theater_stage")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                if (isDirectVideo) {
                    PixgramVideoPlayer(
                        videoUriString = post.videoUrl,
                        posterImageKey = post.imageKey,
                        contentDescription = post.caption,
                        isActive = tvAutoplayEnabled,
                        externalFallbackUrl = post.externalUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    PixgramMediaImage(
                        imageKey = post.imageKey,
                        contentDescription = post.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (post.mediaType == PostItem.MEDIA_SHORT) "PIXGRAM SHORTS TV" else "PIXGRAM TV",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TvTextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${post.authorHandle} • ${post.authorName}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TvTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = post.caption.ifBlank { "Streaming on Pixgram Smart TV" },
                            style = MaterialTheme.typography.bodySmall,
                            color = TvTextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tv_stage_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous",
                            tint = TvTextPrimary
                        )
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tv_stage_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            tint = TvTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = onToggleLike,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tv_like_button")
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_like_post),
                            tint = if (post.isLiked) Color(0xFFFF5C8A) else TvTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(formatCount(post.likesCount), color = TvTextPrimary)
                    }
                    IconButton(
                        onClick = onToggleWatchLater,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tv_watch_later_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WatchLater,
                            contentDescription = stringResource(R.string.watch_later_action),
                            tint = if (post.isWatchLater) TvAccent else TvTextPrimary
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("smart_tv_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (post.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_bookmark_post),
                            tint = if (post.isBookmarked) TvAccent else TvTextPrimary
                        )
                    }
                }
            }
        }
    }
}
