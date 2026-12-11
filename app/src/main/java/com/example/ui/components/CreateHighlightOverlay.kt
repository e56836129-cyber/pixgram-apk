package com.example.ui.components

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.data.model.StorySlide
import com.example.ui.theme.PixgramTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CreateHighlightStep {
    SELECT_STORIES,
    TITLE_AND_COVER
}

internal fun formatHighlightArchiveDateBadge(
    timeLabel: String,
    fallbackIndex: Int,
    nowMillis: Long = System.currentTimeMillis()
): Pair<String, String> {
    val trimmed = timeLabel.trim()
    val explicitMatch = Regex("""^(\d{1,2})\s+([A-Za-z]{3})$""").matchEntire(trimmed)
    if (explicitMatch != null) {
        return explicitMatch.groupValues[1] to explicitMatch.groupValues[2].replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
    }

    val cal = Calendar.getInstance(Locale.US).apply {
        timeInMillis = nowMillis
    }
    val lower = trimmed.lowercase(Locale.US)
    val monthsMatch = Regex("""(\d+)\s+month""").find(lower)
    val daysMatch = Regex("""(\d+)\s*d""").find(lower)
    val hoursMatch = Regex("""(\d+)\s*h""").find(lower)

    when {
        monthsMatch != null -> {
            val monthsAgo = monthsMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 24) ?: 1
            cal.add(Calendar.MONTH, -monthsAgo)
        }
        daysMatch != null -> {
            val daysAgo = daysMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 365) ?: 1
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        hoursMatch != null || lower.contains("just now") || lower.contains("min") -> {
            // Keep today's date
        }
        else -> {
            cal.add(Calendar.DAY_OF_YEAR, -(fallbackIndex * 6 + 1))
        }
    }

    val day = cal.get(Calendar.DAY_OF_MONTH).toString()
    val month = SimpleDateFormat("MMM", Locale.US).format(cal.time)
    return day to month
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHighlightOverlay(
    availableStories: List<StorySlide>,
    initialSelectedIds: Set<String> = emptySet(),
    initialStep: CreateHighlightStep = CreateHighlightStep.SELECT_STORIES,
    defaultCoverKey: String = StarterShowcase.ASSET_COFFEE,
    onSaveHighlightSlides: (
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()

    val pool = remember(availableStories) {
        availableStories.distinctBy { it.id.ifBlank { it.imageKey + it.caption } }
    }

    var step by remember(initialStep) { mutableStateOf(initialStep) }
    var selectedIds by remember(initialSelectedIds) {
        mutableStateOf(
            initialSelectedIds.filter { id -> pool.any { it.id == id } }.toSet()
        )
    }

    val chosenSlides = remember(pool, selectedIds) {
        pool.filter { it.id in selectedIds }
    }

    var highlightTitle by remember { mutableStateOf("") }
    var coverImageKey by remember {
        mutableStateOf(
            chosenSlides.firstOrNull()?.imageKey?.ifBlank { defaultCoverKey }
                ?: pool.firstOrNull()?.imageKey?.ifBlank { defaultCoverKey }
                ?: defaultCoverKey
        )
    }
    var hasCustomCover by remember { mutableStateOf(false) }
    var showEditCoverSheet by remember { mutableStateOf(false) }
    var isEncodingCover by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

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
                    hasCustomCover = true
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

    BackHandler(enabled = !isSaving) {
        if (step == CreateHighlightStep.TITLE_AND_COVER) {
            step = CreateHighlightStep.SELECT_STORIES
        } else {
            onDismiss()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("create_highlight_overlay"),
        color = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            when (step) {
                CreateHighlightStep.SELECT_STORIES -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier.testTag("new_highlight_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.new_highlight_screen_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                if (!hasCustomCover) {
                                    coverImageKey = chosenSlides.firstOrNull()?.imageKey
                                        ?.ifBlank { defaultCoverKey }
                                        ?: defaultCoverKey
                                }
                                step = CreateHighlightStep.TITLE_AND_COVER
                            },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.testTag("new_highlight_next_button")
                        ) {
                            Text(
                                text = stringResource(R.string.highlight_next_action),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selectedIds.isNotEmpty()) {
                                    palette.actionBlue
                                } else {
                                    palette.mutedInk.copy(alpha = 0.55f)
                                }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                    if (pool.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_archive_stories_for_highlight),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedInk,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("new_highlight_stories_grid"),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                items = pool,
                                key = { idx, slide -> slide.id.ifBlank { "hl_tile_${idx}_${slide.imageKey}" } }
                            ) { index, slide ->
                                val isSelected = slide.id in selectedIds
                                val (dayText, monthText) = remember(slide.timeLabel, index) {
                                    formatHighlightArchiveDateBadge(slide.timeLabel, index)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.62f)
                                        .background(palette.surfaceElevated)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.dp, palette.actionBlue)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            selectedIds = if (isSelected) {
                                                selectedIds - slide.id
                                            } else {
                                                (selectedIds + slide.id).take(50).toSet()
                                            }
                                        }
                                        .testTag("new_highlight_story_tile_${slide.id}")
                                ) {
                                    PixgramMediaImage(
                                        imageKey = slide.imageKey.ifBlank { defaultCoverKey },
                                        contentDescription = slide.caption.ifBlank { "$dayText $monthText" },
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(palette.actionBlue.copy(alpha = 0.14f))
                                        )
                                    }

                                    // Date badge pill (top-left) matching reference screenshot
                                    Surface(
                                        color = palette.canvas.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .border(
                                                0.5.dp,
                                                palette.hairline.copy(alpha = 0.7f),
                                                RoundedCornerShape(7.dp)
                                            )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = dayText,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 16.sp
                                                ),
                                                color = palette.ink
                                            )
                                            Text(
                                                text = monthText,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    lineHeight = 12.sp
                                                ),
                                                color = palette.mutedInk
                                            )
                                        }
                                    }

                                    if (slide.isVideo) {
                                        Surface(
                                            color = palette.overlayScrim,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Checkbox (bottom-right) matching reference screenshot
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(7.dp)
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                if (isSelected) palette.actionBlue
                                                else Color.Black.copy(alpha = 0.16f)
                                            )
                                            .border(
                                                width = if (isSelected) 0.dp else 1.5.dp,
                                                color = if (isSelected) palette.actionBlue else Color.White.copy(alpha = 0.9f),
                                                shape = RoundedCornerShape(5.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CreateHighlightStep.TITLE_AND_COVER -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (!isSaving) step = CreateHighlightStep.SELECT_STORIES },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("highlight_title_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = palette.ink
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.highlight_title_step_header),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = {
                                val slidesToSave = chosenSlides.ifEmpty { pool.take(1) }
                                if (slidesToSave.isNotEmpty() && !isSaving && !isEncodingCover) {
                                    isSaving = true
                                    val cleanTitle = highlightTitle.trim().ifBlank { "Highlights" }
                                    onSaveHighlightSlides(
                                        null,
                                        cleanTitle,
                                        coverImageKey.ifBlank { defaultCoverKey },
                                        slidesToSave
                                    ) { ok ->
                                        isSaving = false
                                        if (ok) onDismiss()
                                    }
                                }
                            },
                            enabled = !isSaving && !isEncodingCover && (chosenSlides.isNotEmpty() || pool.isNotEmpty()),
                            modifier = Modifier.testTag("highlight_title_done_button")
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.actionBlue
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.highlight_done_action),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.actionBlue
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .imePadding()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(64.dp))

                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, palette.hairline, CircleShape)
                                .padding(4.dp)
                                .clickable(enabled = !isSaving && !isEncodingCover) {
                                    showEditCoverSheet = true
                                }
                                .testTag("highlight_title_cover_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            PixgramMediaImage(
                                imageKey = coverImageKey.ifBlank { defaultCoverKey },
                                contentDescription = stringResource(R.string.highlight_cover_image_label),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(0.75.dp, palette.hairline, CircleShape)
                            )
                            if (isEncodingCover) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = palette.ink
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        TextButton(
                            onClick = { showEditCoverSheet = true },
                            enabled = !isSaving && !isEncodingCover,
                            modifier = Modifier.testTag("highlight_edit_cover_button")
                        ) {
                            Text(
                                text = stringResource(R.string.edit_cover_action),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.actionBlue
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (highlightTitle.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.highlights_default_placeholder),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.mutedInk.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center
                                )
                            }
                            BasicTextField(
                                value = highlightTitle,
                                onValueChange = { if (it.length <= 40) highlightTitle = it },
                                singleLine = true,
                                enabled = !isSaving,
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    color = palette.ink,
                                    textAlign = TextAlign.Center
                                ),
                                cursorBrush = SolidColor(palette.actionBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("highlight_title_step_input")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditCoverSheet) {
        val coverSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val coverChoices = remember(chosenSlides, pool, defaultCoverKey) {
            buildList {
                chosenSlides.forEachIndexed { idx, s ->
                    if (s.imageKey.isNotBlank()) {
                        add(s.imageKey to if (idx == 0) "Cover 1" else "Story ${idx + 1}")
                    }
                }
                add(StarterShowcase.ASSET_COFFEE to "Cafe")
                add(StarterShowcase.ASSET_COAST to "Coast")
                add(StarterShowcase.ASSET_ARCHITECTURE to "Studio")
                add(StarterShowcase.ASSET_NEON to "Night")
                if (coverImageKey.isNotBlank()) {
                    add(0, coverImageKey to "Current")
                }
            }.distinctBy { it.first }
        }

        ModalBottomSheet(
            onDismissRequest = { showEditCoverSheet = false },
            sheetState = coverSheetState,
            containerColor = palette.canvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.choose_cover_photo_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(coverChoices, key = { it.first }) { (key, label) ->
                        val isCurrent = coverImageKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(66.dp)
                                .clickable {
                                    coverImageKey = key
                                    hasCustomCover = true
                                    showEditCoverSheet = false
                                }
                                .testTag("highlight_cover_choice_$label")
                        ) {
                            PixgramMediaImage(
                                imageKey = key,
                                contentDescription = label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isCurrent) 2.5.dp else 1.dp,
                                        color = if (isCurrent) palette.actionBlue else palette.hairline,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) palette.ink else palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        showEditCoverSheet = false
                        runCatching {
                            coverPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("highlight_cover_device_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.upload_cover_photo_action),
                        color = palette.ink
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
