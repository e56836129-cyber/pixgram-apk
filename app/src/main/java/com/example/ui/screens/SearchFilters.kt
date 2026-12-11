package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.CreatorSpotlight
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import com.example.ui.theme.PixgramTheme
import java.util.concurrent.TimeUnit

enum class SearchResultType(val label: String) {
    ALL("All"),
    PROFILE("Profile"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

enum class SearchUploadDate(val label: String) {
    ANY_TIME("Any time"),
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    THIS_YEAR("This year")
}

enum class SearchSortBy(val label: String) {
    RELEVANCE("Relevance"),
    UPLOAD_DATE("Upload date"),
    MOST_LIKED("Most liked"),
    MOST_COMMENTED("Most commented")
}

enum class SearchFeatureFilter(val label: String) {
    SHORTS("Shorts"),
    CAROUSEL("Multi-item"),
    ORIGINAL_SOUND("Original Sound"),
    SPOTIFY("Spotify Music"),
    YOUTUBE("YouTube"),
    LOCATION("Location")
}

data class SearchFilterState(
    val type: SearchResultType = SearchResultType.ALL,
    val uploadDate: SearchUploadDate = SearchUploadDate.ANY_TIME,
    val sortBy: SearchSortBy = SearchSortBy.RELEVANCE,
    val features: Set<SearchFeatureFilter> = emptySet()
) {
    val isDefault: Boolean
        get() = type == SearchResultType.ALL &&
            uploadDate == SearchUploadDate.ANY_TIME &&
            sortBy == SearchSortBy.RELEVANCE &&
            features.isEmpty()

    val activeCount: Int
        get() = (if (type != SearchResultType.ALL) 1 else 0) +
            (if (uploadDate != SearchUploadDate.ANY_TIME) 1 else 0) +
            (if (sortBy != SearchSortBy.RELEVANCE) 1 else 0) +
            features.size
}

data class SearchProfileItem(
    val handle: String,
    val displayName: String,
    val avatarKey: String,
    val tagline: String,
    val postCount: Int
)

data class ParsedUserQuery(
    val cleanQuery: String,
    val isUserRoute: Boolean,
    val explicitHandle: String
)

enum class SearchDetectedPlatform {
    YOUTUBE,
    INSTAGRAM,
    TIKTOK,
    FACEBOOK
}

data class DetectedSearchLink(
    val platform: SearchDetectedPlatform,
    val normalizedUrl: String,
    val displayHost: String
)

object SearchFilterEngine {

    fun detectMediaLink(rawQuery: String): DetectedSearchLink? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:") || lower.startsWith("intent:")) {
            return null
        }
        val candidateUrl = when {
            lower.startsWith("https://") -> trimmed
            lower.startsWith("http://") -> "https://" + trimmed.substring(7)
            lower.startsWith("youtube.com/") ||
                lower.startsWith("www.youtube.com/") ||
                lower.startsWith("m.youtube.com/") ||
                lower.startsWith("music.youtube.com/") ||
                lower.startsWith("youtu.be/") ||
                lower.startsWith("instagram.com/") ||
                lower.startsWith("www.instagram.com/") ||
                lower.startsWith("m.instagram.com/") ||
                lower.startsWith("instagr.am/") ||
                lower.startsWith("tiktok.com/") ||
                lower.startsWith("www.tiktok.com/") ||
                lower.startsWith("vm.tiktok.com/") ||
                lower.startsWith("vt.tiktok.com/") ||
                lower.startsWith("facebook.com/") ||
                lower.startsWith("www.facebook.com/") ||
                lower.startsWith("m.facebook.com/") ||
                lower.startsWith("fb.watch/") -> "https://$trimmed"
            else -> return null
        }
        val host = runCatching {
            java.net.URI(candidateUrl).host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: ""
        }.getOrDefault("")
        if (host.isEmpty()) return null

        val platform = when {
            host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") ->
                SearchDetectedPlatform.YOUTUBE
            host == "instagram.com" || host.endsWith(".instagram.com") || host == "instagr.am" ->
                SearchDetectedPlatform.INSTAGRAM
            host == "tiktok.com" || host.endsWith(".tiktok.com") ->
                SearchDetectedPlatform.TIKTOK
            host == "facebook.com" || host.endsWith(".facebook.com") || host == "fb.watch" ->
                SearchDetectedPlatform.FACEBOOK
            else -> return null
        }

        return DetectedSearchLink(
            platform = platform,
            normalizedUrl = candidateUrl,
            displayHost = host
        )
    }

