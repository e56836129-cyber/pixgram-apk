package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.AuthManager
import com.example.data.local.AccountAppealRecord
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.SuspensionStatusRecord
import com.example.ui.theme.PixgramTheme

const val GOOGLE_DISABLED_ACCOUNT_HELP_URL =
    "https://support.google.com/accounts/answer/40695?hl=en"

private enum class SuspensionReviewStage {
    NOTICE,
    CONFIRM_ACCOUNT,
    REVIEW_DETAILS,
    SUBMITTED
}

@Composable
fun AccountDisabledDialog(
    errorMessage: String = AuthManager.ACCOUNT_DISABLED_MESSAGE,
    onLearnMore: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = PixgramTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.canvas,
        modifier = Modifier.testTag("account_disabled_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.badgeRed.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Warning,
                    contentDescription = stringResource(R.string.account_disabled_dialog_title),
                    tint = palette.badgeRed,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.account_disabled_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_disabled_dialog_title")
            )
        },
        text = {
            Text(
                text = errorMessage.ifBlank { stringResource(R.string.account_disabled_message) },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = onLearnMore,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("account_disabled_learn_more_button")
            ) {
                Text(stringResource(R.string.learn_more_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("account_disabled_dismiss_button")
            ) {
                Text(
                    text = stringResource(R.string.ok_action),
                    color = palette.mutedInk
                )
            }
        }
    )
}

@Composable
fun SessionExpiredDialog(
    message: String = AuthManager.SESSION_EXPIRED_MESSAGE,
    onConfirmOk: () -> Unit,
    onDismiss: () -> Unit = onConfirmOk
) {
    val palette = PixgramTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.canvas,
        modifier = Modifier.testTag("session_expired_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.actionBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = stringResource(R.string.session_expired_title),
                    tint = palette.actionBlue,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.session_expired_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_expired_dialog_title")
            )
        },
        text = {
            Text(
                text = message.ifBlank { stringResource(R.string.session_expired_message) },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.mutedInk,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_expired_dialog_message")
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmOk,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("session_expired_ok_button")
            ) {
                Text(stringResource(R.string.ok_action))
            }
        }
    )
}

@Composable
fun AppUpdateAvailableDialog(
    versionName: String = AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION,
    onUpdate: () -> Unit,
    onUpdateLater: () -> Unit,
    onDismiss: () -> Unit = onUpdateLater
) {
    val palette = PixgramTheme.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.canvas,
        modifier = Modifier.testTag("app_update_available_dialog"),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.actionBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = stringResource(R.string.new_update_available_title),
                    tint = palette.actionBlue,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.new_update_available_title),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_dialog_title")
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.actionBlue.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "v$versionName",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.actionBlue,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.new_update_available_body, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_update_dialog_body")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdate,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.actionBlue,
                    contentColor = palette.canvas
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("app_update_confirm_button")
            ) {
                Text(stringResource(R.string.update_now_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onUpdateLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("app_update_later_button")
            ) {
                Text(
                    text = stringResource(R.string.update_later_action),
                    color = palette.mutedInk
                )
            }
        }
    )
}

fun launchAppUpdateInStore(context: Context): Boolean {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedMarket = runCatching {
        context.startActivity(marketIntent)
        true
    }.getOrDefault(false)
    if (openedMarket) return true

    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(webIntent)
        true
    }.getOrDefault(false)
}

