package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.delay

private val Mar10Red = Color(0xFFE52521)
private val Mar10Gold = Color(0xFFFBD000)
private val Mar10Blue = Color(0xFF049CD8)

@Composable
fun Mar10DayBannerCard(
    coinCount: Int,
    onTapCoin: () -> Unit,
    onOpenHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    var blockPressed by remember { mutableStateOf(false) }
    val blockScale by animateFloatAsState(
        targetValue = if (blockPressed) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "mar10_block_scale"
    )

    LaunchedEffect(blockPressed) {
        if (blockPressed) {
            delay(130L)
            blockPressed = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Mar10Gold.copy(alpha = 0.65f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mar10_day_banner_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            PixgramMediaImage(
                imageKey = StarterShowcase.ASSET_MAR10_BANNER,
                contentDescription = stringResource(R.string.mar10_day_title),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.78f),
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.35f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Mar10Red
                        ) {
                            Text(
                                text = stringResource(R.string.mar10_day_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(0.75.dp, Mar10Gold.copy(alpha = 0.75f)),
                            modifier = Modifier.testTag("mar10_coin_count_badge")
                        ) {
                            Text(
                                text = "🪙 ${stringResource(R.string.mar10_coins_label, coinCount)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Mar10Gold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.mar10_day_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.mar10_day_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Mar10Gold,
                        border = BorderStroke(2.dp, Color(0xFF8C5A00)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .scale(blockScale)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                blockPressed = true
                                onTapCoin()
                            }
                            .testTag("mar10_coin_block_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "?",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF4A2B00)
                            )
                        }
                    }
                    Button(
                        onClick = onOpenHub,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Mar10Blue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("mar10_open_hub_button")
                    ) {
                        Text(
                            text = "MAR10",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Mar10DayCelebrationSheet(
    coinCount: Int,
    onTapCoin: () -> Unit,
    isSignedIn: Boolean,
    onPostMar10Story: () -> Unit,
    onCreateMar10Short: () -> Unit,
    onApplyMar10Banner: () -> Unit,
    onApplyMar10Wallpaper: () -> Unit,
    onOpenMar10Note: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PixgramTheme.palette
    var blockPressed by remember { mutableStateOf(false) }
    val blockScale by animateFloatAsState(
        targetValue = if (blockPressed) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = 500f),
        label = "mar10_sheet_block_scale"
    )

    LaunchedEffect(blockPressed) {
        if (blockPressed) {
            delay(130L)
            blockPressed = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("mar10_celebration_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Mar10Red
                    ) {
                        Text(
                            text = stringResource(R.string.mar10_day_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.mar10_day_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("mar10_close_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = palette.ink
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Mar10Gold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                    ) {
                        PixgramMediaImage(
                            imageKey = StarterShowcase.ASSET_MAR10_BANNER,
                            contentDescription = stringResource(R.string.mar10_day_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.35f),
                                            Color.Black.copy(alpha = 0.80f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Mar10Gold,
                                border = BorderStroke(2.dp, Color(0xFF8C5A00)),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .size(62.dp)
                                    .scale(blockScale)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        blockPressed = true
                                        onTapCoin()
                                    }
                                    .testTag("mar10_sheet_coin_block")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "?",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                        color = Color(0xFF4A2B00)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.Black.copy(alpha = 0.55f),
                                    border = BorderStroke(0.75.dp, Mar10Gold),
                                    modifier = Modifier.testTag("mar10_sheet_coin_count")
                                ) {
                                    Text(
                                        text = "🪙 ${stringResource(R.string.mar10_coins_label, coinCount)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Mar10Gold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.mar10_coin_tap_hint),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = stringResource(R.string.mar10_day_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            item {
                Mar10ActionTile(
                    icon = Icons.Outlined.AutoAwesome,
                    accent = Mar10Red,
                    title = stringResource(R.string.mar10_post_story_action),
                    subtitle = if (isSignedIn) "Pre-load retro MAR10 banner & stickers" else "Sign in to publish your MAR10 Story",
                    tag = "mar10_post_story_button",
                    onClick = onPostMar10Story
                )
            }

            item {
                Mar10ActionTile(
                    icon = Icons.Filled.MovieCreation,
                    accent = Mar10Blue,
                    title = stringResource(R.string.mar10_post_short_action),
                    subtitle = if (isSignedIn) "Includes MAR10 Retro Chiptune Beat (8-Bit)" else "Sign in to create a MAR10 Short",
                    tag = "mar10_create_short_button",
                    onClick = onCreateMar10Short
                )
            }

            item {
                Mar10ActionTile(
                    icon = Icons.Outlined.PhotoLibrary,
                    accent = Mar10Gold,
                    title = stringResource(R.string.mar10_apply_banner_action),
                    subtitle = if (isSignedIn) "Sets the 16-bit MAR10 backdrop on your profile" else "Sign in to customize your profile banner",
                    tag = "mar10_apply_banner_button",
                    onClick = onApplyMar10Banner
                )
            }

            item {
                Mar10ActionTile(
                    icon = Icons.Outlined.Wallpaper,
                    accent = Color(0xFF43B047),
                    title = stringResource(R.string.mar10_apply_wallpaper_action),
                    subtitle = "Sets the starry MAR10 Night backdrop in Messages",
                    tag = "mar10_apply_wallpaper_button",
                    onClick = onApplyMar10Wallpaper
                )
            }

            item {
                Mar10ActionTile(
                    icon = Icons.Outlined.EditNote,
                    accent = Color(0xFF9C27B0),
                    title = stringResource(R.string.mar10_add_note_action),
                    subtitle = if (isSignedIn) "Post a MAR10 Note with 8-bit chiptune & coin GIF" else "Sign in to share a MAR10 Note",
                    tag = "mar10_add_note_button",
                    onClick = onOpenMar10Note
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun Mar10ActionTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(0.75.dp, palette.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.mutedInk
            )
        }
    }
}