    fun parseUserQuery(rawQuery: String): ParsedUserQuery {
        val trimmed = rawQuery.trim()
        val lower = trimmed.lowercase()
        val (stripped, isRoute) = when {
            lower.startsWith("/u/") -> trimmed.substring(3) to true
            lower.startsWith("u/") -> trimmed.substring(2) to true
            lower.startsWith("@") -> trimmed.substring(1) to true
            lower == "/u" -> "" to true
            else -> trimmed to false
        }
        val clean = stripped.trim().trim('/').lowercase()
        val candidateHandle = clean
            .substringBefore('/')
            .substringBefore(' ')
            .replace(Regex("[^a-z0-9._\\-]"), "")
        return ParsedUserQuery(
            cleanQuery = clean,
            isUserRoute = isRoute,
            explicitHandle = if (isRoute && candidateHandle.isNotBlank()) candidateHandle else ""
        )
    }

    fun buildSearchProfiles(
        allPosts: List<FeedPost>,
        creators: List<CreatorSpotlight> = StarterShowcase.creators,
        extraProfiles: List<SearchProfileItem> = emptyList()
    ): List<SearchProfileItem> {
        val countsByHandle = allPosts
            .filter { it.authorHandle.isNotBlank() }
            .groupingBy { it.authorHandle.lowercase() }
            .eachCount()

        val merged = linkedMapOf<String, SearchProfileItem>()

        extraProfiles.forEach { profile ->
            val key = profile.handle.trim().lowercase()
            if (key.isNotEmpty()) {
                merged[key] = profile.copy(
                    postCount = maxOf(profile.postCount, countsByHandle[key] ?: 0)
                )
            }
        }

        creators.forEach { creator ->
            val key = creator.handle.trim().lowercase()
            if (key.isNotEmpty() && !merged.containsKey(key)) {
                merged[key] = SearchProfileItem(
                    handle = creator.handle,
                    displayName = creator.displayName,
                    avatarKey = creator.avatarKey,
                    tagline = creator.tagline,
                    postCount = countsByHandle[key] ?: 0
                )
            }
        }

        allPosts.forEach { post ->
            val key = post.authorHandle.trim().lowercase()
            if (key.isNotEmpty() && !merged.containsKey(key)) {
                merged[key] = SearchProfileItem(
                    handle = post.authorHandle,
                    displayName = post.authorName.ifBlank { post.authorHandle },
                    avatarKey = post.authorAvatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                    tagline = if (post.location.isNotBlank()) post.location else "Pixgram creator",
                    postCount = countsByHandle[key] ?: 1
                )
            }
        }

        return merged.values.toList()
    }

    fun filterProfiles(
        profiles: List<SearchProfileItem>,
        query: String,
        state: SearchFilterState
    ): List<SearchProfileItem> {
        if (state.type == SearchResultType.PHOTOS || state.type == SearchResultType.VIDEOS) {
            return emptyList()
        }
        val parsed = parseUserQuery(query)
        val q = parsed.cleanQuery
        val matched = if (q.isEmpty()) {
            if (state.type == SearchResultType.PROFILE || parsed.isUserRoute) profiles else emptyList()
        } else {
            profiles.filter { profile ->
                val handleLower = profile.handle.lowercase()
                handleLower.contains(q) ||
                    "/u/$handleLower".contains(query.trim().lowercase()) ||
                    profile.displayName.lowercase().contains(q) ||
                    profile.tagline.lowercase().contains(q)
            }.sortedByDescending { profile ->
                profile.handle.equals(q, ignoreCase = true)
            }
        }
        return when (state.sortBy) {
            SearchSortBy.MOST_LIKED, SearchSortBy.MOST_COMMENTED ->
                matched.sortedByDescending { it.postCount }
            SearchSortBy.RELEVANCE, SearchSortBy.UPLOAD_DATE -> matched
        }
    }

