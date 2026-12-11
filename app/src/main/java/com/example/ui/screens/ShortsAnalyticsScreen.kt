package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.FeedPost
import com.example.data.model.PostItem
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.formatCount
import com.example.ui.components.resolveEffectPreset
import com.example.ui.components.resolveFilterPreset
import com.example.ui.theme.PixgramTheme
import java.util.Locale

data class ShortItemMetric(
    val post: FeedPost,
    val estimatedViews: Long,
    val savesCount: Long,
    val remixCount: Int,
    val engagementScore: Long
)

data class ShortFilterUsage(
    val filterLabel: String,
    val shortsCount: Int,
    val totalViews: Long
)

data class ShortSoundUsage(
    val soundTitle: String,
    val shortsCount: Int,
    val totalLikes: Long
)

data class ShortAnalyticsSummary(
    val totalShorts: Int = 0,
    val totalViews: Long = 0L,
    val totalLikes: Long = 0L,
    val totalComments: Long = 0L,
    val totalSaves: Long = 0L,
    val totalRemixes: Int = 0,
    val engagementRatePercent: Double = 0.0,
    val perShortMetrics: List<ShortItemMetric> = emptyList(),
    val topFilters: List<ShortFilterUsage> = emptyList(),
    val topSounds: List<ShortSoundUsage> = emptyList()
)

object ShortsAnalyticsEngine {
    fun computeAnalytics(
        shorts: List<FeedPost>,
        localViewCounts: Map<String, Long>,
        watchedPostIds: Set<String>,
        currentUserId: String,
        scopeAll: Boolean
    ): ShortAnalyticsSummary {
        val scoped = shorts
            .filter { it.mediaType == PostItem.MEDIA_SHORT }
            .filter { scopeAll || (currentUserId.isNotBlank() && it.authorId == currentUserId) }

        if (scoped.isEmpty()) {
            return ShortAnalyticsSummary()
        }

        val remixCountBySource = shorts
            .filter { it.mediaType == PostItem.MEDIA_SHORT && it.remixSourcePostId.isNotBlank() }
            .groupingBy { it.remixSourcePostId }
            .eachCount()

        val perShort = scoped.map { post ->
            val recordedViews = localViewCounts[post.id] ?: if (post.id in watchedPostIds) 1L else 0L
            val baselineViews = (post.likesCount * 6L + post.commentsCount * 14L).coerceAtLeast(if (post.isCommunityPost) 12L else 120L)
            val effectiveViews = baselineViews + recordedViews
            val saves = (if (post.isBookmarked) 1L else 0L) +
                (if (post.isWatchLater) 1L else 0L) +
                (if (post.isDownloaded) 1L else 0L)
            val remixesForShort = remixCountBySource[post.id] ?: 0
            val engagement = post.likesCount + post.commentsCount + saves + remixesForShort
            ShortItemMetric(
                post = post,
                estimatedViews = effectiveViews,
                savesCount = saves,
                remixCount = remixesForShort,
                engagementScore = engagement
            )
        }.sortedByDescending { it.estimatedViews }

        val totalViews = perShort.sumOf { it.estimatedViews }
        val totalLikes = perShort.sumOf { it.post.likesCount }
        val totalComments = perShort.sumOf { it.post.commentsCount }
        val totalSaves = perShort.sumOf { it.savesCount }
        val totalRemixes = perShort.count { it.post.isRemixShort || it.post.remixSourcePostId.isNotBlank() }
        val rate = if (totalViews > 0L) {
            ((totalLikes + totalComments + totalSaves).toDouble() / totalViews.toDouble()) * 100.0
        } else {
            0.0
        }

        val topFilters = perShort
            .groupBy { resolveFilterPreset(it.post.filterPreset).label }
            .map { (label, items) ->
                ShortFilterUsage(
                    filterLabel = label,
                    shortsCount = items.size,
                    totalViews = items.sumOf { it.estimatedViews }
                )
            }
            .sortedByDescending { it.totalViews }

        val topSounds = perShort
            .groupBy { StarterShowcase.resolveSoundTitle(it.post) }
            .map { (title, items) ->
                ShortSoundUsage(
                    soundTitle = title,
                    shortsCount = items.size,
                    totalLikes = items.sumOf { it.post.likesCount }
                )
            }
            .sortedByDescending { it.totalLikes }

        return ShortAnalyticsSummary(
            totalShorts = perShort.size,
            totalViews = totalViews,
            totalLikes = totalLikes,
            totalComments = totalComments,
            totalSaves = totalSaves,
            totalRemixes = totalRemixes,
            engagementRatePercent = rate,
            perShortMetrics = perShort,
            topFilters = topFilters,
            topSounds = topSounds
        )
    }
}

