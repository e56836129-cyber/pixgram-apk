package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.AuthManager
import com.example.data.StarterShowcase
import com.example.ui.PixgramTab
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.PixgramMediaImage
import com.example.ui.theme.PixgramTheme

@Composable
fun TabAuthPage(
    tab: PixgramTab,
    onAuthSuccess: () -> Unit,
    onCreateAccount: () -> Unit = {},
    onOpenSignInPage: (() -> Unit)? = null,
    onOpenMessages: (() -> Unit)? = null,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val headerTitle = if (tab == PixgramTab.SUBSCRIPTIONS) {
        stringResource(R.string.nav_subscriptions)
    } else {
        stringResource(R.string.nav_library)
    }
    val title = if (tab == PixgramTab.SUBSCRIPTIONS) {
        stringResource(R.string.subs_auth_title)
    } else {
        stringResource(R.string.library_auth_title)
    }
    val subtitle = if (tab == PixgramTab.SUBSCRIPTIONS) {
        stringResource(R.string.subs_auth_subtitle)
    } else {
        stringResource(R.string.library_auth_subtitle)
    }
    val icon = if (tab == PixgramTab.SUBSCRIPTIONS) {
        Icons.Outlined.Subscriptions
    } else {
        Icons.Outlined.CollectionsBookmark
    }
    val tagPrefix = if (tab == PixgramTab.SUBSCRIPTIONS) "subscriptions" else "library"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleLarge,
                color = palette.ink,
                modifier = Modifier.weight(1f)
            )
            if (tab == PixgramTab.LIBRARY && onOpenMessages != null) {
                IconButton(
                    onClick = onOpenMessages,
                    modifier = Modifier.testTag("library_auth_messages_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.library_messages_title),
                        tint = palette.ink
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    top = 20.dp,
                    end = 20.dp,
                    bottom = 20.dp + LocalPixgramBottomBarPadding.current
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.hairline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = headerTitle,
                        tint = palette.ink,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedInk,
                        textAlign = TextAlign.Center
                    )
                }

                if (tab == PixgramTab.LIBRARY && onOpenMessages != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenMessages)
                            .testTag("library_auth_messages_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = stringResource(R.string.library_messages_title),
                                tint = palette.ink,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.library_messages_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                Text(
                                    text = stringResource(R.string.library_messages_sub),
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
                    }
                }

                GoogleSignInActionButton(
                    onAuthSuccess = onAuthSuccess,
                    onOpenSupportHelp = onOpenSupportHelp,
                    onOpenAccountRecovery = onOpenAccountRecovery,
                    onAccountDisabled = onAccountDisabled,
                    onCreateAccount = onCreateAccount,
                    buttonTestTag = "${tagPrefix}_google_sign_in_button"
                )

                if (onOpenSignInPage != null) {
                    OutlinedButton(
                        onClick = onOpenSignInPage,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("${tagPrefix}_sign_in_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_in_page_action),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink
                        )
                    }
                }

                OutlinedButton(
                    onClick = onCreateAccount,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("${tagPrefix}_create_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.create_account_action),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink
                    )
                }

                if (onOpenSupportHelp != null) {
                    TextButton(
                        onClick = onOpenSupportHelp,
                        modifier = Modifier.testTag("${tagPrefix}_support_help_button")
                    ) {
                        Text(
                            text = stringResource(R.string.google_account_help_action),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.actionBlue,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    }
                }
                if (onOpenAccountRecovery != null) {
                    TextButton(
                        onClick = onOpenAccountRecovery,
                        modifier = Modifier.testTag("${tagPrefix}_account_recovery_button")
                    ) {
                        Text(
                            text = stringResource(R.string.account_disabled_help_link),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.mutedInk,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FollowAuthPage(
    targetHandle: String,
    targetDisplayName: String,
    targetAvatarKey: String,
    onAuthSuccess: () -> Unit,
    onCreateAccount: () -> Unit,
    onOpenSignInPage: (() -> Unit)? = null,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = PixgramTheme.palette
    val cleanHandle = targetHandle.trim().removePrefix("/u/").removePrefix("@").ifBlank { "creator" }
    val resolvedName = targetDisplayName.ifBlank { cleanHandle }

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
                    modifier = Modifier.testTag("follow_auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.follow_auth_title, cleanHandle),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.follow_auth_heading),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedInk
                    )
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .border(2.dp, palette.storyRingBrush, CircleShape)
                            .padding(3.dp)
                    ) {
                        PixgramMediaImage(
                            imageKey = targetAvatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                            contentDescription = resolvedName,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = resolvedName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.surfaceElevated
                        ) {
                            Text(
                                text = "/u/$cleanHandle",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.follow_auth_subtitle, cleanHandle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedInk,
                            textAlign = TextAlign.Center
                        )
                    }

                    GoogleSignInActionButton(
                        onAuthSuccess = onAuthSuccess,
                        onOpenSupportHelp = onOpenSupportHelp,
                        onOpenAccountRecovery = onOpenAccountRecovery,
                        onAccountDisabled = onAccountDisabled,
                        onCreateAccount = onCreateAccount,
                        buttonTestTag = "follow_auth_google_sign_in_button"
                    )

                    if (onOpenSignInPage != null) {
                        OutlinedButton(
                            onClick = onOpenSignInPage,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("follow_auth_sign_in_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.sign_in_page_action),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCreateAccount,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("follow_auth_create_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonAdd,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.create_account_action),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink
                        )
                    }

                    if (onOpenSupportHelp != null) {
                        TextButton(
                            onClick = onOpenSupportHelp,
                            modifier = Modifier.testTag("follow_auth_support_help_button")
                        ) {
                            Text(
                                text = stringResource(R.string.messages_support_title),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = palette.actionBlue,
                                    textDecoration = TextDecoration.Underline
                                )
                            )
                        }
                    }
                    if (onOpenAccountRecovery != null) {
                        TextButton(
                            onClick = onOpenAccountRecovery,
                            modifier = Modifier.testTag("follow_auth_account_recovery_button")
                        ) {
                            Text(
                                text = stringResource(R.string.account_disabled_help_link),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = palette.mutedInk,
                                    textDecoration = TextDecoration.Underline
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoogleSignInActionButton(
    onAuthSuccess: () -> Unit,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null,
    onCreateAccount: (() -> Unit)? = null,
    buttonTestTag: String = "google_sign_in_button",
    labelText: String = stringResource(R.string.sign_in_with_google),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val palette = PixgramTheme.palette

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isDisabledError by remember { mutableStateOf(false) }
    var isNoAccountsError by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (errorMessage != null) {
            Surface(
                color = if (isNoAccountsError) palette.surfaceElevated else palette.badgeRed.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .then(
                        if (isNoAccountsError) {
                            Modifier.border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                        } else {
                            Modifier
                        }
                    )
                    .testTag("${buttonTestTag}_error_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isNoAccountsError) {
                        Text(
                            text = stringResource(R.string.no_accounts_found_title),
                            color = palette.ink,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("${buttonTestTag}_no_accounts_title")
                        )
                    }
                    Text(
                        text = if (isNoAccountsError) {
                            stringResource(R.string.no_accounts_found_body)
                        } else {
                            errorMessage ?: ""
                        },
                        color = if (isNoAccountsError) palette.mutedInk else palette.badgeRed,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    if (isNoAccountsError) {
                        OutlinedButton(
                            onClick = {
                                val opened = AuthManager.launchAddGoogleAccountSettings(context)
                                if (!opened) {
                                    onCreateAccount?.invoke()
                                }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("${buttonTestTag}_add_google_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.add_google_account_action),
                                color = palette.actionBlue,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    if (isDisabledError && onOpenAccountRecovery != null) {
                        Button(
                            onClick = onOpenAccountRecovery,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ink,
                                contentColor = palette.canvas
                            ),
                            modifier = Modifier.testTag("${buttonTestTag}_learn_more_button")
                        ) {
                            Text(stringResource(R.string.learn_more_action))
                        }
                    }
                    if (onOpenSupportHelp != null) {
                        TextButton(
                            onClick = onOpenSupportHelp,
                            modifier = Modifier.testTag("${buttonTestTag}_help_button")
                        ) {
                            Text(
                                text = stringResource(R.string.google_account_help_action),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = palette.actionBlue,
                                    textDecoration = TextDecoration.Underline
                                )
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                errorMessage = null
                isDisabledError = false
                isNoAccountsError = false
                isSigningIn = true
                AuthManager.onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        if (msg.contains("no accounts found", ignoreCase = true) ||
                            msg.contains("no google account credential", ignoreCase = true)
                        ) {
                            isNoAccountsError = true
                        }
                        errorMessage = msg
                    },
                    scope = coroutineScope,
                    onAuthCancelled = {
                        isSigningIn = false
                    },
                    onAccountDisabled = { msg ->
                        isDisabledError = true
                        onAccountDisabled?.invoke(msg)
                    },
                    onNoAccountsFound = {
                        isNoAccountsError = true
                    }
                )
            },
            enabled = !isSigningIn,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.ink,
                contentColor = palette.canvas
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag(buttonTestTag)
        ) {
            if (isSigningIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = palette.canvas,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (errorMessage != null) {
                        stringResource(R.string.try_again_action)
                    } else {
                        labelText
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
fun SignInPromptDialog(
    onDismiss: () -> Unit,
    onAuthSuccess: () -> Unit,
    onCreateAccount: () -> Unit = {},
    onOpenSignInPage: (() -> Unit)? = null,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null
) {
    val palette = PixgramTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.canvas,
        title = {
            Text(
                text = "Sign in to Pixgram",
                style = MaterialTheme.typography.titleLarge,
                color = palette.ink
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Sign in with Google or create an account to follow creators, save Watch later & Downloads, and share posts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedInk
                )
                GoogleSignInActionButton(
                    onAuthSuccess = {
                        onDismiss()
                        onAuthSuccess()
                    },
                    onOpenSupportHelp = if (onOpenSupportHelp != null) {
                        {
                            onDismiss()
                            onOpenSupportHelp()
                        }
                    } else null,
                    onOpenAccountRecovery = if (onOpenAccountRecovery != null) {
                        {
                            onDismiss()
                            onOpenAccountRecovery()
                        }
                    } else null,
                    onAccountDisabled = if (onAccountDisabled != null) {
                        { msg ->
                            onDismiss()
                            onAccountDisabled(msg)
                        }
                    } else null,
                    onCreateAccount = {
                        onDismiss()
                        onCreateAccount()
                    },
                    buttonTestTag = "dialog_google_sign_in_button"
                )
                if (onOpenSignInPage != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenSignInPage()
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dialog_sign_in_page_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.sign_in_page_action),
                            color = palette.ink
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onCreateAccount()
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_create_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.create_account_action),
                        color = palette.ink
                    )
                }
                if (onOpenAccountRecovery != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onOpenAccountRecovery()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_account_recovery_button")
                    ) {
                        Text(
                            text = stringResource(R.string.account_disabled_help_link),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = palette.actionBlue,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
            }
        }
    )
}