    fun filterPosts(
        allPosts: List<FeedPost>,
        query: String,
        state: SearchFilterState,
        nowMillis: Long = System.currentTimeMillis()
    ): List<FeedPost> {
        if (state.type == SearchResultType.PROFILE) {
            return emptyList()
        }
        val parsed = parseUserQuery(query)
        val q = parsed.cleanQuery
        val filtered = allPosts.filter { post ->
            val matchesQuery = q.isEmpty() ||
                post.authorHandle.lowercase().contains(q) ||
                post.authorName.lowercase().contains(q) ||
                post.caption.lowercase().contains(q) ||
                post.location.lowercase().contains(q) ||
                post.soundTitle.lowercase().contains(q) ||
                post.externalSource.lowercase().contains(q)

            val matchesType = when (state.type) {
                SearchResultType.ALL -> true
                SearchResultType.PROFILE -> false
                SearchResultType.PHOTOS -> !post.isVideoPost
                SearchResultType.VIDEOS -> post.isVideoPost
            }

            val matchesDate = matchesUploadDate(post, state.uploadDate, nowMillis)
            val matchesFeatures = state.features.all { feature ->
                matchesFeature(post, feature)
            }

            matchesQuery && matchesType && matchesDate && matchesFeatures
        }

        return when (state.sortBy) {
            SearchSortBy.RELEVANCE -> filtered
            SearchSortBy.UPLOAD_DATE -> filtered.sortedByDescending { post ->
                post.createdAt?.toDate()?.time ?: estimateMillisFromTimeLabel(post.timeLabel, nowMillis)
            }
            SearchSortBy.MOST_LIKED -> filtered.sortedByDescending { it.likesCount }
            SearchSortBy.MOST_COMMENTED -> filtered.sortedByDescending { it.commentsCount }
        }
    }

    private fun matchesFeature(post: FeedPost, feature: SearchFeatureFilter): Boolean {
        return when (feature) {
            SearchFeatureFilter.SHORTS -> post.mediaType == PostItem.MEDIA_SHORT
            SearchFeatureFilter.CAROUSEL -> post.isMultiItemPost
            SearchFeatureFilter.ORIGINAL_SOUND ->
                post.soundTitle.isNotBlank() && post.soundSource != PostItem.SOUND_SPOTIFY
            SearchFeatureFilter.SPOTIFY -> post.soundSource == PostItem.SOUND_SPOTIFY
            SearchFeatureFilter.YOUTUBE ->
                post.externalSource.equals(PostItem.SOURCE_YOUTUBE, ignoreCase = true)
            SearchFeatureFilter.LOCATION -> post.location.isNotBlank()
        }
    }

    private fun matchesUploadDate(
        post: FeedPost,
        uploadDate: SearchUploadDate,
        nowMillis: Long
    ): Boolean {
        if (uploadDate == SearchUploadDate.ANY_TIME) return true
        val postMillis = post.createdAt?.toDate()?.time
            ?: estimateMillisFromTimeLabel(post.timeLabel, nowMillis)
        val ageMillis = (nowMillis - postMillis).coerceAtLeast(0L)
        val thresholdDays = when (uploadDate) {
            SearchUploadDate.ANY_TIME -> Long.MAX_VALUE
            SearchUploadDate.TODAY -> 1L
            SearchUploadDate.THIS_WEEK -> 7L
            SearchUploadDate.THIS_MONTH -> 31L
            SearchUploadDate.THIS_YEAR -> 366L
        }
        return ageMillis <= TimeUnit.DAYS.toMillis(thresholdDays)
    }

