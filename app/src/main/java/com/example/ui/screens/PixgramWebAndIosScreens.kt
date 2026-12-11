package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TabletMac
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.LoginDeviceSession
import com.example.data.local.PixgramPlatformKind
import com.example.data.model.FeedPost
import com.example.data.model.UserProfile
import com.example.ui.components.formatCount
import com.example.ui.components.safeStartShareChooser
import com.example.ui.theme.PixgramTheme

internal fun escapeHtmlForPixgramWeb(input: String): String = buildString(input.length) {
    input.forEach { ch ->
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(ch)
        }
    }
}

internal fun buildPixgramWebPortalHtml(
    profile: UserProfile?,
    feedPosts: List<FeedPost>,
    shortsPosts: List<FeedPost>,
    desktopLayout: Boolean
): String {
    val handle = escapeHtmlForPixgramWeb(profile?.username?.ifBlank { "pixgram" } ?: "pixgram")
    val displayName = escapeHtmlForPixgramWeb(profile?.displayName?.ifBlank { "Pixgram Creator" } ?: "Pixgram Creator")
    val visiblePosts = (shortsPosts.take(2) + feedPosts).distinctBy { it.id }.take(6)
    val columnsCss = if (desktopLayout) "repeat(2, minmax(0, 1fr))" else "1fr"
    val maxWidthCss = if (desktopLayout) "880px" else "440px"
    val cardsHtml = if (visiblePosts.isEmpty()) {
        """<div class="empty">Publish posts or Shorts in Pixgram to see them synced live on Pixgram Web.</div>"""
    } else {
        visiblePosts.joinToString("\n") { post ->
            val author = escapeHtmlForPixgramWeb(post.authorHandle.ifBlank { "creator" })
            val caption = escapeHtmlForPixgramWeb(post.caption.ifBlank { "Visual update on Pixgram" }.take(110))
            val badge = if (post.isVideoPost) "SHORT / VIDEO" else "PHOTO"
            val likes = escapeHtmlForPixgramWeb(formatCount(post.likesCount))
            """
            <article class="card">
              <div class="card-top">
                <span class="handle">@$author</span>
                <span class="badge">$badge</span>
              </div>
              <p class="caption">$caption</p>
              <div class="meta">$likes likes &bull; Synced to Web</div>
            </article>
            """.trimIndent()
        }
    }
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <style>
            * { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
            body { margin: 0; background: #0f1116; color: #f5f7fb; padding: 14px; }
            .shell { max-width: $maxWidthCss; margin: 0 auto; }
            .nav { display: flex; align-items: center; justify-content: space-between; padding: 10px 14px; background: #171a22; border-radius: 14px; border: 1px solid #262b38; margin-bottom: 12px; }
            .brand { font-weight: 800; font-size: 16px; letter-spacing: 0.3px; }
            .pill { font-size: 11px; padding: 4px 10px; border-radius: 999px; background: #22304d; color: #8ab4ff; font-weight: 600; }
            .grid { display: grid; grid-template-columns: $columnsCss; gap: 10px; }
            .card { background: #171a22; border: 1px solid #262b38; border-radius: 14px; padding: 12px; }
            .card-top { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
            .handle { font-weight: 700; font-size: 13px; color: #ffffff; }
            .badge { font-size: 10px; font-weight: 700; padding: 3px 7px; border-radius: 6px; background: #262b38; color: #b8c2d9; }
            .caption { margin: 0 0 8px 0; font-size: 13px; line-height: 1.4; color: #d6dce8; }
            .meta { font-size: 11px; color: #8e98ad; }
            .empty { background: #171a22; border: 1px solid #262b38; border-radius: 14px; padding: 18px; color: #b8c2d9; font-size: 13px; text-align: center; }
          </style>
        </head>
        <body>
          <div class="shell">
            <header class="nav">
              <div>
                <div class="brand">Pixgram Web</div>
                <div class="meta">$displayName &bull; @$handle</div>
              </div>
              <span class="pill">${if (desktopLayout) "Desktop Grid" else "Mobile Web"}</span>
            </header>
            <section class="grid">
              $cardsHtml
            </section>
          </div>
        </body>
        </html>
    """.trimIndent()
}

@Composable
fun PixgramWebScreen(
    profile: UserProfile?,
    feedPosts: List<FeedPost>,
    shortsPosts: List<FeedPost>,
    isDesktopLayout: Boolean,
    onSetDesktopLayout: (Boolean) -> Unit,
    linkedWebSessions: List<LoginDeviceSession>,
    onLinkWebBrowser: (browserName: String, pairingCode: String) -> Unit,
    onDisconnectWebSession: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val webUrl = remember(profile?.username) {
        AccountPreferencesStore.buildPixgramWebProfileUrl(profile?.username.orEmpty())
    }
    var browserName by remember { mutableStateOf("Chrome Desktop") }
    var pairingCode by remember {
        mutableStateOf(AccountPreferencesStore.generatePlatformPairingCode(PixgramPlatformKind.WEB))
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val portalHtml = remember(profile, feedPosts, shortsPosts, isDesktopLayout) {
        buildPixgramWebPortalHtml(
            profile = profile,
            feedPosts = feedPosts,
            shortsPosts = shortsPosts,
            desktopLayout = isDesktopLayout
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.removeAllViews()
                    wv.destroy()
                }
            }
            webViewRef = null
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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pixgram_web_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pixgram_web_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink
                    )
                    Text(
                        text = webUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.actionBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Pixgram Web URL", webUrl))
                        statusBanner = "Copied $webUrl"
                        Toast.makeText(context, "Copied Web link", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pixgram_web_copy_url_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.web_copy_link_action),
                        tint = palette.ink
                    )
                }
                IconButton(
                    onClick = {
                        safeStartShareChooser(
                            context = context,
                            shareText = "View my profile on Pixgram Web: $webUrl",
                            chooserTitle = context.getString(R.string.pixgram_web_title)
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pixgram_web_share_url_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.web_share_link_action),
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
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!statusBanner.isNullOrBlank()) {
                        item(key = "web_status") {
                            PlatformStatusCard(message = statusBanner.orEmpty())
                        }
                    }

                    item(key = "web_viewport_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Live Web Viewport",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = isDesktopLayout,
                                        onClick = { onSetDesktopLayout(true) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Computer,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.web_desktop_view_label)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.actionBlue.copy(alpha = 0.14f),
                                            selectedLabelColor = palette.actionBlue
                                        ),
                                        modifier = Modifier.testTag("pixgram_web_desktop_chip")
                                    )
                                    FilterChip(
                                        selected = !isDesktopLayout,
                                        onClick = { onSetDesktopLayout(false) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Smartphone,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(stringResource(R.string.web_mobile_view_label)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.actionBlue.copy(alpha = 0.14f),
                                            selectedLabelColor = palette.actionBlue
                                        ),
                                        modifier = Modifier.testTag("pixgram_web_mobile_chip")
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(270.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .testTag("pixgram_web_portal_webview")
                                ) {
                                    AndroidView(
                                        factory = { ctx ->
                                            try {
                                                WebView(ctx).apply {
                                                    settings.javaScriptEnabled = false
                                                    settings.domStorageEnabled = false
                                                    settings.allowFileAccess = false
                                                    settings.allowContentAccess = false
                                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                                    webViewClient = WebViewClient()
                                                    webViewRef = this
                                                    loadDataWithBaseURL(
                                                        "https://pixgram.app/",
                                                        portalHtml,
                                                        "text/html",
                                                        "UTF-8",
                                                        null
                                                    )
                                                }
                                            } catch (_: Throwable) {
                                                View(ctx)
                                            }
                                        },
                                        update = { view ->
                                            (view as? WebView)?.loadDataWithBaseURL(
                                                "https://pixgram.app/",
                                                portalHtml,
                                                "text/html",
                                                "UTF-8",
                                                null
                                            )
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    item(key = "web_pair_browser_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = null,
                                        tint = palette.actionBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Link Web Browser Session",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                                Text(
                                    text = "Pair a desktop or tablet browser with your Pixgram Web session code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Chrome Desktop", "Safari Mac", "Edge Windows", "Firefox Web").forEach { preset ->
                                        FilterChip(
                                            selected = browserName == preset,
                                            onClick = { browserName = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = browserName,
                                    onValueChange = { browserName = it },
                                    label = { Text("Browser name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pixgram_web_browser_name_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = pairingCode,
                                        onValueChange = { pairingCode = it.uppercase().take(12) },
                                        label = { Text("Web pair code") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pixgram_web_pair_code_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            pairingCode = AccountPreferencesStore.generatePlatformPairingCode(
                                                PixgramPlatformKind.WEB
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pixgram_web_new_code_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.web_generate_code_action))
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (!AccountPreferencesStore.isValidPairingCode(pairingCode)) {
                                            statusBanner = "Enter a valid 6+ character pairing code."
                                        } else {
                                            onLinkWebBrowser(browserName, pairingCode)
                                            statusBanner = "Linked $browserName to Pixgram Web."
                                            pairingCode = AccountPreferencesStore.generatePlatformPairingCode(
                                                PixgramPlatformKind.WEB
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pixgram_web_link_browser_button")
                                ) {
                                    Text(stringResource(R.string.web_link_browser_action))
                                }
                            }
                        }
                    }

                    if (linkedWebSessions.isNotEmpty()) {
                        item(key = "web_sessions_header") {
                            Text(
                                text = "Linked Web Browsers (${linkedWebSessions.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.mutedInk
                            )
                        }
                        items(linkedWebSessions, key = { it.sessionId }) { session ->
                            LinkedPlatformSessionRow(
                                session = session,
                                onDisconnect = {
                                    onDisconnectWebSession(session.sessionId)
                                    statusBanner = "Disconnected ${session.deviceName}."
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PixgramIosScreen(
    profile: UserProfile?,
    feedCount: Int,
    shortsCount: Int,
    iosHandoffSyncEnabled: Boolean,
    onSetIosHandoffSyncEnabled: (Boolean) -> Unit,
    linkedIosSessions: List<LoginDeviceSession>,
    onLinkIosDevice: (deviceName: String, pairingCode: String) -> Unit,
    onDisconnectIosSession: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val handoffUrl = remember(profile?.username) {
        AccountPreferencesStore.buildPixgramIosHandoffUrl(profile?.username.orEmpty())
    }
    var iosDeviceName by remember { mutableStateOf("iPhone 16 Pro") }
    var iosPairCode by remember {
        mutableStateOf(AccountPreferencesStore.generatePlatformPairingCode(PixgramPlatformKind.IOS))
    }
    var statusBanner by remember { mutableStateOf<String?>(null) }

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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pixgram_ios_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.pixgram_ios_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink
                    )
                    Text(
                        text = if (profile != null) "@${profile.username} • iPhone & iPad Companion" else "iPhone & iPad Companion",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                IconButton(
                    onClick = {
                        safeStartShareChooser(
                            context = context,
                            shareText = "Open my Pixgram session on iOS: $handoffUrl",
                            chooserTitle = context.getString(R.string.pixgram_ios_title)
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pixgram_ios_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.ios_share_handoff_action),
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
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!statusBanner.isNullOrBlank()) {
                        item(key = "ios_status") {
                            PlatformStatusCard(message = statusBanner.orEmpty())
                        }
                    }

                    item(key = "ios_continuity_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(palette.actionBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhoneIphone,
                                            contentDescription = null,
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.ios_handoff_sync_title),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink
                                        )
                                        Text(
                                            text = "$feedCount Posts • $shortsCount Shorts ready for iPhone & iPad",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedInk
                                        )
                                    }
                                    Switch(
                                        checked = iosHandoffSyncEnabled,
                                        onCheckedChange = onSetIosHandoffSyncEnabled,
                                        modifier = Modifier.testTag("pixgram_ios_sync_switch")
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.ios_handoff_sync_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Pixgram iOS Handoff", handoffUrl))
                                            statusBanner = "Copied iOS Handoff link."
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("pixgram_ios_copy_handoff_button")
                                    ) {
                                        Text("Copy Handoff", color = palette.ink)
                                    }
                                    Button(
                                        onClick = {
                                            safeStartShareChooser(
                                                context = context,
                                                shareText = "Continue on Pixgram iOS App: $handoffUrl",
                                                chooserTitle = context.getString(R.string.ios_share_handoff_action)
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.actionBlue,
                                            contentColor = palette.overlayText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("pixgram_ios_send_handoff_button")
                                    ) {
                                        Text(stringResource(R.string.ios_share_handoff_action))
                                    }
                                }
                            }
                        }
                    }

                    item(key = "ios_pair_device_card") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(0.75.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.TabletMac,
                                        contentDescription = null,
                                        tint = palette.ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Pair iPhone or iPad",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("iPhone 16 Pro", "iPhone 15", "iPad Pro M4", "iPad Air").forEach { preset ->
                                        FilterChip(
                                            selected = iosDeviceName == preset,
                                            onClick = { iosDeviceName = preset },
                                            label = { Text(preset) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = iosDeviceName,
                                    onValueChange = { iosDeviceName = it },
                                    label = { Text("Apple device name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pixgram_ios_device_name_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = iosPairCode,
                                        onValueChange = { iosPairCode = it.uppercase().take(12) },
                                        label = { Text("iOS handoff code") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pixgram_ios_pair_code_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            iosPairCode = AccountPreferencesStore.generatePlatformPairingCode(
                                                PixgramPlatformKind.IOS
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("pixgram_ios_new_code_button")
                                    ) {
                                        Text(stringResource(R.string.web_generate_code_action))
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (!AccountPreferencesStore.isValidPairingCode(iosPairCode)) {
                                            statusBanner = "Enter a valid 6+ character handoff code."
                                        } else {
                                            onLinkIosDevice(iosDeviceName, iosPairCode)
                                            statusBanner = "Linked $iosDeviceName to Pixgram iOS."
                                            iosPairCode = AccountPreferencesStore.generatePlatformPairingCode(
                                                PixgramPlatformKind.IOS
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("pixgram_ios_link_device_button")
                                ) {
                                    Text(stringResource(R.string.ios_link_device_action))
                                }
                            }
                        }
                    }

                    if (linkedIosSessions.isNotEmpty()) {
                        item(key = "ios_sessions_header") {
                            Text(
                                text = "Linked iOS Devices (${linkedIosSessions.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.mutedInk
                            )
                        }
                        items(linkedIosSessions, key = { it.sessionId }) { session ->
                            LinkedPlatformSessionRow(
                                session = session,
                                onDisconnect = {
                                    onDisconnectIosSession(session.sessionId)
                                    statusBanner = "Disconnected ${session.deviceName}."
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlatformStatusCard(message: String) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.actionBlue.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("platform_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = palette.ink
            )
        }
    }
}

@Composable
private fun LinkedPlatformSessionRow(
    session: LoginDeviceSession,
    onDisconnect: () -> Unit
) {
    val palette = PixgramTheme.palette
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(0.75.dp, palette.hairline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("linked_platform_session_${session.sessionId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Devices,
                contentDescription = null,
                tint = palette.actionBlue,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.deviceName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${session.platformLabel} • ${
                        AccountPreferencesStore.formatRelativeDeviceActivity(session.lastActiveAtMillis)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onDisconnect,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("disconnect_session_${session.sessionId}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = null,
                    tint = palette.badgeRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Unlink", color = palette.badgeRed)
            }
        }
    }
}
