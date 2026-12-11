package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.StoredDirectMessage
import com.example.data.model.CreatorSpotlight
import com.example.data.model.NoteBubble
import com.example.ui.components.NotesTray
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.saveMessagesBackgroundToAppFiles
import com.example.ui.theme.PixgramTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val GOOGLE_ACCOUNT_YOUTUBE_HELP_URL =
    "https://support.google.com/accounts/answer/40039?hl=en&p=youtube"
const val GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL =
    "https://myaccount.google.com/signinoptions/password"

internal fun isAllowedSupportWebUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.startsWith("https://", ignoreCase = true)
}

@Composable
fun MessagesScreen(
    ownerId: String,
    prefsStore: AccountPreferencesStore,
    isIncognito: Boolean,
    onOpenSupportPage: () -> Unit,
    onOpenCreatorProfile: (handle: String, displayName: String, avatarKey: String) -> Unit,
    onBack: () -> Unit,
    notes: List<NoteBubble> = StarterShowcase.starterNotes,
    ownNote: NoteBubble? = null,
    userAvatarKey: String = "",
    onAddOrEditNote: () -> Unit = {},
    onNoteClick: (NoteBubble) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val uriHandler = LocalUriHandler.current
    val supportUrl = stringResource(R.string.messages_support_url)
    var selectedCreator by remember { mutableStateOf<CreatorSpotlight?>(null) }
    var showBackgroundPicker by remember { mutableStateOf(false) }

    val backgroundMap by prefsStore.messagesBackgroundMap.collectAsStateWithLifecycle()
    val backgroundDimMap by prefsStore.messagesBackgroundDimMap.collectAsStateWithLifecycle()
    val ownerKey = remember(ownerId) { AccountPreferencesStore.normalizeBackgroundOwnerKey(ownerId) }
    val activeBackgroundKey = backgroundMap[ownerKey].orEmpty()
    val activeDimAlpha = backgroundDimMap[ownerKey] ?: AccountPreferencesStore.DEFAULT_MESSAGES_BG_DIM

    val activeThreadCreator = selectedCreator
    if (activeThreadCreator != null) {
        BackHandler { selectedCreator = null }
        CreatorMessageThreadView(
            ownerId = ownerId,
            creator = activeThreadCreator,
            prefsStore = prefsStore,
            backgroundKey = activeBackgroundKey,
            backgroundDimAlpha = activeDimAlpha,
            onOpenBackgroundPicker = { showBackgroundPicker = true },
            onOpenCreatorProfile = {
                onOpenCreatorProfile(
                    activeThreadCreator.handle,
                    activeThreadCreator.displayName,
                    activeThreadCreator.avatarKey
                )
            },
            onBack = { selectedCreator = null },
            modifier = modifier
        )
        if (showBackgroundPicker) {
            MessagesBackgroundPickerSheet(
                ownerId = ownerId,
                currentBackgroundKey = activeBackgroundKey,
                currentDimAlpha = activeDimAlpha,
                prefsStore = prefsStore,
                onDismiss = { showBackgroundPicker = false }
            )
        }
        return
    }

    BackHandler(onBack = onBack)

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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("messages_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.messages_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showBackgroundPicker = true },
                    modifier = Modifier.testTag("messages_background_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = stringResource(R.string.messages_background_action),
                        tint = palette.ink
                    )
                }
                IconButton(
                    onClick = onOpenSupportPage,
                    modifier = Modifier.testTag("messages_top_help_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                        contentDescription = stringResource(R.string.support_page_title),
                        tint = palette.ink
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (activeBackgroundKey.isNotBlank()) {
                    PixgramMediaImage(
                        imageKey = activeBackgroundKey,
                        contentDescription = stringResource(R.string.messages_background_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("messages_inbox_background_image")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.canvas.copy(alpha = activeDimAlpha))
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "messages_notes_tray") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated.copy(
                                alpha = if (activeBackgroundKey.isNotBlank()) 0.92f else 1f
                            ),
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            NotesTray(
                                avatarKey = userAvatarKey,
                                ownNote = ownNote,
                                notes = notes,
                                onAddOrEditOwnNote = onAddOrEditNote,
                                onNoteClick = onNoteClick
                            )
                        }
                    }

                    item(key = "google_support_help_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated.copy(
                                alpha = if (activeBackgroundKey.isNotBlank()) 0.94f else 1f
                            ),
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("messages_google_support_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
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
                                            .background(palette.actionBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.SupportAgent,
                                            contentDescription = null,
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.messages_support_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                        Text(
                                            text = "Google Account • YouTube",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(R.string.messages_support_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.canvas,
                                    border = BorderStroke(0.75.dp, palette.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenSupportPage)
                                        .testTag("messages_support_url_link")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = supportUrl,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = palette.actionBlue,
                                                textDecoration = TextDecoration.Underline
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = stringResource(R.string.open_support_page_action),
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onOpenSupportPage,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_google_support_page_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.open_support_page_action),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            runCatching { uriHandler.openUri(supportUrl) }
                                                .onFailure { onOpenSupportPage() }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("open_google_support_browser_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.open_in_browser_action),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "creator_threads_header") {
                        Text(
                            text = "Creator Inbox",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    items(
                        StarterShowcase.creators.distinctBy { it.handle },
                        key = { "thread_${it.handle}" }
                    ) { creator ->
                        val stored = remember(ownerId, creator.handle, selectedCreator) {
                            prefsStore.loadMessagesForThread(ownerId, creator.handle)
                        }
                        val previewText = stored.lastOrNull()?.text
                            ?: "Welcome to /u/${creator.handle} — ${creator.tagline}"

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.canvas.copy(
                                alpha = if (activeBackgroundKey.isNotBlank()) 0.90f else 1f
                            ),
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCreator = creator }
                                .testTag("message_thread_${creator.handle}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PixgramMediaImage(
                                    imageKey = creator.avatarKey,
                                    contentDescription = creator.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .border(0.75.dp, palette.hairline, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = creator.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "/u/${creator.handle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = creator.displayName,
                                    tint = palette.mutedInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBackgroundPicker) {
        MessagesBackgroundPickerSheet(
            ownerId = ownerId,
            currentBackgroundKey = activeBackgroundKey,
            currentDimAlpha = activeDimAlpha,
            prefsStore = prefsStore,
            onDismiss = { showBackgroundPicker = false }
        )
    }
}

@Composable
private fun CreatorMessageThreadView(
    ownerId: String,
    creator: CreatorSpotlight,
    prefsStore: AccountPreferencesStore,
    backgroundKey: String,
    backgroundDimAlpha: Float,
    onOpenBackgroundPicker: () -> Unit,
    onOpenCreatorProfile: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    var messages by remember(ownerId, creator.handle) {
        mutableStateOf(prefsStore.loadMessagesForThread(ownerId, creator.handle))
    }
    var draftText by remember { mutableStateOf("") }

    val seedIntro = remember(creator) {
        StoredDirectMessage(
            id = "intro_${creator.handle}",
            text = "Hey! Thanks for visiting /u/${creator.handle}. ${creator.tagline}. Send a note anytime.",
            isFromMe = false,
            timestampLabel = "Creator note"
        )
    }
    val timeline = remember(seedIntro, messages) {
        listOf(seedIntro) + messages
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
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("message_thread_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                PixgramMediaImage(
                    imageKey = creator.avatarKey,
                    contentDescription = creator.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = creator.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "/u/${creator.handle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                }
                IconButton(
                    onClick = onOpenBackgroundPicker,
                    modifier = Modifier.testTag("messages_background_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = stringResource(R.string.messages_background_action),
                        tint = palette.ink
                    )
                }
                TextButton(
                    onClick = onOpenCreatorProfile,
                    modifier = Modifier.testTag("message_thread_open_profile_button")
                ) {
                    Text(
                        text = stringResource(R.string.messages_view_profile_action),
                        color = palette.actionBlue
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (backgroundKey.isNotBlank()) {
                    PixgramMediaImage(
                        imageKey = backgroundKey,
                        contentDescription = stringResource(R.string.messages_background_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("messages_thread_background_image")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.canvas.copy(alpha = backgroundDimAlpha))
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                items(timeline.distinctBy { it.id }, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromMe) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.isFromMe) palette.ink else palette.surfaceElevated,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isFromMe) palette.canvas else palette.ink
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = msg.timestampLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isFromMe) {
                                        palette.canvas.copy(alpha = 0.72f)
                                    } else {
                                        palette.mutedInk
                                    }
                                )
                            }
                        }
                    }
                }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text(stringResource(R.string.messages_type_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("messages_composer_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = draftText.trim()
                        if (trimmed.isNotEmpty()) {
                            messages = prefsStore.appendMessageToThread(ownerId, creator.handle, trimmed)
                            draftText = ""
                        }
                    },
                    enabled = draftText.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (draftText.trim().isNotEmpty()) palette.ink else palette.surfaceElevated)
                        .testTag("messages_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.messages_send_action),
                        tint = if (draftText.trim().isNotEmpty()) palette.canvas else palette.mutedInk
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessagesBackgroundPickerSheet(
    ownerId: String,
    currentBackgroundKey: String,
    currentDimAlpha: Float,
    prefsStore: AccountPreferencesStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val scope = rememberCoroutineScope()
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    saveMessagesBackgroundToAppFiles(context, ownerId, uri)
                }
                if (savedPath != null) {
                    prefsStore.setMessagesBackground(ownerId, savedPath)
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("messages_background_picker_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.messages_background_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.messages_background_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.ink
                    )
                }
            }

            // Live preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceElevated)
                    .border(0.75.dp, palette.hairline, RoundedCornerShape(16.dp))
                    .testTag("messages_bg_live_preview"),
                contentAlignment = Alignment.Center
            ) {
                if (currentBackgroundKey.isNotBlank()) {
                    PixgramMediaImage(
                        imageKey = currentBackgroundKey,
                        contentDescription = stringResource(R.string.messages_background_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.canvas.copy(alpha = currentDimAlpha))
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.94f)
                    ) {
                        Text(
                            text = AccountPreferencesStore.formatMessagesBackgroundLabel(currentBackgroundKey),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            pickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("messages_bg_pick_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.ink
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.messages_background_pick_photo),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (currentBackgroundKey.isNotBlank()) {
                    TextButton(
                        onClick = { prefsStore.setMessagesBackground(ownerId, "") },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("messages_bg_reset_button")
                    ) {
                        Text(
                            text = stringResource(R.string.messages_background_reset),
                            color = palette.badgeRed
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.messages_background_presets_label),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.mutedInk
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(StarterShowcase.messagesWallpaperPresets, key = { it.first }) { (assetKey, label) ->
                    val chosen = currentBackgroundKey == assetKey
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(86.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { prefsStore.setMessagesBackground(ownerId, assetKey) }
                            .testTag("messages_bg_preset_$assetKey")
                    ) {
                        PixgramMediaImage(
                            imageKey = assetKey,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(86.dp)
                                .height(58.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (chosen) 2.5.dp else 0.75.dp,
                                    color = if (chosen) palette.actionBlue else palette.hairline,
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (chosen) palette.ink else palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (currentBackgroundKey.isNotBlank()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.messages_background_dim_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.ink
                        )
                        Text(
                            text = "${(currentDimAlpha * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mutedInk
                        )
                    }
                    Slider(
                        value = currentDimAlpha,
                        onValueChange = { prefsStore.setMessagesBackgroundDim(ownerId, it) },
                        valueRange = 0.15f..0.78f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("messages_bg_dim_slider")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleSupportWebPageScreen(
    url: String = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL,
    title: String = stringResource(R.string.support_page_title),
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = PixgramTheme.palette
    val uriHandler = LocalUriHandler.current
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            val currentWebView = webViewRef
            webViewRef = null
            if (currentWebView != null) {
                runCatching {
                    currentWebView.stopLoading()
                    (currentWebView.parent as? ViewGroup)?.removeView(currentWebView)
                    currentWebView.removeAllViews()
                    currentWebView.destroy()
                }
            }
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("support_page_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = url,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("support_page_url_text")
                    )
                }
                IconButton(
                    onClick = {
                        loadError = null
                        isLoading = true
                        runCatching { webViewRef?.reload() }.onFailure {
                            isLoading = false
                            loadError = "Unable to reload page. Open in browser instead."
                        }
                    },
                    modifier = Modifier.testTag("support_page_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload",
                        tint = palette.ink
                    )
                }
                IconButton(
                    onClick = {
                        runCatching { uriHandler.openUri(url) }.onFailure {
                            isLoading = false
                            loadError = "No external browser found on this device."
                        }
                    },
                    modifier = Modifier.testTag("support_page_browser_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = stringResource(R.string.open_in_browser_action),
                        tint = palette.ink
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.actionBlue
                )
            } else {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            }

            if (loadError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.widthIn(max = 440.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.messages_support_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.actionBlue,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = loadError ?: "Unable to load support page right now.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedInk,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.support_offline_checklist_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = stringResource(R.string.support_offline_checklist_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    loadError = null
                                    isLoading = true
                                    if (isAllowedSupportWebUrl(url)) {
                                        runCatching { webViewRef?.loadUrl(url) }.onFailure {
                                            isLoading = false
                                            loadError = "Unable to load in-app page. Open in browser instead."
                                        }
                                    } else {
                                        isLoading = false
                                        loadError = "Invalid support URL."
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.ink,
                                    contentColor = palette.canvas
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("support_page_retry_button")
                            ) {
                                Text(stringResource(R.string.try_again_action))
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(url) }.onFailure {
                                        loadError = "No external browser found on this device."
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("support_page_fallback_browser_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.open_in_browser_action),
                                    color = palette.ink
                                )
                            }
                        }
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        try {
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.useWideViewPort = true
                                settings.loadWithOverviewMode = true
                                settings.setSupportZoom(true)
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        if (newProgress >= 90) {
                                            isLoading = false
                                        }
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, pageUrl: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        loadError = null
                                    }

                                    override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                        isLoading = false
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val targetUri = request?.url ?: return false
                                        return if (targetUri.scheme.equals("https", ignoreCase = true)) {
                                            false
                                        } else {
                                            runCatching { uriHandler.openUri(targetUri.toString()) }
                                            true
                                        }
                                    }

                                    override fun onReceivedError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        error: WebResourceError?
                                    ) {
                                        if (request?.isForMainFrame == true) {
                                            isLoading = false
                                            loadError = error?.description?.toString()
                                                ?: "Could not reach support.google.com"
                                        }
                                    }

                                    override fun onReceivedHttpError(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                        errorResponse: WebResourceResponse?
                                    ) {
                                        if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400) {
                                            isLoading = false
                                            loadError = "Support page returned HTTP ${errorResponse?.statusCode}. Please try again."
                                        }
                                    }

                                    override fun onReceivedSslError(
                                        view: WebView?,
                                        handler: SslErrorHandler?,
                                        error: SslError?
                                    ) {
                                        handler?.cancel()
                                        isLoading = false
                                        loadError = "Secure connection to Google Support failed. Please check device date & time."
                                    }
                                }
                                webViewRef = this
                                if (isAllowedSupportWebUrl(url)) {
                                    loadUrl(url)
                                } else {
                                    isLoading = false
                                    loadError = "Unsupported support URL."
                                }
                            }
                        } catch (t: Throwable) {
                            isLoading = false
                            loadError = t.localizedMessage
                                ?: "In-app web viewer unavailable on this device. Open in browser instead."
                            View(ctx)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("support_page_webview")
                )
            }
        }
    }
}
