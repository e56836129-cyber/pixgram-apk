package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FeedPost
import com.example.data.model.StorySlide
import com.example.ui.theme.PixgramTheme

@Composable
fun RepostAttributionBanner(
    reposterHandle: String,
    originalAuthorHandle: String,
    mediaKindLabel: String,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.surfaceElevated,
        border = BorderStroke(0.6.dp, palette.hairline),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Repeat,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(
                    R.string.reposted_by_banner,
                    reposterHandle.removePrefix("@"),
                    mediaKindLabel,
                    originalAuthorHandle.removePrefix("@")
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepostConfirmBottomSheet(
    mediaLabel: String,
    authorHandle: String,
    imageKey: String,
    initialCaption: String,
    onConfirmRepost: (extraCaption: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PixgramTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteInput by remember(authorHandle, initialCaption) { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = null,
                    tint = palette.actionBlue,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.repost_sheet_title, mediaLabel),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        PixgramMediaImage(
                            imageKey = imageKey,
                            contentDescription = initialCaption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${authorHandle.removePrefix("@")} • $mediaLabel",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (initialCaption.isNotBlank()) {
                            Text(
                                text = initialCaption,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it.take(400) },
                placeholder = { Text(stringResource(R.string.repost_note_hint)) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("repost_note_input")
            )

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("repost_cancel_button")
                ) {
                    Text(stringResource(R.string.cancel_action), color = palette.ink)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onConfirmRepost(noteInput)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("repost_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Repeat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.repost_confirm_action))
                }
            }
        }
    }
}

@Composable
fun RepostPostBottomSheet(
    post: FeedPost,
    onConfirmRepost: (extraCaption: String) -> Unit,
    onDismiss: () -> Unit
) {
    RepostConfirmBottomSheet(
        mediaLabel = post.resolveRepostKindLabel(),
        authorHandle = post.repostOfAuthorHandle.ifBlank { post.authorHandle },
        imageKey = post.imageKey,
        initialCaption = post.caption,
        onConfirmRepost = onConfirmRepost,
        onDismiss = onDismiss
    )
}

@Composable
fun RepostStoryBottomSheet(
    slide: StorySlide,
    authorHandle: String,
    onConfirmRepost: (extraCaption: String) -> Unit,
    onDismiss: () -> Unit
) {
    RepostConfirmBottomSheet(
        mediaLabel = "Story",
        authorHandle = authorHandle,
        imageKey = slide.imageKey,
        initialCaption = slide.caption,
        onConfirmRepost = onConfirmRepost,
        onDismiss = onDismiss
    )
}
