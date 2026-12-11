package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FeedPost
import com.example.data.model.SearchHistoryItem
import com.example.data.social.SocialImportPlatform
import com.example.ui.components.FeedPostCard
import com.example.ui.components.PixgramMediaImage
import com.example.ui.theme.PixgramTheme

@Composable
fun SearchScreen(
    currentUserId: String,
    initialQuery: String,
    isIncognito: Boolean,
    allPosts: List<FeedPost>,
    searchHistory: List<SearchHistoryItem>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onDoubleTapLike: (FeedPost) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onSharePost: (FeedPost) -> Unit,
    onShareToStory: (FeedPost) -> Unit = {},
    onToggleBookmark: (FeedPost) -> Unit,
    onToggleWatchLater: (FeedPost) -> Unit,
    onToggleDownload: (FeedPost) -> Unit,
    onToggleSubscribe: (FeedPost) -> Unit,
    onRecordWatchHistory: (FeedPost) -> Unit,
    onCreatorClick: (handle: String, name: String, avatarKey: String) -> Unit = { _, _, _ -> },
    onDeletePost: (String) -> Unit,
    onBack: () -> Unit,
    extraProfiles: List<SearchProfileItem> = emptyList(),
    onOpenYouTubeLink: ((String) -> Unit)? = null,
    onOpenSocialLink: ((String, SocialImportPlatform) -> Unit)? = null,
    onRepostPost: ((FeedPost, String) -> Unit)? = null,
    onRequestSignIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = PixgramTheme.palette
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboardManager = LocalClipboardManager.current
    val focusRequester = remember { FocusRequester() }
    var submittedSearch by remember(initialQuery) { mutableStateOf(initialQuery.isNotBlank()) }
    var filterState by remember { mutableStateOf(SearchFilterState()) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var clipboardFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            submittedSearch = true
        }
    }

    val allSearchProfiles = remember(allPosts, extraProfiles) {
        SearchFilterEngine.buildSearchProfiles(
            allPosts = allPosts,
            extraProfiles = extraProfiles
        )
    }

    val parsedUserQuery = remember(initialQuery) {
        SearchFilterEngine.parseUserQuery(initialQuery)
    }

    val detectedMediaLink = remember(initialQuery) {
        SearchFilterEngine.detectMediaLink(initialQuery)
    }

    val shouldShowResults = submittedSearch || initialQuery.isNotBlank() || !filterState.isDefault || detectedMediaLink != null

    val pasteLinkFromClipboard: () -> Unit = {
        val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
        if (clipText.isNotEmpty()) {
            clipboardFeedback = null
            onQueryChange(clipText)
            submittedSearch = true
        } else {
            clipboardFeedback = "Copy a YouTube or Instagram link first, then tap Paste link."
        }
    }

    val openDetectedLink: (DetectedSearchLink) -> Unit = { link ->
        keyboardController?.hide()
        when (link.platform) {
            SearchDetectedPlatform.YOUTUBE -> onOpenYouTubeLink?.invoke(link.normalizedUrl)
            SearchDetectedPlatform.INSTAGRAM -> onOpenSocialLink?.invoke(link.normalizedUrl, SocialImportPlatform.INSTAGRAM)
            SearchDetectedPlatform.TIKTOK -> onOpenSocialLink?.invoke(link.normalizedUrl, SocialImportPlatform.TIKTOK)
            SearchDetectedPlatform.FACEBOOK -> onOpenSocialLink?.invoke(link.normalizedUrl, SocialImportPlatform.FACEBOOK)
        }
    }

    val matchingProfiles = remember(allSearchProfiles, initialQuery, filterState, shouldShowResults) {
        if (!shouldShowResults) emptyList()
        else SearchFilterEngine.filterProfiles(allSearchProfiles, initialQuery, filterState)
    }

    val showDirectUserRouteCard = remember(parsedUserQuery, matchingProfiles, filterState, shouldShowResults) {
        shouldShowResults &&
            (filterState.type == SearchResultType.ALL || filterState.type == SearchResultType.PROFILE) &&
            parsedUserQuery.explicitHandle.isNotBlank() &&
            matchingProfiles.none { it.handle.equals(parsedUserQuery.explicitHandle, ignoreCase = true) }
    }

    val filteredPosts = remember(allPosts, initialQuery, filterState, shouldShowResults) {
        if (!shouldShowResults) emptyList()
        else SearchFilterEngine.filterPosts(allPosts, initialQuery, filterState)
    }

    val matchingHistory = remember(searchHistory, initialQuery) {
        val q = initialQuery.trim().lowercase()
        if (q.isEmpty()) {
            searchHistory
        } else {
            searchHistory.filter { it.queryText.lowercase().contains(q) }
        }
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
        ) {
            if (isIncognito) {
                IncognitoStatusStrip()
            }

            // Search Top Bar (Back + Pill Input + Circular Mic + Search filters button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("search_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (initialQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_pixgram_user_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = initialQuery,
                                onValueChange = {
                                    clipboardFeedback = null
                                    onQueryChange(it)
                                    submittedSearch = it.isNotBlank()
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                                cursorBrush = SolidColor(palette.ink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        keyboardController?.hide()
                                        submittedSearch = true
                                        onSubmitSearch(initialQuery)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("search_page_input")
                            )
                        }

                        if (initialQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onQueryChange("")
                                    submittedSearch = false
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("search_clear_input_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    tint = palette.mutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenVoiceSearch)
                        .testTag("search_voice_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = palette.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        shape = CircleShape,
                        color = if (!filterState.isDefault) {
                            palette.actionBlue.copy(alpha = 0.14f)
                        } else {
                            palette.surfaceElevated
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable {
                                keyboardController?.hide()
                                showFiltersDialog = true
                            }
                            .testTag("search_filters_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.cd_search_filters),
                                tint = if (!filterState.isDefault) palette.actionBlue else palette.ink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (filterState.activeCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = palette.actionBlue,
                            modifier = Modifier.size(16.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${filterState.activeCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Quick Search Filters strip (Filters dialog trigger + Type: All / Profile / Photos / Videos)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (!filterState.isDefault) palette.actionBlue.copy(alpha = 0.12f) else palette.surfaceElevated,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!filterState.isDefault) palette.actionBlue else palette.hairline
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            keyboardController?.hide()
                            showFiltersDialog = true
                        }
                        .testTag("search_filters_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = if (!filterState.isDefault) palette.actionBlue else palette.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (filterState.activeCount > 0) {
                                "${stringResource(R.string.search_filters_title)} (${filterState.activeCount})"
                            } else {
                                stringResource(R.string.search_filters_title)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!filterState.isDefault) palette.actionBlue else palette.ink
                        )
                    }
                }

                if (onOpenYouTubeLink != null || onOpenSocialLink != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = pasteLinkFromClipboard)
                            .testTag("search_paste_link_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentPaste,
                                contentDescription = stringResource(R.string.search_paste_link_action),
                                tint = palette.ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.search_paste_link_action),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                        }
                    }
                }

                SearchResultType.entries.forEach { resultType ->
                    val selected = filterState.type == resultType
                    FilterChip(
                        selected = selected,
                        onClick = {
                            filterState = filterState.copy(type = resultType)
                            if (resultType != SearchResultType.ALL || initialQuery.isNotBlank()) {
                                submittedSearch = true
                            }
                        },
                        leadingIcon = when (resultType) {
                            SearchResultType.PROFILE -> {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            SearchResultType.PHOTOS -> {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            SearchResultType.VIDEOS -> {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.SmartDisplay,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            SearchResultType.ALL -> null
                        },
                        label = { Text(resultType.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier.testTag("quick_filter_${resultType.name.lowercase()}")
                    )
                }

                if (!filterState.isDefault) {
                    TextButton(
                        onClick = { filterState = SearchFilterState() },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("quick_filter_reset")
                    ) {
                        Text(
                            text = stringResource(R.string.filter_reset_action),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.actionBlue
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (!shouldShowResults) {
                    // Search History List
                    if (matchingHistory.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = palette.mutedInk,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.search_pixgram_user_hint),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Type /u/username to jump to a profile, or paste a YouTube or Instagram URL.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                textAlign = TextAlign.Center
                            )
                            if (onOpenYouTubeLink != null || onOpenSocialLink != null) {
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = pasteLinkFromClipboard,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_empty_paste_link_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentPaste,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.search_paste_link_action),
                                        color = palette.actionBlue
                                    )
                                }
                            }
                            if (clipboardFeedback != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = clipboardFeedback ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            item(key = "history_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recent searches",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.mutedInk,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = onClearAllHistory,
                                        modifier = Modifier.testTag("clear_search_history_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.clear_all_action),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.actionBlue
                                        )
                                    }
                                }
                            }

                            items(matchingHistory.distinctBy { it.id }, key = { it.id }) { entry ->
                                SearchHistoryRow(
                                    entry = entry,
                                    onRunQuery = {
                                        keyboardController?.hide()
                                        onQueryChange(entry.queryText)
                                        submittedSearch = true
                                        onSubmitSearch(entry.queryText)
                                    },
                                    onInsertQuery = {
                                        onQueryChange(entry.queryText)
                                    },
                                    onDelete = { onDeleteHistoryEntry(entry.id) }
                                )
                            }
                        }
                    }
                } else if (matchingProfiles.isEmpty() && filteredPosts.isEmpty() && !showDirectUserRouteCard && detectedMediaLink == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                                text = if (!filterState.isDefault) {
                                    "No items match your active Search filters."
                                } else {
                                    "Try /u/username, paste a YouTube or Instagram link, or tap the mic for voice search."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedInk,
                                textAlign = TextAlign.Center
                            )
                            if (!filterState.isDefault) {
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedButton(
                                    onClick = { filterState = SearchFilterState() },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = stringResource(R.string.filter_reset_action),
                                        color = palette.actionBlue
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item(key = "results_count") {
                            val directBonus = if (showDirectUserRouteCard) 1 else 0
                            val detectedLinkBonus = if (detectedMediaLink != null) 1 else 0
                            val totalCount = matchingProfiles.size + filteredPosts.size + directBonus + detectedLinkBonus
                            val queryLabel = if (initialQuery.isNotBlank()) " for \"${initialQuery.trim()}\"" else ""
                            val typeBadge = if (filterState.type != SearchResultType.ALL) " • ${filterState.type.label}" else ""
                            Text(
                                text = "$totalCount result${if (totalCount == 1) "" else "s"}$queryLabel$typeBadge",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedInk,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }

                        if (detectedMediaLink != null) {
                            item(key = "detected_media_link_card") {
                                DetectedLinkImportCard(
                                    detectedLink = detectedMediaLink,
                                    onImportClick = { openDetectedLink(detectedMediaLink) }
                                )
                            }
                        }

                        if (showDirectUserRouteCard) {
                            item(key = "direct_user_route_card") {
                                val targetHandle = parsedUserQuery.explicitHandle
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(0.75.dp, palette.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onCreatorClick(
                                                targetHandle,
                                                targetHandle,
                                                com.example.data.StarterShowcase.ASSET_COFFEE
                                            )
                                        }
                                        .testTag("search_direct_user_route_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(palette.ink),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = null,
                                                tint = palette.canvas
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.search_open_user_route, targetHandle),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = palette.ink
                                            )
                                            Text(
                                                text = stringResource(R.string.search_user_route_sub),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = targetHandle,
                                            tint = palette.ink
                                        )
                                    }
                                }
                            }
                        }

                        if (matchingProfiles.isNotEmpty()) {
                            item(key = "profiles_section_header") {
                                Text(
                                    text = stringResource(R.string.search_profiles_section),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                            items(
                                matchingProfiles.distinctBy { it.handle.lowercase() },
                                key = { "profile_${it.handle.lowercase()}" }
                            ) { profileItem ->
                                SearchProfileRowCard(
                                    profile = profileItem,
                                    onClick = {
                                        onCreatorClick(
                                            profileItem.handle,
                                            profileItem.displayName,
                                            profileItem.avatarKey
                                        )
                                    }
                                )
                            }
                            if (filteredPosts.isNotEmpty()) {
                                item(key = "posts_after_profiles_header") {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = palette.hairline,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                    Text(
                                        text = when (filterState.type) {
                                            SearchResultType.PHOTOS -> stringResource(R.string.filter_photos)
                                            SearchResultType.VIDEOS -> stringResource(R.string.filter_videos)
                                            else -> stringResource(R.string.library_posts_tab)
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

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
                                onRepost = onRepostPost?.let { handler -> { note -> handler(post, note) } },
                                onRequestSignIn = onRequestSignIn,
                                onToggleBookmark = { onToggleBookmark(post) },
                                onToggleWatchLater = { onToggleWatchLater(post) },
                                onToggleDownload = { onToggleDownload(post) },
                                onToggleSubscribe = { onToggleSubscribe(post) },
                                onCreatorClick = {
                                    onCreatorClick(post.authorHandle, post.authorName, post.authorAvatarKey)
                                },
                                onDeletePost = if (post.authorId == currentUserId) {
                                    { onDeletePost(post.id) }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFiltersDialog) {
        SearchFiltersDialog(
            initialState = filterState,
            onApply = { updated ->
                filterState = updated
                if (!updated.isDefault || initialQuery.isNotBlank()) {
                    submittedSearch = true
                }
                showFiltersDialog = false
            },
            onDismiss = { showFiltersDialog = false }
        )
    }
}

@Composable
private fun SearchProfileRowCard(
    profile: SearchProfileItem,
    onClick: () -> Unit
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("search_profile_card_${profile.handle}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixgramMediaImage(
            imageKey = profile.avatarKey,
            contentDescription = profile.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(0.75.dp, palette.hairline, CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "/u/${profile.handle} • ${profile.postCount} post${if (profile.postCount == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile.tagline.isNotBlank()) {
                Text(
                    text = profile.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = profile.displayName,
            tint = palette.mutedInk
        )
    }
}

@Composable
private fun SearchHistoryRow(
    entry: SearchHistoryItem,
    onRunQuery: () -> Unit,
    onInsertQuery: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRunQuery)
            .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("search_history_row_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.History,
            contentDescription = null,
            tint = palette.ink,
            modifier = Modifier.size(22.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = entry.queryText,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (entry.thumbnailKey.isNotBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            PixgramMediaImage(
                imageKey = entry.thumbnailKey,
                contentDescription = entry.queryText,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(52.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
        }

        IconButton(
            onClick = onInsertQuery,
            modifier = Modifier.testTag("search_insert_${entry.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.NorthWest,
                contentDescription = stringResource(R.string.cd_insert_query),
                tint = palette.ink,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("search_delete_${entry.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.cd_remove_history),
                tint = palette.mutedInk,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DetectedLinkImportCard(
    detectedLink: DetectedSearchLink,
    onImportClick: () -> Unit
) {
    val palette = PixgramTheme.palette
    val (title, actionLabel, accentColor, icon) = when (detectedLink.platform) {
        SearchDetectedPlatform.YOUTUBE -> Quadruple(
            stringResource(R.string.search_detected_youtube_title),
            stringResource(R.string.search_import_youtube_action),
            Color(0xFFFF0000),
            Icons.Outlined.SmartDisplay
        )
        SearchDetectedPlatform.INSTAGRAM -> Quadruple(
            stringResource(R.string.search_detected_instagram_title),
            stringResource(R.string.search_import_social_action, SocialImportPlatform.INSTAGRAM.displayName),
            Color(0xFFE1306C),
            Icons.Outlined.CameraAlt
        )
        SearchDetectedPlatform.TIKTOK -> Quadruple(
            stringResource(R.string.search_detected_tiktok_title),
            stringResource(R.string.search_import_social_action, SocialImportPlatform.TIKTOK.displayName),
            palette.ink,
            Icons.Outlined.MusicNote
        )
        SearchDetectedPlatform.FACEBOOK -> Quadruple(
            stringResource(R.string.search_detected_facebook_title),
            stringResource(R.string.search_import_social_action, SocialImportPlatform.FACEBOOK.displayName),
            Color(0xFF1877F2),
            Icons.Outlined.Public
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("search_detected_link_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = palette.mutedInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = detectedLink.normalizedUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Button(
                onClick = onImportClick,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("search_detected_link_import_button")
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
