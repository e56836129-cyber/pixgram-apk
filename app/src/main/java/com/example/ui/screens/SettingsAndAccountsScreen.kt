package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.AuthManager
import com.example.data.StarterShowcase
import com.example.data.local.AccountPreferencesStore
import com.example.data.model.RememberedAccount
import com.example.data.model.UserProfile
import com.example.data.social.SocialImportPlatform
import com.example.ui.PixgramTab
import com.example.ui.components.NotificationStatusCard
import com.example.ui.components.PixgramBottomBar
import com.example.ui.components.PixgramMediaImage
import com.example.ui.components.rememberSystemNotificationPermissionState
import com.example.ui.theme.PixgramTheme

@Composable
fun SettingsAndAccountsScreen(
    isSignedIn: Boolean,
    currentUserId: String,
    profile: UserProfile?,
    rememberedAccounts: List<RememberedAccount>,
    isIncognito: Boolean,
    onToggleIncognito: (Boolean) -> Unit,
    isPrivateAccount: Boolean = false,
    onSetPrivateAccount: (Boolean) -> Unit = {},
    pushNotificationsEnabled: Boolean = false,
    onSetPushNotificationsEnabled: (Boolean) -> Unit = {},
    selectedTab: PixgramTab = PixgramTab.HOME,
    hasUnreadSubscriptions: Boolean = false,
    onSelectTab: ((PixgramTab) -> Unit)? = null,
    isLiquidGlassNav: Boolean = true,
    onSetLiquidGlassNav: (Boolean) -> Unit = {},
    onOpenNotificationsCenter: (() -> Unit)? = null,
    onOpenSignInPage: (() -> Unit)? = null,
    onOpenCreateAccount: (() -> Unit)? = null,
    onOpenProfilePage: (() -> Unit)? = null,
    onOpenStoriesArchive: (() -> Unit)? = null,
    onOpenEditProfile: (() -> Unit)? = null,
    onOpenAudioLibrary: (() -> Unit)? = null,
    onOpenYouTubeImport: (() -> Unit)? = null,
    onOpenSocialImport: ((SocialImportPlatform) -> Unit)? = null,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenChangePasswordPage: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onOpenLoginDevices: (() -> Unit)? = null,
    loginDevicesCount: Int = 1,
    onOpenPixgramWeb: (() -> Unit)? = null,
    onOpenPixgramIos: (() -> Unit)? = null,
    onOpenPixgramSmartTv: (() -> Unit)? = null,
    linkedWebCount: Int = 0,
    linkedIosCount: Int = 0,
    linkedTvCount: Int = 0,
    onCheckAppUpdates: (() -> Unit)? = null,
    availableUpdateVersion: String = AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION,
    onAccountDisabled: ((String) -> Unit)? = null,
    onAddChildAccount: (name: String, handle: String) -> Unit,
    onClearSearchHistory: (() -> Unit)?,
    onClearWatchHistory: (() -> Unit)?,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val palette = PixgramTheme.palette

    var showChildDialog by remember { mutableStateOf(false) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }
    var authErrorIsDisabled by remember { mutableStateOf(false) }
    var authErrorIsNoAccounts by remember { mutableStateOf(false) }

    val triggerGoogleAccountPicker: () -> Unit = {
        authStatusMessage = null
        authErrorIsDisabled = false
        authErrorIsNoAccounts = false
        AuthManager.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { onDismiss() },
            onAuthError = { msg ->
                if (msg.contains("no accounts found", ignoreCase = true) ||
                    msg.contains("no google account credential", ignoreCase = true)
                ) {
                    authErrorIsNoAccounts = true
                }
                authStatusMessage = msg
            },
            scope = coroutineScope,
            onAuthCancelled = { authStatusMessage = "Account switch cancelled." },
            onAccountDisabled = { msg ->
                authErrorIsDisabled = true
                onAccountDisabled?.invoke(msg)
            },
            onNoAccountsFound = {
                authErrorIsNoAccounts = true
            }
        )
    }

    val activeAccount = remember(isSignedIn, currentUserId, profile, rememberedAccounts) {
        if (!isSignedIn) null
        else {
            rememberedAccounts.find { it.uid == currentUserId } ?: RememberedAccount(
                uid = currentUserId,
                displayName = profile?.displayName ?: "Pixgram Creator",
                email = profile?.email ?: "",
                username = profile?.username ?: "creator",
                avatarKey = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE }
                    ?: StarterShowcase.ASSET_COFFEE
            )
        }
    }

    val otherAccounts = remember(rememberedAccounts, currentUserId, isSignedIn) {
        if (isSignedIn) rememberedAccounts.filterNot { it.uid == currentUserId }
        else rememberedAccounts
    }

    val navBarInsetBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val settingsListBottomPadding = navBarInsetBottom + when {
        onSelectTab == null -> 24.dp
        isLiquidGlassNav -> 108.dp
        else -> 80.dp
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.canvas
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                if (isIncognito) {
                    IncognitoStatusStrip()
                }

                // Header matching IMG_0772 ("Switch accounts")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = palette.ink
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        modifier = Modifier.weight(1f)
                    )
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
                        contentPadding = PaddingValues(bottom = settingsListBottomPadding)
                    ) {
                    item(key = "notifications_status_section") {
                        val systemAllowed = rememberSystemNotificationPermissionState()
                        val isAllowed = systemAllowed && pushNotificationsEnabled
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NotificationStatusCard(
                                pushNotificationsEnabled = pushNotificationsEnabled,
                                onSetPushNotificationsEnabled = onSetPushNotificationsEnabled,
                                onStatusMessage = { msg -> authStatusMessage = msg },
                                showTestAndSystemActions = true
                            )
                        }
                        if (onOpenNotificationsCenter != null) {
                            SettingsActionRow(
                                icon = Icons.Outlined.Notifications,
                                title = stringResource(R.string.notifications_title),
                                subtitle = if (isAllowed) {
                                    stringResource(R.string.push_notifications_allowed)
                                } else {
                                    stringResource(R.string.allow_notifications_title)
                                },
                                testTagName = "settings_notifications_center_row",
                                onClick = onOpenNotificationsCenter
                            )
                        } else {
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }

                    item(key = "account_privacy_section") {
                        AccountPrivacySection(
                            isPrivateAccount = isPrivateAccount,
                            onSetPrivateAccount = onSetPrivateAccount
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }

                    item(key = "liquid_glass_nav_section") {
                        LiquidGlassNavSection(
                            isLiquidGlassNav = isLiquidGlassNav,
                            onSetLiquidGlassNav = onSetLiquidGlassNav
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                    }

                    if (onOpenLoginDevices != null) {
                        item(key = "login_device_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.Devices,
                                title = stringResource(R.string.login_device_title),
                                subtitle = if (loginDevicesCount > 1) {
                                    "${stringResource(R.string.logins_on_devices_title)} • $loginDevicesCount active"
                                } else {
                                    stringResource(R.string.login_device_settings_sub)
                                },
                                testTagName = "settings_login_device_row",
                                onClick = onOpenLoginDevices
                            )
                        }
                    }

                    if (onOpenPixgramWeb != null || onOpenPixgramIos != null || onOpenPixgramSmartTv != null) {
                        item(key = "pixgram_platforms_label") {
                            Text(
                                text = stringResource(R.string.platforms_section_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedInk,
                                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                        if (onOpenPixgramWeb != null) {
                            item(key = "pixgram_web_entry") {
                                SettingsActionRow(
                                    icon = Icons.Outlined.Language,
                                    iconTint = palette.actionBlue,
                                    title = stringResource(R.string.pixgram_web_title),
                                    subtitle = if (linkedWebCount > 0) {
                                        "$linkedWebCount browser(s) linked • ${stringResource(R.string.pixgram_web_sub)}"
                                    } else {
                                        stringResource(R.string.pixgram_web_sub)
                                    },
                                    testTagName = "settings_pixgram_web_row",
                                    onClick = onOpenPixgramWeb
                                )
                            }
                        }
                        if (onOpenPixgramIos != null) {
                            item(key = "pixgram_ios_entry") {
                                SettingsActionRow(
                                    icon = Icons.Outlined.PhoneIphone,
                                    iconTint = palette.ink,
                                    title = stringResource(R.string.pixgram_ios_title),
                                    subtitle = if (linkedIosCount > 0) {
                                        "$linkedIosCount Apple device(s) paired • ${stringResource(R.string.pixgram_ios_sub)}"
                                    } else {
                                        stringResource(R.string.pixgram_ios_sub)
                                    },
                                    testTagName = "settings_pixgram_ios_row",
                                    onClick = onOpenPixgramIos
                                )
                            }
                        }
                        if (onOpenPixgramSmartTv != null) {
                            item(key = "pixgram_smart_tv_entry") {
                                SettingsActionRow(
                                    icon = Icons.Outlined.Tv,
                                    iconTint = palette.actionBlue,
                                    title = stringResource(R.string.pixgram_smart_tv_title),
                                    subtitle = if (linkedTvCount > 0) {
                                        "$linkedTvCount TV(s) paired • ${stringResource(R.string.pixgram_smart_tv_sub)}"
                                    } else {
                                        stringResource(R.string.pixgram_smart_tv_sub)
                                    },
                                    testTagName = "settings_pixgram_tv_row",
                                    onClick = onOpenPixgramSmartTv
                                )
                            }
                        }
                    }

                    if (onCheckAppUpdates != null) {
                        item(key = "app_updates_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.SystemUpdate,
                                iconTint = palette.actionBlue,
                                title = stringResource(R.string.settings_app_update_title),
                                subtitle = stringResource(
                                    R.string.settings_app_update_sub,
                                    availableUpdateVersion
                                ),
                                testTagName = "settings_app_update_row",
                                onClick = onCheckAppUpdates
                            )
                        }
                    }

                    item(key = "change_password_entry") {
                        SettingsActionRow(
                            icon = Icons.Outlined.LockReset,
                            iconTint = palette.ink,
                            title = stringResource(R.string.settings_change_password_title),
                            subtitle = stringResource(R.string.settings_change_password_sub),
                            testTagName = "settings_change_password_row",
                            onClick = { showChangePasswordDialog = true }
                        )
                    }

                    if (onOpenAccountRecovery != null) {
                        item(key = "account_recovery_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.Lock,
                                title = stringResource(R.string.account_recovery_title),
                                subtitle = stringResource(R.string.account_recovery_settings_sub),
                                testTagName = "settings_account_recovery_row",
                                onClick = onOpenAccountRecovery
                            )
                        }
                    }

                    if (onOpenProfilePage != null) {
                        item(key = "profile_page_entry") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenProfilePage)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .testTag("settings_profile_page_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.profile_page_title),
                                    tint = palette.ink,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.profile_page_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = if (profile != null) {
                                            "/u/${profile.username} • Edit bio & Stories archive"
                                        } else {
                                            stringResource(R.string.profile_page_sub)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.mutedInk
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }

                    if (onOpenStoriesArchive != null) {
                        item(key = "stories_archive_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.History,
                                title = stringResource(R.string.stories_archive_title),
                                subtitle = stringResource(R.string.settings_stories_archive_sub),
                                testTagName = "settings_stories_archive_row",
                                onClick = onOpenStoriesArchive
                            )
                        }
                    }

                    if (isSignedIn && onOpenEditProfile != null) {
                        item(key = "edit_profile_entry") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenEditProfile)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .testTag("settings_edit_profile_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.edit_profile_page_title),
                                    tint = palette.ink,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.edit_profile_page_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_edit_profile_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.mutedInk
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }

                    if (onOpenAudioLibrary != null) {
                        item(key = "audio_library_entry") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenAudioLibrary)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .testTag("settings_audio_library_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = stringResource(R.string.audio_library_title),
                                    tint = palette.ink,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.audio_library_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.audio_library_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.mutedInk
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }

                    if (onOpenYouTubeImport != null) {
                        item(key = "youtube_import_entry") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenYouTubeImport)
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                                    .testTag("settings_youtube_import_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SmartDisplay,
                                    contentDescription = stringResource(R.string.import_youtube_title),
                                    tint = androidx.compose.ui.graphics.Color(0xFFFF0000),
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.import_youtube_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.import_youtube_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.mutedInk
                                )
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        }
                    }

                    if (onOpenSocialImport != null) {
                        item(key = "instagram_import_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.CameraAlt,
                                iconTint = androidx.compose.ui.graphics.Color(0xFFE1306C),
                                title = stringResource(R.string.import_instagram_title),
                                subtitle = stringResource(R.string.import_instagram_sub),
                                testTagName = "settings_instagram_import_row",
                                onClick = { onOpenSocialImport(SocialImportPlatform.INSTAGRAM) }
                            )
                        }
                        item(key = "tiktok_import_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.MusicNote,
                                iconTint = palette.ink,
                                title = stringResource(R.string.import_tiktok_title),
                                subtitle = stringResource(R.string.import_tiktok_sub),
                                testTagName = "settings_tiktok_import_row",
                                onClick = { onOpenSocialImport(SocialImportPlatform.TIKTOK) }
                            )
                        }
                        item(key = "facebook_import_entry") {
                            SettingsActionRow(
                                icon = Icons.Outlined.Public,
                                iconTint = androidx.compose.ui.graphics.Color(0xFF1877F2),
                                title = stringResource(R.string.import_facebook_title),
                                subtitle = stringResource(R.string.import_facebook_sub),
                                testTagName = "settings_facebook_import_row",
                                onClick = { onOpenSocialImport(SocialImportPlatform.FACEBOOK) }
                            )
                        }
                    }

                    item(key = "switch_accounts_section_label") {
                        Text(
                            text = stringResource(R.string.switch_accounts_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mutedInk,
                            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    if (authStatusMessage != null) {
                        item(key = "auth_msg") {
                            Surface(
                                color = palette.surfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("settings_auth_status_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (authErrorIsNoAccounts) {
                                        Text(
                                            text = stringResource(R.string.no_accounts_found_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.ink
                                        )
                                    }
                                    Text(
                                        text = if (authErrorIsNoAccounts) {
                                            stringResource(R.string.no_accounts_found_body)
                                        } else {
                                            authStatusMessage ?: ""
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedInk
                                    )
                                    if (authErrorIsNoAccounts) {
                                        OutlinedButton(
                                            onClick = {
                                                val opened = AuthManager.launchAddGoogleAccountSettings(context)
                                                if (!opened) onOpenCreateAccount?.invoke()
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("settings_add_google_account_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.add_google_account_action),
                                                color = palette.actionBlue
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        TextButton(
                                            onClick = triggerGoogleAccountPicker,
                                            modifier = Modifier.testTag("settings_auth_retry_button")
                                        ) {
                                            Text(stringResource(R.string.try_again_action), color = palette.ink)
                                        }
                                        val createAcctHandler = onOpenCreateAccount
                                        if (authErrorIsNoAccounts && createAcctHandler != null) {
                                            TextButton(
                                                onClick = createAcctHandler,
                                                modifier = Modifier.testTag("settings_auth_create_account_button")
                                            ) {
                                                Text(stringResource(R.string.create_account_action), color = palette.ink)
                                            }
                                        }
                                        if (authErrorIsDisabled && onOpenAccountRecovery != null) {
                                            TextButton(
                                                onClick = onOpenAccountRecovery,
                                                modifier = Modifier.testTag("settings_auth_learn_more_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.learn_more_action),
                                                    color = palette.badgeRed
                                                )
                                            }
                                        }
                                        if (onOpenSupportHelp != null) {
                                            TextButton(
                                                onClick = onOpenSupportHelp,
                                                modifier = Modifier.testTag("settings_auth_help_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.google_account_help_action),
                                                    color = palette.actionBlue
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeAccount != null) {
                        item(key = "active_account") {
                            AccountSwitchRow(
                                account = activeAccount,
                                isActive = true,
                                onClick = onDismiss
                            )
                        }
                    }

                    if (otherAccounts.isNotEmpty()) {
                        item(key = "other_accounts_label") {
                            Text(
                                text = stringResource(R.string.other_accounts_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedInk,
                                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                            )
                        }
                        items(otherAccounts.distinctBy { it.uid }, key = { it.uid }) { account ->
                            AccountSwitchRow(
                                account = account,
                                isActive = false,
                                onClick = {
                                    if (account.isChildAccount) {
                                        authStatusMessage = "Supervised profile '${account.displayName}' ready. Sign in via parent Google account to switch."
                                    } else {
                                        triggerGoogleAccountPicker()
                                    }
                                }
                            )
                        }
                    }

                    item(key = "divider_actions") {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // + Add account (matches IMG_0772)
                    item(key = "add_account") {
                        SettingsActionRow(
                            icon = Icons.Filled.Add,
                            title = stringResource(R.string.add_account_action),
                            onClick = triggerGoogleAccountPicker,
                            testTagName = "settings_add_account_row"
                        )
                    }

                    if (onOpenSignInPage != null) {
                        item(key = "sign_in_page") {
                            SettingsActionRow(
                                icon = Icons.AutoMirrored.Outlined.Login,
                                title = stringResource(R.string.sign_in_page_title),
                                onClick = onOpenSignInPage,
                                testTagName = "settings_sign_in_page_row"
                            )
                        }
                    }

                    if (onOpenCreateAccount != null) {
                        item(key = "create_account") {
                            SettingsActionRow(
                                icon = Icons.Outlined.PersonAdd,
                                title = stringResource(R.string.create_account_action),
                                onClick = onOpenCreateAccount,
                                testTagName = "settings_create_account_row"
                            )
                        }
                    }

                    // Add a child account (matches IMG_0772)
                    item(key = "add_child_account") {
                        SettingsActionRow(
                            icon = Icons.Outlined.GroupAdd,
                            title = stringResource(R.string.add_child_account_action),
                            onClick = { showChildDialog = true },
                            testTagName = "settings_add_child_account_row"
                        )
                    }

                    // Manage accounts (matches IMG_0772)
                    item(key = "manage_accounts") {
                        SettingsActionRow(
                            icon = Icons.Outlined.Settings,
                            title = stringResource(R.string.manage_accounts_action),
                            onClick = { showManageDialog = true },
                            testTagName = "settings_manage_accounts_row"
                        )
                    }

                    // Turn on Incognito (matches IMG_0772)
                    item(key = "incognito_toggle") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleIncognito(!isIncognito) }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                .testTag("settings_incognito_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VisibilityOff,
                                contentDescription = stringResource(R.string.turn_on_incognito_action),
                                tint = palette.ink,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(20.dp))
                            Text(
                                text = if (isIncognito) {
                                    stringResource(R.string.turn_off_incognito_action)
                                } else {
                                    stringResource(R.string.turn_on_incognito_action)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = isIncognito,
                                onCheckedChange = onToggleIncognito
                            )
                        }
                    }

                    if (isSignedIn) {
                        item(key = "sign_out_divider") {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = palette.hairline,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        item(key = "sign_out_row") {
                            SettingsActionRow(
                                icon = Icons.AutoMirrored.Outlined.ExitToApp,
                                title = stringResource(R.string.sign_out),
                                onClick = {
                                    onSignOut()
                                    onDismiss()
                                },
                                testTagName = "settings_sign_out_row"
                            )
                        }
                    }
                }
            }
        }

        if (onSelectTab != null) {
            PixgramBottomBar(
                selectedTab = selectedTab,
                hasUnreadSubscriptions = hasUnreadSubscriptions,
                isLiquidGlass = isLiquidGlassNav,
                onSelectTab = { tab ->
                    onSelectTab(tab)
                    onDismiss()
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .testTag("settings_bottom_nav_bar")
            )
        }
    }
    }

    if (showChildDialog) {
        var childName by remember { mutableStateOf("") }
        var childHandle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChildDialog = false },
            containerColor = palette.canvas,
            title = {
                Text(
                    text = stringResource(R.string.add_child_account_action),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Create a supervised Pixgram profile for a younger creator in your family.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
                        label = { Text("Child display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = childHandle,
                        onValueChange = { childHandle = it },
                        label = { Text("Handle (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddChildAccount(childName, childHandle)
                        showChildDialog = false
                    },
                    enabled = childName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.canvas
                    )
                ) {
                    Text("Add profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showChildDialog = false }) {
                    Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                }
            }
        )
    }

    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            containerColor = palette.canvas,
            title = {
                Text(
                    text = stringResource(R.string.manage_accounts_action),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isSignedIn && onOpenEditProfile != null) {
                        Button(
                            onClick = {
                                showManageDialog = false
                                onOpenEditProfile()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ink,
                                contentColor = palette.canvas
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.edit_profile_page_title))
                        }
                    }
                    if (onClearSearchHistory != null) {
                        OutlinedButton(
                            onClick = { onClearSearchHistory() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear Search History", color = palette.ink)
                        }
                    }
                    if (onClearWatchHistory != null) {
                        OutlinedButton(
                            onClick = { onClearWatchHistory() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Clear Watch History", color = palette.ink)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SYNC_SETTINGS))
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open device account settings", color = palette.ink)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) {
                    Text(stringResource(R.string.cd_close), color = palette.ink)
                }
            }
        )
    }

    if (showChangePasswordDialog) {
        val accountDescriptor = activeAccount?.let { acc ->
            acc.email.takeIf { it.isNotBlank() } ?: "@${acc.username}"
        }
        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = palette.canvas,
            modifier = Modifier.testTag("change_password_dialog"),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockReset,
                        contentDescription = null,
                        tint = palette.actionBlue
                    )
                    Text(
                        text = stringResource(R.string.settings_change_password_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (accountDescriptor != null) {
                            stringResource(R.string.change_password_dialog_body_signed_in, accountDescriptor)
                        } else {
                            stringResource(R.string.change_password_dialog_body_guest)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )

                    if (activeAccount != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = activeAccount.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = buildString {
                                        append("@${activeAccount.username}")
                                        if (activeAccount.email.isNotBlank()) {
                                            append(" • ")
                                            append(activeAccount.email)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedInk
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            showChangePasswordDialog = false
                            if (onOpenChangePasswordPage != null) {
                                onOpenChangePasswordPage()
                            } else {
                                runCatching { uriHandler.openUri(GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL) }.onFailure {
                                    authStatusMessage = "Unable to open Google Account password page."
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvas
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("change_password_open_google_button")
                    ) {
                        Text(stringResource(R.string.change_password_open_google_action))
                    }

                    OutlinedButton(
                        onClick = {
                            showChangePasswordDialog = false
                            triggerGoogleAccountPicker()
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("change_password_reauth_button")
                    ) {
                        Text(
                            text = stringResource(R.string.change_password_reauth_action),
                            color = palette.ink
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            showChangePasswordDialog = false
                            val opened = listOf(
                                Intent(Settings.ACTION_SECURITY_SETTINGS),
                                Intent(Settings.ACTION_SYNC_SETTINGS),
                                Intent(Settings.ACTION_SETTINGS)
                            ).any { intent ->
                                intent.resolveActivity(context.packageManager) != null &&
                                    runCatching { context.startActivity(intent) }.isSuccess
                            }
                            if (!opened) {
                                authStatusMessage = "Device settings unavailable on this device."
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("change_password_device_settings_button")
                    ) {
                        Text(
                            text = stringResource(R.string.change_password_device_settings_action),
                            color = palette.ink
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showChangePasswordDialog = false },
                    modifier = Modifier.testTag("change_password_close_button")
                ) {
                    Text(stringResource(R.string.cd_close), color = palette.ink)
                }
            }
        )
    }
}

@Composable
private fun AccountSwitchRow(
    account: RememberedAccount,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("switch_account_${account.uid}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixgramMediaImage(
            imageKey = account.avatarKey,
            contentDescription = account.displayName,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(
                    width = if (isActive) 2.dp else 0.75.dp,
                    color = if (isActive) palette.ink else palette.hairline,
                    shape = CircleShape
                )
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildString {
                    append("@")
                    append(account.username)
                    if (account.email.isNotBlank()) {
                        append(" • ")
                        append(account.email)
                    }
                    if (account.isChildAccount) {
                        append(" (Child)")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isActive) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Active account",
                tint = palette.actionBlue,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTagName: String,
    subtitle: String? = null,
    iconTint: androidx.compose.ui.graphics.Color? = null
) {
    val palette = PixgramTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag(testTagName),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint ?: palette.ink,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(20.dp))
            if (subtitle != null) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.ink
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.mutedInk
                )
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                    color = palette.ink
                )
            }
        }
        if (subtitle != null) {
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
        }
    }
}

@Composable
private fun AccountPrivacySection(
    isPrivateAccount: Boolean,
    onSetPrivateAccount: (Boolean) -> Unit
) {
    val palette = PixgramTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_account_privacy_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.account_privacy_title),
            style = MaterialTheme.typography.labelMedium,
            color = palette.mutedInk,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onSetPrivateAccount(!isPrivateAccount) }
                        .testTag("settings_private_account_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isPrivateAccount) Icons.Outlined.Lock else Icons.Outlined.Public,
                        contentDescription = stringResource(R.string.account_privacy_title),
                        tint = if (isPrivateAccount) palette.ink else palette.actionBlue,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.private_account_label),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isPrivateAccount) palette.ink else palette.canvas,
                                modifier = Modifier.border(
                                    width = 0.75.dp,
                                    color = if (isPrivateAccount) palette.ink else palette.hairline,
                                    shape = RoundedCornerShape(50)
                                )
                            ) {
                                Text(
                                    text = if (isPrivateAccount) {
                                        stringResource(R.string.private_account_badge)
                                    } else {
                                        stringResource(R.string.public_account_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isPrivateAccount) palette.canvas else palette.ink,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("settings_account_privacy_badge")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isPrivateAccount) {
                                stringResource(R.string.private_account_desc)
                            } else {
                                stringResource(R.string.public_account_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = isPrivateAccount,
                        onCheckedChange = onSetPrivateAccount,
                        modifier = Modifier.testTag("settings_private_account_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isPrivateAccount,
                        onClick = { onSetPrivateAccount(false) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.public_account_label)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_account_public_chip")
                    )
                    FilterChip(
                        selected = isPrivateAccount,
                        onClick = { onSetPrivateAccount(true) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.private_account_label)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_account_private_chip")
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassNavSection(
    isLiquidGlassNav: Boolean,
    onSetLiquidGlassNav: (Boolean) -> Unit
) {
    val palette = PixgramTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_liquid_glass_nav_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_bar_style_title),
            style = MaterialTheme.typography.labelMedium,
            color = palette.mutedInk,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.surfaceElevated,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onSetLiquidGlassNav(!isLiquidGlassNav) }
                        .testTag("settings_liquid_glass_nav_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isLiquidGlassNav) Icons.Outlined.AutoAwesome else Icons.Outlined.ViewAgenda,
                        contentDescription = stringResource(R.string.liquid_glass_nav_title),
                        tint = if (isLiquidGlassNav) palette.actionBlue else palette.ink,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.liquid_glass_nav_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isLiquidGlassNav) palette.ink else palette.canvas,
                                modifier = Modifier.border(
                                    width = 0.75.dp,
                                    color = if (isLiquidGlassNav) palette.ink else palette.hairline,
                                    shape = RoundedCornerShape(50)
                                )
                            ) {
                                Text(
                                    text = if (isLiquidGlassNav) {
                                        stringResource(R.string.liquid_glass_nav_badge)
                                    } else {
                                        stringResource(R.string.classic_nav_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isLiquidGlassNav) palette.canvas else palette.ink,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("settings_liquid_glass_nav_badge")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isLiquidGlassNav) {
                                stringResource(R.string.liquid_glass_nav_desc)
                            } else {
                                stringResource(R.string.classic_nav_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedInk
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = isLiquidGlassNav,
                        onCheckedChange = onSetLiquidGlassNav,
                        modifier = Modifier.testTag("settings_liquid_glass_nav_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isLiquidGlassNav,
                        onClick = { onSetLiquidGlassNav(true) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.liquid_glass_nav_label)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_nav_style_liquid_glass_chip")
                    )
                    FilterChip(
                        selected = !isLiquidGlassNav,
                        onClick = { onSetLiquidGlassNav(false) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ViewAgenda,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(R.string.classic_nav_label)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            selectedLeadingIconColor = palette.canvas
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_nav_style_classic_chip")
                    )
                }
            }
        }
    }
}

@Composable
fun IncognitoStatusStrip(modifier: Modifier = Modifier) {
    val palette = PixgramTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.ink)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = palette.canvas,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.incognito_banner),
            style = MaterialTheme.typography.labelSmall,
            color = palette.canvas
        )
    }
}