@Composable
fun ShortsAnalyticsScreen(
    currentUserId: String,
    allShorts: List<FeedPost>,
    localViewCounts: Map<String, Long>,
    watchedPostIds: Set<String>,
    onCreateShort: () -> Unit,
    onOpenShortsFeed: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = PixgramTheme.palette
    val ownShortsCount = remember(allShorts, currentUserId) {
        allShorts.count { currentUserId.isNotBlank() && it.authorId == currentUserId }
    }
    var scopeAll by remember(ownShortsCount) { mutableStateOf(ownShortsCount == 0) }
    val summary = remember(allShorts, localViewCounts, watchedPostIds, currentUserId, scopeAll) {
        ShortsAnalyticsEngine.computeAnalytics(
            shorts = allShorts,
            localViewCounts = localViewCounts,
            watchedPostIds = watchedPostIds,
            currentUserId = currentUserId,
            scopeAll = scopeAll
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("shorts_analytics_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = palette.ink
                )
            }
            Icon(
                imageVector = Icons.Filled.BarChart,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.shorts_analytics_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onCreateShort,
                modifier = Modifier.testTag("shorts_analytics_create_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.create_short_title),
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "analytics_scope_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = scopeAll,
                            onClick = { scopeAll = true },
                            label = { Text(stringResource(R.string.shorts_analytics_scope_all)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("analytics_scope_all_chip")
                        )
                        if (currentUserId.isNotBlank()) {
                            FilterChip(
                                selected = !scopeAll,
                                onClick = { scopeAll = false },
                                label = { Text("${stringResource(R.string.shorts_analytics_scope_yours)} ($ownShortsCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.ink,
                                    selectedLabelColor = palette.canvas
                                ),
                                modifier = Modifier.testTag("analytics_scope_yours_chip")
                            )
                        }
                    }
                }

                if (summary.totalShorts == 0) {
                    item(key = "analytics_empty_state") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.shorts_analytics_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )
                                Button(
                                    onClick = onCreateShort,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    )
                                ) {
                                    Text(stringResource(R.string.create_short_title))
                                }
                            }
                        }
                    }
                } else {
                    item(key = "analytics_kpi_grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.Visibility,
                                    label = stringResource(R.string.shorts_analytics_views),
                                    value = formatCount(summary.totalViews),
                                    accent = palette.actionBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.Favorite,
                                    label = stringResource(R.string.shorts_analytics_likes),
                                    value = formatCount(summary.totalLikes),
                                    accent = palette.heartRed,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.ChatBubble,
                                    label = stringResource(R.string.shorts_analytics_comments),
                                    value = formatCount(summary.totalComments),
                                    accent = Color(0xFF7C4DFF),
                                    modifier = Modifier.weight(1f)
                                )
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.Bookmark,
                                    label = stringResource(R.string.shorts_analytics_saves),
                                    value = formatCount(summary.totalSaves),
                                    accent = Color(0xFF00BFA5),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.Loop,
                                    label = stringResource(R.string.shorts_analytics_remixes),
                                    value = summary.totalRemixes.toString(),
                                    accent = Color(0xFFFF8F00),
                                    modifier = Modifier.weight(1f)
                                )
                                AnalyticsKpiCard(
                                    icon = Icons.Filled.BarChart,
                                    label = stringResource(R.string.shorts_analytics_engagement),
                                    value = String.format(Locale.US, "%.1f%%", summary.engagementRatePercent),
                                    accent = palette.actionBlue,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item(key = "analytics_performance_chart") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, palette.hairline, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.shorts_analytics_chart_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink
                                )
                                val chartMetrics = summary.perShortMetrics.take(5)
                                val maxViews = (chartMetrics.maxOfOrNull { it.estimatedViews } ?: 1L).coerceAtLeast(1L)
                                val primaryBarColor = palette.actionBlue
                                val secondaryBarColor = palette.heartRed
                                val gridColor = palette.hairline

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .testTag("shorts_analytics_bar_chart")
                                ) {
                                    val count = chartMetrics.size.coerceAtLeast(1)
                                    val slotWidth = size.width / count
                                    val barWidth = (slotWidth * 0.34f).coerceAtMost(32.dp.toPx())
                                    val chartBottom = size.height - 8.dp.toPx()

                                    for (step in 1..3) {
                                        val y = chartBottom * (step / 4f)
                                        drawLine(
                                            color = gridColor.copy(alpha = 0.6f),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }

                                    chartMetrics.forEachIndexed { idx, metric ->
                                        val centerX = slotWidth * idx + slotWidth / 2f
                                        val viewFraction = (metric.estimatedViews.toFloat() / maxViews.toFloat()).coerceIn(0.08f, 1f)
                                        val engFraction = (metric.engagementScore.toFloat() / maxViews.toFloat()).coerceIn(0.04f, viewFraction)
                                        val viewHeight = chartBottom * viewFraction
                                        val engHeight = chartBottom * engFraction

                                        drawRoundRect(
                                            color = primaryBarColor,
                                            topLeft = Offset(centerX - barWidth - 2.dp.toPx(), chartBottom - viewHeight),
                                            size = Size(barWidth, viewHeight),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                        drawRoundRect(
                                            color = secondaryBarColor,
                                            topLeft = Offset(centerX + 2.dp.toPx(), chartBottom - engHeight),
                                            size = Size(barWidth, engHeight),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    chartMetrics.forEach { metric ->
                                        Text(
                                            text = "@${metric.post.authorHandle.take(8)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "analytics_filters_and_sounds") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.shorts_analytics_top_filters),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(summary.topFilters, key = { it.filterLabel }) { usage ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FilterVintage,
                                                contentDescription = null,
                                                tint = palette.actionBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = usage.filterLabel,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink
                                                )
                                                Text(
                                                    text = "${usage.shortsCount} Short(s) • ${formatCount(usage.totalViews)} views",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.shorts_analytics_top_sounds),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(summary.topSounds, key = { it.soundTitle }) { sound ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = Color(0xFF1DB954),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = sound.soundTitle,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${sound.shortsCount} Short(s) • ${formatCount(sound.totalLikes)} likes",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "analytics_breakdown_header") {
                        Text(
                            text = stringResource(R.string.shorts_analytics_breakdown),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }

                    items(summary.perShortMetrics, key = { it.post.id }) { metric ->
                        val filterLabel = resolveFilterPreset(metric.post.filterPreset).label
                        val effectLabel = resolveEffectPreset(metric.post.effectPreset).label
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenShortsFeed)
                                .testTag("analytics_short_row_${metric.post.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PixgramMediaImage(
                                    imageKey = metric.post.imageKey,
                                    contentDescription = metric.post.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 74.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = metric.post.caption.ifBlank { "@${metric.post.authorHandle} Short" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${metric.post.authorHandle} • $filterLabel${if (effectLabel != "None") " • $effectLabel" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCount(metric.estimatedViews)} views • ${formatCount(metric.post.likesCount)} likes • ${formatCount(metric.post.commentsCount)} comments",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.actionBlue
                                    )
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
private fun AnalyticsKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        modifier = modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink
            )
        }
    }
}