    private fun estimateMillisFromTimeLabel(label: String, nowMillis: Long): Long {
        val clean = label.trim().lowercase()
        val num = Regex("(\\d+)").find(clean)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: return nowMillis
        val ageMillis = when {
            clean.endsWith("m") && !clean.endsWith("mo") -> TimeUnit.MINUTES.toMillis(num)
            clean.endsWith("h") -> TimeUnit.HOURS.toMillis(num)
            clean.endsWith("d") -> TimeUnit.DAYS.toMillis(num)
            clean.endsWith("w") -> TimeUnit.DAYS.toMillis(num * 7L)
            clean.contains("month") || clean.endsWith("mo") -> TimeUnit.DAYS.toMillis(num * 30L)
            clean.contains("year") || clean.endsWith("y") -> TimeUnit.DAYS.toMillis(num * 365L)
            else -> TimeUnit.HOURS.toMillis(num)
        }
        return nowMillis - ageMillis
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchFiltersDialog(
    initialState: SearchFilterState,
    onApply: (SearchFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PixgramTheme.palette
    var draft by remember(initialState) { mutableStateOf(initialState) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.canvas,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .testTag("search_filters_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Text(
                    text = stringResource(R.string.search_filters_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )

                Spacer(modifier = Modifier.height(18.dp))

                FilterDropdownRow(
                    label = stringResource(R.string.filter_type_label),
                    selectedValue = draft.type.label,
                    options = SearchResultType.entries,
                    optionLabel = { it.label },
                    isSelected = { it == draft.type },
                    onSelect = { draft = draft.copy(type = it) },
                    rowTag = "filter_row_type",
                    optionTagPrefix = "filter_type_"
                )

                FilterDropdownRow(
                    label = stringResource(R.string.filter_upload_date_label),
                    selectedValue = draft.uploadDate.label,
                    options = SearchUploadDate.entries,
                    optionLabel = { it.label },
                    isSelected = { it == draft.uploadDate },
                    onSelect = { draft = draft.copy(uploadDate = it) },
                    rowTag = "filter_row_upload_date",
                    optionTagPrefix = "filter_date_"
                )

                FilterDropdownRow(
                    label = stringResource(R.string.filter_prioritise_label),
                    selectedValue = draft.sortBy.label,
                    options = SearchSortBy.entries,
                    optionLabel = { it.label },
                    isSelected = { it == draft.sortBy },
                    onSelect = { draft = draft.copy(sortBy = it) },
                    rowTag = "filter_row_prioritise",
                    optionTagPrefix = "filter_sort_"
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = stringResource(R.string.filter_features_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedInk
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SearchFeatureFilter.entries.forEach { feature ->
                        val selected = draft.features.contains(feature)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) palette.actionBlue else Color.Transparent,
                            border = BorderStroke(1.2.dp, palette.actionBlue),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    val updated = if (selected) {
                                        draft.features - feature
                                    } else {
                                        draft.features + feature
                                    }
                                    draft = draft.copy(features = updated)
                                }
                                .testTag("filter_feature_${feature.name.lowercase()}")
                        ) {
                            Text(
                                text = feature.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (selected) Color.White else palette.actionBlue,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!draft.isDefault) {
                        TextButton(
                            onClick = { draft = SearchFilterState() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("search_filters_reset_button")
                        ) {
                            Text(
                                text = stringResource(R.string.filter_reset_action),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.mutedInk
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("search_filters_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.cancel_action),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.actionBlue
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    TextButton(
                        onClick = { onApply(draft) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("search_filters_apply_button")
                    ) {
                        Text(
                            text = stringResource(R.string.filter_apply_action),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.actionBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> FilterDropdownRow(
    label: String,
    selectedValue: String,
    options: List<T>,
    optionLabel: (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    rowTag: String,
    optionTagPrefix: String
) {
    val palette = PixgramTheme.palette
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true }
                .padding(vertical = 8.dp)
                .testTag(rowTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedInk,
                modifier = Modifier.width(108.dp)
            )
            Text(
                text = selectedValue,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.ink,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = label,
                tint = palette.ink,
                modifier = Modifier.size(22.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = palette.canvas
        ) {
            options.forEach { option ->
                val text = optionLabel(option)
                val chosen = isSelected(option)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (chosen) palette.actionBlue else palette.ink
                        )
                    },
                    trailingIcon = if (chosen) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    modifier = Modifier.testTag("${optionTagPrefix}${text.lowercase().replace(' ', '_')}")
                )
            }
        }
    }
}