@Composable
fun AccountRecoveryScreen(
    initialAccountIdentifier: String = "",
    suspensionRecord: SuspensionStatusRecord? = null,
    onEnsureSuspensionRecorded: (String) -> SuspensionStatusRecord = {
        SuspensionStatusRecord(System.currentTimeMillis(), it, null)
    },
    onMarkSuspensionDisagreed: (ticketId: String, identifier: String) -> Unit = { _, _ -> },
    submittedAppeals: List<AccountAppealRecord>,
    onSubmitAppeal: (identifier: String, reason: String, details: String) -> AccountAppealRecord,
    onRemoveAppeal: (ticketId: String) -> Unit,
    onSwitchGoogleAccountSuccess: () -> Unit,
    onCreateNewAccount: () -> Unit,
    onOpenGoogleSupport: (url: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette
    val activeRecord = remember(suspensionRecord, initialAccountIdentifier) {
        suspensionRecord ?: onEnsureSuspensionRecorded(initialAccountIdentifier)
    }

    LaunchedEffect(initialAccountIdentifier) {
        if (suspensionRecord == null) {
            onEnsureSuspensionRecorded(initialAccountIdentifier)
        }
    }

    val suspendedDateLabel = remember(activeRecord.suspendedAtMillis) {
        AccountPreferencesStore.formatSuspensionDate(activeRecord.suspendedAtMillis)
    }
    val remainingDays = remember(activeRecord.suspendedAtMillis) {
        AccountPreferencesStore.computeRemainingAppealDays(activeRecord.suspendedAtMillis)
    }

    val reasonOptions = remember {
        listOf(
            "Follows Community Guidelines",
            "Flagged by mistake",
            "Account was compromised"
        )
    }

    var stage by remember {
        mutableStateOf(SuspensionReviewStage.NOTICE)
    }
    var accountIdentifier by remember(initialAccountIdentifier, activeRecord.accountIdentifier) {
        mutableStateOf(
            initialAccountIdentifier.ifBlank { activeRecord.accountIdentifier }
        )
    }
    var ownershipConfirmed by remember { mutableStateOf(false) }
    var selectedReason by remember { mutableStateOf(reasonOptions.first()) }
    var detailsText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var latestConfirmation by remember { mutableStateOf<AccountAppealRecord?>(null) }

    val handleStepBack: () -> Unit = {
        validationError = null
        when (stage) {
            SuspensionReviewStage.NOTICE -> onBack()
            SuspensionReviewStage.CONFIRM_ACCOUNT -> stage = SuspensionReviewStage.NOTICE
            SuspensionReviewStage.REVIEW_DETAILS -> stage = SuspensionReviewStage.CONFIRM_ACCOUNT
            SuspensionReviewStage.SUBMITTED -> stage = SuspensionReviewStage.NOTICE
        }
    }

    BackHandler(onBack = handleStepBack)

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
                    onClick = handleStepBack,
                    modifier = Modifier.testTag("account_recovery_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.account_recovery_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
            }

            if (stage == SuspensionReviewStage.CONFIRM_ACCOUNT || stage == SuspensionReviewStage.REVIEW_DETAILS) {
                LinearProgressIndicator(
                    progress = {
                        if (stage == SuspensionReviewStage.CONFIRM_ACCOUNT) 0.5f else 1f
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = palette.actionBlue,
                    trackColor = palette.surfaceElevated
                )
            } else {
                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (stage) {
                        SuspensionReviewStage.NOTICE -> {
                            // Top Suspension Header Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("account_suspension_notice_card"),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(palette.badgeRed.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = stringResource(R.string.account_recovery_title),
                                        tint = palette.badgeRed,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Text(
                                    text = stringResource(
                                        R.string.account_suspended_heading,
                                        suspendedDateLabel
                                    ),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("account_suspended_heading_text")
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.badgeRed.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, palette.badgeRed.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = null,
                                            tint = palette.badgeRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.account_suspended_days_remaining_banner,
                                                remainingDays
                                            ),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.ink,
                                            modifier = Modifier.testTag("account_suspended_days_remaining_text")
                                        )
                                    }
                                }
                            }

                            // What does this mean?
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
                                    Text(
                                        text = stringResource(R.string.account_suspended_what_means_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.account_suspended_what_means_body_1),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )
                                    Text(
                                        text = stringResource(R.string.account_suspended_what_means_body_2),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )
                                }
                            }

                            // What can I do?
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.canvas,
                                border = BorderStroke(1.dp, palette.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.account_suspended_what_can_do_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.account_suspended_what_can_do_body,
                                            remainingDays
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )
                                }
                            }

                            // Primary CTA: Disagree with decision
                            Button(
                                onClick = {
                                    validationError = null
                                    stage = SuspensionReviewStage.CONFIRM_ACCOUNT
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.actionBlue,
                                    contentColor = palette.canvas
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("disagree_with_decision_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.disagree_with_decision_action),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }

                            if (activeRecord.disagreedTicketId != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.actionBlue.copy(alpha = 0.08f),
                                    border = BorderStroke(0.75.dp, palette.actionBlue.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("suspension_already_disagreed_card")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Decision disagreed (${activeRecord.disagreedTicketId})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink
                                            )
                                            Text(
                                                text = "Your review request is saved and awaiting review.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SuspensionReviewStage.CONFIRM_ACCOUNT -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.canvas,
                                border = BorderStroke(1.dp, palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("suspension_step1_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.suspension_step_1_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.suspension_step_1_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )

                                    OutlinedTextField(
                                        value = accountIdentifier,
                                        onValueChange = {
                                            accountIdentifier = it
                                            validationError = null
                                        },
                                        label = { Text(stringResource(R.string.account_recovery_identifier_label)) },
                                        placeholder = { Text(stringResource(R.string.account_recovery_identifier_hint)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recovery_identifier_input")
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                ownershipConfirmed = !ownershipConfirmed
                                                validationError = null
                                            }
                                            .padding(vertical = 4.dp)
                                            .testTag("suspension_confirm_ownership_row"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = ownershipConfirmed,
                                            onCheckedChange = { checked ->
                                                ownershipConfirmed = checked
                                                validationError = null
                                            },
                                            modifier = Modifier.testTag("suspension_confirm_ownership_checkbox")
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.suspension_confirm_ownership_label),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (validationError != null) {
                                        Text(
                                            text = validationError ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.badgeRed,
                                            modifier = Modifier.testTag("recovery_validation_error")
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            when {
                                                accountIdentifier.trim().isEmpty() -> {
                                                    validationError = "Enter the email address or @username of the suspended account."
                                                }
                                                !ownershipConfirmed -> {
                                                    validationError = "Confirm that this is your account before continuing."
                                                }
                                                else -> {
                                                    validationError = null
                                                    stage = SuspensionReviewStage.REVIEW_DETAILS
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
                                            .height(50.dp)
                                            .testTag("suspension_step1_continue_button")
                                    ) {
                                        Text(stringResource(R.string.suspension_continue_action))
                                    }
                                }
                            }
                        }

                        SuspensionReviewStage.REVIEW_DETAILS -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.canvas,
                                border = BorderStroke(1.dp, palette.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("suspension_step2_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.suspension_step_2_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink
                                    )
                                    Text(
                                        text = stringResource(R.string.suspension_step_2_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk
                                    )

                                    Text(
                                        text = "Account: ${accountIdentifier.trim()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.actionBlue
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        reasonOptions.forEach { reason ->
                                            val selected = selectedReason == reason
                                            FilterChip(
                                                selected = selected,
                                                onClick = { selectedReason = reason },
                                                label = { Text(reason) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = palette.ink,
                                                    selectedLabelColor = palette.canvas
                                                ),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = detailsText,
                                        onValueChange = {
                                            detailsText = it.take(600)
                                            validationError = null
                                        },
                                        label = { Text(stringResource(R.string.account_recovery_details_label)) },
                                        placeholder = { Text(stringResource(R.string.account_recovery_details_hint)) },
                                        minLines = 3,
                                        maxLines = 5,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("recovery_details_input")
                                    )

                                    if (validationError != null) {
                                        Text(
                                            text = validationError ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.badgeRed,
                                            modifier = Modifier.testTag("recovery_validation_error")
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val error = AccountPreferencesStore.validateAppealSubmission(
                                                accountIdentifier = accountIdentifier,
                                                details = detailsText
                                            )
                                            if (error != null) {
                                                validationError = error
                                            } else {
                                                validationError = null
                                                val saved = onSubmitAppeal(
                                                    accountIdentifier,
                                                    selectedReason,
                                                    detailsText
                                                )
                                                onMarkSuspensionDisagreed(saved.ticketId, accountIdentifier)
                                                latestConfirmation = saved
                                                detailsText = ""
                                                stage = SuspensionReviewStage.SUBMITTED
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("recovery_submit_appeal_button")
                                    ) {
                                        Text(stringResource(R.string.account_recovery_submit_action))
                                    }
                                }
                            }
                        }

                        SuspensionReviewStage.SUBMITTED -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.actionBlue.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_appeal_confirmation_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(palette.actionBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = stringResource(R.string.suspension_submitted_title),
                                            tint = palette.actionBlue,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.suspension_submitted_title),
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        textAlign = TextAlign.Center
                                    )
                                    latestConfirmation?.let { confirmed ->
                                        Text(
                                            text = "Reference ${confirmed.ticketId} • ${confirmed.accountIdentifier}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.actionBlue,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.suspension_submitted_body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.mutedInk,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = onBack,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.ink,
                                            contentColor = palette.canvas
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("suspension_submitted_done_button")
                                    ) {
                                        Text(stringResource(R.string.signup_finish_action))
                                    }
                                }
                            }
                        }
                    }

                    // Previously submitted review requests (shown when present)
                    if (submittedAppeals.isNotEmpty()) {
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
                                Text(
                                    text = stringResource(R.string.account_recovery_submitted_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.ink
                                )
                                submittedAppeals.forEach { appeal ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.canvas,
                                        border = BorderStroke(0.75.dp, palette.hairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = appeal.ticketId,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.actionBlue
                                                )
                                                TextButton(
                                                    onClick = { onRemoveAppeal(appeal.ticketId) },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("recovery_remove_appeal_${appeal.ticketId}")
                                                ) {
                                                    Text("Remove", color = palette.mutedInk)
                                                }
                                            }
                                            Text(
                                                text = "${appeal.accountIdentifier} • ${appeal.reason}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                color = palette.ink
                                            )
                                            if (appeal.details.isNotBlank()) {
                                                Text(
                                                    text = appeal.details,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                            Text(
                                                text = "${appeal.status} • ${appeal.submittedAtLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.mutedInk
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Switch Google Account / Create Account / Official Google Help
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GoogleSignInActionButton(
                            onAuthSuccess = {
                                onSwitchGoogleAccountSuccess()
                                onBack()
                            },
                            onOpenSupportHelp = {
                                onOpenGoogleSupport(GOOGLE_DISABLED_ACCOUNT_HELP_URL)
                            },
                            onOpenAccountRecovery = null,
                            buttonTestTag = "recovery_switch_google_button",
                            labelText = stringResource(R.string.try_another_google_account_action)
                        )

                        OutlinedButton(
                            onClick = onCreateNewAccount,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("recovery_create_account_button")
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

                        OutlinedButton(
                            onClick = { onOpenGoogleSupport(GOOGLE_DISABLED_ACCOUNT_HELP_URL) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("recovery_google_help_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = palette.actionBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.google_disabled_help_action),
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.actionBlue
                            )
                        }
                    }
                }
            }
        }
    }
}
