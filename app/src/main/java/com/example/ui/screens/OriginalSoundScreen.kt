package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.SoundPreviewPlayer
import com.example.ui.components.formatCount
import com.example.ui.theme.PixgramTheme
import kotlin.math.abs
import kotlin.math.sin

data class OriginalSoundTarget(
    val title: String,
    val authorHandle: String,
    val coverImageKey: String,
    val source: String = PostItem.SOUND_ORIGINAL,
    val externalUrl: String = "",
    val previewUrl: String = ""
)

@Composable
fun OriginalSoundScreen(
    soundTarget: OriginalSoundTarget,
    allShorts: List<FeedPost>,
    onUseSound: (SelectedAudioTrack) -> Unit,
    onOpenAudioLibrary: () -> Unit = {},
    onOpenCreatorProfile: (handle: String, avatarKey: String) -> Unit,
    onSelectShort: (FeedPost) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val soundPlayer = remember { SoundPreviewPlayer() }
    var isPlaying by remember { mutableStateOf(false) }

    DisposableEffect(soundTarget.title, soundTarget.previewUrl) {
        onDispose {
            soundPlayer.stop()
        }
    }

    val matchingShorts = remember(allShorts, soundTarget) {
        val exact = allShorts.filter { short ->
            StarterShowcase.resolveSoundTitle(short).equals(soundTarget.title, ignoreCase = true)
        }
        exact.ifEmpty { allShorts }
    }

    val waveAnim = rememberInfiniteTransition(label = "soundWaveform")
    val wavePhase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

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
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        soundPlayer.stop()
                        onBack()
                    },
                    modifier = Modifier.testTag("original_sound_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.original_sound_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Listen to \"${soundTarget.title}\" by /u/${soundTarget.authorHandle} on Pixgram Shorts"
                            )
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share sound"))
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.cd_share_post),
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
                    item(key = "sound_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Cover Art with Play/Pause preview overlay
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, palette.hairline, RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (isPlaying) {
                                                soundPlayer.stop()
                                                isPlaying = false
                                            } else {
                                                isPlaying = true
                                                soundPlayer.start(
                                                    scope = scope,
                                                    seedKey = soundTarget.title,
                                                    audioUrl = soundTarget.previewUrl,
                                                    context = context,
                                                    onFinished = { isPlaying = false }
                                                )
                                            }
                                        }
                                        .testTag("original_sound_preview_toggle"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    PixgramMediaImage(
                                        imageKey = soundTarget.coverImageKey,
                                        contentDescription = soundTarget.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.overlayScrim,
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) {
                                                    stringResource(R.string.pause_sound_action)
                                                } else {
                                                    stringResource(R.string.preview_sound_action)
                                                },
                                                tint = palette.overlayText,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = soundTarget.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("original_sound_title_text")
                                    )
                                    val isSpotify = soundTarget.source == PostItem.SOUND_SPOTIFY
                                    if (isSpotify) {
                                        Text(
                                            text = "Spotify Audio",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFF1DB954)
                                        )
                                    }
                                    Text(
                                        text = if (isSpotify) {
                                            "Artist: ${soundTarget.authorHandle}"
                                        } else {
                                            "Original audio by /u/${soundTarget.authorHandle}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.actionBlue,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                soundPlayer.stop()
                                                isPlaying = false
                                                onOpenCreatorProfile(soundTarget.authorHandle, soundTarget.coverImageKey)
                                            }
                                            .padding(vertical = 2.dp)
                                            .testTag("original_sound_creator_link")
                                    )
                                    Text(
                                        text = "${matchingShorts.size} Short${if (matchingShorts.size == 1) "" else "s"} • ${if (isPlaying) "Playing preview" else "Tap artwork to preview"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                            }

                            // Audio Waveform Strip
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isPlaying) {
                                            soundPlayer.stop()
                                            isPlaying = false
                                        } else {
                                            isPlaying = true
                                            soundPlayer.start(
                                                scope = scope,
                                                seedKey = soundTarget.title,
                                                audioUrl = soundTarget.previewUrl,
                                                context = context,
                                                onFinished = { isPlaying = false }
                                            )
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = palette.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(26.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (i in 0 until 24) {
                                            val heightFraction = if (isPlaying) {
                                                0.25f + 0.72f * abs(sin(wavePhase + i * 0.45f))
                                            } else {
                                                0.22f + 0.45f * abs(sin(i * 0.65f))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height((24 * heightFraction).dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (isPlaying) palette.ink else palette.mutedInk.copy(alpha = 0.55f)
                                                    )
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isPlaying) "Pause" else "Play",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                            }

                            // Primary "Use sound" CTA + Spotify/Audio Actions
                            Button(
                                onClick = {
                                    soundPlayer.stop()
                                    isPlaying = false
                                    onUseSound(
                                        SelectedAudioTrack(
                                            title = soundTarget.title,
                                            authorHandle = soundTarget.authorHandle,
                                            source = soundTarget.source,
                                            externalUrl = soundTarget.externalUrl,
                                            previewUrl = soundTarget.previewUrl,
                                            artworkUrl = soundTarget.coverImageKey
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.ink,
                                    contentColor = palette.canvas
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("original_sound_use_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.use_sound_action),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        soundPlayer.stop()
                                        isPlaying = false
                                        onOpenAudioLibrary()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("original_sound_import_spotify_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = Color(0xFF1DB954),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.import_spotify_music_title),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (soundTarget.externalUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(soundTarget.externalUrl))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("original_sound_open_spotify_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                            tint = Color(0xFF1DB954),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.open_in_spotify_action),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }

                    item(key = "shorts_grid_title") {
                        Text(
                            text = stringResource(R.string.shorts_using_sound),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }

                    val rows = matchingShorts.chunked(3)
                    items(rows.size, key = { "sound_row_$it" }) { rowIdx ->
                        val rowItems = rows[rowIdx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (col in 0 until 3) {
                                val short = rowItems.getOrNull(col)
                                if (short != null) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.68f)
                                            .clickable {
                                                soundPlayer.stop()
                                                isPlaying = false
                                                onSelectShort(short)
                                            }
                                            .testTag("sound_short_tile_${short.id}")
                                    ) {
                                        PixgramMediaImage(
                                            imageKey = short.imageKey,
                                            contentDescription = short.caption,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            color = palette.overlayScrim,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = palette.overlayText,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = formatCount(short.likesCount),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.overlayText
                                                )
                                            }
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
