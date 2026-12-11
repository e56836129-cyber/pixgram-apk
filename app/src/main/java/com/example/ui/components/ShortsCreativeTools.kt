package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.VideoLibrary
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.model.ShortCreativeDraft
import com.example.ui.theme.PixgramTheme
import java.io.File
import java.util.UUID

enum class ShortFilterPreset(
    val id: String,
    val label: String,
    val tintOverlay: Color
) {
    ORIGINAL("ORIGINAL", "Original", Color.Transparent),
    WARM_SUNSET("WARM_SUNSET", "Warm Sunset", Color(0x38FF7A38)),
    NOIR_BW("NOIR_BW", "Noir B&W", Color(0x40202632)),
    NEON_POP("NEON_POP", "Neon Pop", Color(0x36D500F9)),
    VIVID_FILM("VIVID_FILM", "Vivid Film", Color(0x30FFD54F)),
    COOL_FADE("COOL_FADE", "Cool Fade", Color(0x344FC3F7))
}

enum class ShortEffectPreset(
    val id: String,
    val label: String,
    val badgeText: String = "",
    val speedMultiplier: Float = 1f
) {
    NONE("NONE", "None"),
    VIGNETTE("VIGNETTE", "Vignette"),
    CINEMA_BARS("CINEMA_BARS", "Cinema"),
    GLOW("GLOW", "Soft Glow"),
    SLOW_MO("SLOW_MO", "Slow-Mo 0.75x", "0.75x Slow-Mo", 0.75f),
    FAST_2X("FAST_2X", "Fast 1.5x", "1.5x Speed", 1.5f)
}

enum class ShortTextOverlayStyle(
    val id: String,
    val label: String
) {
    WHITE_PILL("WHITE_PILL", "White Pill"),
    DARK_PILL("DARK_PILL", "Dark Pill"),
    ACCENT_BANNER("ACCENT_BANNER", "Accent"),
    CLEAN("CLEAN", "Clean")
}

fun resolveFilterPreset(id: String): ShortFilterPreset =
    ShortFilterPreset.entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
        ?: ShortFilterPreset.ORIGINAL

fun resolveEffectPreset(id: String): ShortEffectPreset =
    ShortEffectPreset.entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
        ?: ShortEffectPreset.NONE

fun resolveTextOverlayStyle(id: String): ShortTextOverlayStyle =
    ShortTextOverlayStyle.entries.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
        ?: ShortTextOverlayStyle.WHITE_PILL

fun resolvePlaybackSpeed(effectId: String): Float =
    resolveEffectPreset(effectId).speedMultiplier

fun resolveFilterColorFilter(filterId: String): ColorFilter? {
    val preset = resolveFilterPreset(filterId)
    val matrix = when (preset) {
        ShortFilterPreset.ORIGINAL -> return null
        ShortFilterPreset.WARM_SUNSET -> ColorMatrix(
            floatArrayOf(
                1.14f, 0f, 0f, 0f, 12f,
                0f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 0.86f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ShortFilterPreset.NOIR_BW -> ColorMatrix().apply { setToSaturation(0f) }
        ShortFilterPreset.NEON_POP -> ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0.08f, 0f, 4f,
                0f, 1.06f, 0f, 0f, 0f,
                0.08f, 0f, 1.24f, 0f, 10f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        ShortFilterPreset.VIVID_FILM -> ColorMatrix().apply { setToSaturation(1.32f) }
        ShortFilterPreset.COOL_FADE -> ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, 0f,
                0f, 1.02f, 0f, 0f, 6f,
                0f, 0f, 1.16f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }
    return ColorFilter.colorMatrix(matrix)
}

fun createShortRecordingUri(context: Context): Uri? = runCatching {
    val dir = File(context.cacheDir, "recorded_shorts").apply { mkdirs() }
    val outFile = File(dir, "short_${UUID.randomUUID()}.mp4")
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
}.getOrNull()

@Composable
fun BoxScope.ShortVisualOverlays(
    filterPreset: String,
    effectPreset: String,
    overlayText: String,
    overlayTextStyle: String,
    overlaySticker: String,
    remixAuthorHandle: String = "",
    onRemixSourceClick: (() -> Unit)? = null,
    isVideoSurface: Boolean = false
) {
    val resolvedFilter = resolveFilterPreset(filterPreset)
    val resolvedEffect = resolveEffectPreset(effectPreset)
    val resolvedStyle = resolveTextOverlayStyle(overlayTextStyle)

    if (resolvedFilter != ShortFilterPreset.ORIGINAL && (isVideoSurface || resolvedFilter == ShortFilterPreset.NOIR_BW)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(resolvedFilter.tintOverlay)
        )
    }

    when (resolvedEffect) {
        ShortEffectPreset.VIGNETTE -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = maxOf(size.width, size.height) * 0.72f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = radius.coerceAtLeast(1f)
                    )
                )
            }
        }
        ShortEffectPreset.CINEMA_BARS -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.86f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.86f))
            )
        }
        ShortEffectPreset.GLOW -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 4.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0x88FF6FD8),
                                Color(0x883813C2),
                                Color(0x8800E5FF)
                            )
                        ),
                        shape = androidx.compose.ui.graphics.RectangleShape
                    )
            )
        }
        ShortEffectPreset.SLOW_MO, ShortEffectPreset.FAST_2X -> {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 76.dp)
            ) {
                Text(
                    text = resolvedEffect.badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        ShortEffectPreset.NONE -> Unit
    }

    Column(
        modifier = Modifier
            .align(Alignment.Center)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (overlayText.isNotBlank()) {
            when (resolvedStyle) {
                ShortTextOverlayStyle.WHITE_PILL -> Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = overlayText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF111111),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                ShortTextOverlayStyle.DARK_PILL -> Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = overlayText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                ShortTextOverlayStyle.ACCENT_BANNER -> Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFE91E63).copy(alpha = 0.92f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = overlayText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                ShortTextOverlayStyle.CLEAN -> Text(
                    text = overlayText,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (overlaySticker.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.64f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(50))
            ) {
                Text(
                    text = overlaySticker,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (remixAuthorHandle.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.66f),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (onRemixSourceClick != null) Modifier.clickable(onClick = onRemixSourceClick)
                        else Modifier
                    )
                    .testTag("short_remix_attribution_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Loop,
                        contentDescription = null,
                        tint = Color(0xFF80D8FF),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.remixed_from_badge, remixAuthorHandle),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ShortsStudioToolsCard(
    draft: ShortCreativeDraft,
    onDraftChange: (ShortCreativeDraft) -> Unit,
    onAppendCaptionTag: (String) -> Unit,
    onRecordShort: () -> Unit,
    onUploadShortVideo: () -> Unit,
    selectedSoundTitle: String,
    isPreviewingSound: Boolean,
    onToggleSoundPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val stickerChoices = buildList {
        StarterShowcase.gifStickerPresets.forEach { add("${it.glyph} ${it.label}") }
        StarterShowcase.moodStickerPresets.forEach { add(it) }
    }.distinct()
    val quickTags = listOf("#shorts", "#reels", "#remix", "#bts", "#travel", "#music")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (draft.isRemix) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.actionBlue.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, palette.actionBlue.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .testTag("short_remix_studio_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Loop,
                        contentDescription = null,
                        tint = palette.actionBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.remixing_creator_banner, draft.remixAuthorHandle),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            onDraftChange(
                                draft.copy(remixSourcePostId = "", remixAuthorHandle = "")
                            )
                        },
                        modifier = Modifier.testTag("clear_remix_attribution_button")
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

        // Record Short + Upload Short Video primary actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onRecordShort,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("record_short_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = palette.heartRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.record_short_action),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onUploadShortVideo,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("upload_short_video_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.VideoLibrary,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.upload_short_video_action),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (selectedSoundTitle.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onToggleSoundPreview,
                    modifier = Modifier.testTag("short_sound_preview_toggle")
                ) {
                    Icon(
                        imageVector = if (isPreviewingSound) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = palette.actionBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPreviewingSound) {
                            stringResource(R.string.story_music_stop_preview)
                        } else {
                            stringResource(R.string.preview_sound_action)
                        },
                        color = palette.actionBlue
                    )
                }
            }
        }

        // Effects & Filters Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FilterVintage,
                        contentDescription = null,
                        tint = palette.actionBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.short_effects_filters_section),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.short_filters_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ShortFilterPreset.entries, key = { it.id }) { filter ->
                        val selected = draft.filterPreset.equals(filter.id, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(filterPreset = filter.id)) },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("short_filter_chip_${filter.id}")
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.short_effects_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedInk
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ShortEffectPreset.entries, key = { it.id }) { effect ->
                        val selected = draft.effectPreset.equals(effect.id, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onDraftChange(draft.copy(effectPreset = effect.id)) },
                            leadingIcon = if (effect != ShortEffectPreset.NONE) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            label = { Text(effect.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.actionBlue,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White
                            ),
                            modifier = Modifier.testTag("short_effect_chip_${effect.id}")
                        )
                    }
                }
            }
        }

        // Add Text & Captions Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.TextFields,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.short_text_captions_section),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                }
                OutlinedTextField(
                    value = draft.overlayText,
                    onValueChange = { onDraftChange(draft.copy(overlayText = it.take(120))) },
                    placeholder = { Text(stringResource(R.string.short_overlay_text_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("short_overlay_text_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.short_text_style_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                    ShortTextOverlayStyle.entries.forEach { style ->
                        FilterChip(
                            selected = draft.overlayTextStyle.equals(style.id, ignoreCase = true),
                            onClick = { onDraftChange(draft.copy(overlayTextStyle = style.id)) },
                            label = { Text(style.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("short_text_style_${style.id}")
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickTags, key = { it }) { tag ->
                        OutlinedButton(
                            onClick = { onAppendCaptionTag(tag) },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink)
                        ) {
                            Text(text = tag, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Add Stickers Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceElevated,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEmotions,
                        contentDescription = null,
                        tint = Color(0xFFFF8F00),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.short_stickers_section),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
                    if (draft.overlaySticker.isNotBlank()) {
                        TextButton(
                            onClick = { onDraftChange(draft.copy(overlaySticker = "")) },
                            modifier = Modifier.testTag("short_clear_sticker_button")
                        ) {
                            Text(stringResource(R.string.sticker_remove_action), color = palette.heartRed)
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stickerChoices, key = { it }) { sticker ->
                        val selected = draft.overlaySticker == sticker
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onDraftChange(
                                    draft.copy(overlaySticker = if (selected) "" else sticker)
                                )
                            },
                            label = { Text(sticker) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.ink,
                                selectedLabelColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("short_sticker_chip_${sticker.hashCode()}")
                        )
                    }
                }
            }
        }
    }
}
