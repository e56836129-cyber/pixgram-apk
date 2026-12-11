package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.PendingSignUpProfile
import com.example.data.local.SignInDraft
import com.example.ui.theme.PixgramTheme

enum class SignInStep {
    CREDENTIALS,
    CONTINUE_WITH_GOOGLE
}

data class SignInCredentialsValidation(
    val normalizedUsername: String,
    val emailError: String? = null,
    val usernameError: String? = null,
    val passwordError: String? = null
) {
    val isValid: Boolean
        get() = emailError == null && usernameError == null && passwordError == null
}

private val SIGN_IN_EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val SIGN_IN_USERNAME_REGEX = Regex("^[a-z0-9_\\-]{2,30}$")

fun validateSignInCredentials(
    email: String,
    username: String,
    password: String
): SignInCredentialsValidation {
    val cleanEmail = email.trim()
    val cleanUser = sanitizeSignUpUsername(username)

    val emailError = when {
        cleanEmail.isEmpty() -> "Enter your email address"
        !SIGN_IN_EMAIL_REGEX.matches(cleanEmail) -> "Enter a valid email address"
        else -> null
    }
    val usernameError = when {
        cleanUser.length < 2 -> "Username must be at least 2 characters"
        !SIGN_IN_USERNAME_REGEX.matches(cleanUser) -> "Use letters, numbers, underscores, or hyphens"
        else -> null
    }
    val passwordError = when {
        password.isEmpty() -> "Enter your password"
        password.length < 6 -> "Password must be at least 6 characters"
        else -> null
    }
    return SignInCredentialsValidation(
        normalizedUsername = cleanUser,
        emailError = emailError,
        usernameError = usernameError,
        passwordError = passwordError
    )
}

@Composable
fun SignInFlowScreen(
    isSignedIn: Boolean,
    initialEmail: String = "",
    initialUsername: String = "",
    initialName: String = "",
    savedDraft: SignInDraft? = null,
    onSaveDraft: ((email: String, username: String) -> SignInDraft?)? = null,
    onClearDraft: (() -> Unit)? = null,
    onGuestCredentialsReady: (PendingSignUpProfile) -> Unit,
    onSignedInProfileUpdate: (email: String, username: String, onComplete: (Boolean) -> Unit) -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onOpenCreateAccount: (() -> Unit)? = null,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette

    var step by remember { mutableStateOf(SignInStep.CREDENTIALS) }
    var emailAddress by remember {
        mutableStateOf(initialEmail.ifBlank { savedDraft?.email.orEmpty() })
    }
    var username by remember {
        mutableStateOf(initialUsername.ifBlank { savedDraft?.username.orEmpty() })
    }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var attemptedNext by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }
    var draftSavedBannerText by remember { mutableStateOf<String?>(null) }
    val emptyDraftErrorText = stringResource(R.string.sign_in_saved_draft_empty_error)

    val handleBack: () -> Unit = {
        when (step) {
            SignInStep.CREDENTIALS -> onDismiss()
            SignInStep.CONTINUE_WITH_GOOGLE -> step = SignInStep.CREDENTIALS
        }
    }

    BackHandler(onBack = handleBack)

    val stepProgress by animateFloatAsState(
        targetValue = when (step) {
            SignInStep.CREDENTIALS -> 0.5f
            SignInStep.CONTINUE_WITH_GOOGLE -> 1.0f
        },
        label = "signin_progress"
    )

    val validation = remember(emailAddress, username, password) {
        validateSignInCredentials(emailAddress, username, password)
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
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = handleBack,
                    modifier = Modifier.testTag("signin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.sign_in_page_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("signin_header_title")
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.surfaceElevated,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .border(0.75.dp, palette.hairline, RoundedCornerShape(50))
                ) {
                    Text(
                        text = if (step == SignInStep.CREDENTIALS) "Step 1 of 2" else "Step 2 of 2",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedInk,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { stepProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = palette.actionBlue,
                trackColor = palette.surfaceElevated
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = step,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    label = "signin_step_content"
                ) { currentStep ->
                    when (currentStep) {
                        SignInStep.CREDENTIALS -> {
                            val submitCredentials: () -> Unit = {
                                attemptedNext = true
                                submitError = null
                                if (validation.isValid && !isSubmitting) {
                                    val cleanEmail = emailAddress.trim()
                                    val cleanHandle = validation.normalizedUsername
                                    // Never retain or persist plaintext password after validation
                                    password = ""
                                    if (isSignedIn) {
                                        isSubmitting = true
                                        onSignedInProfileUpdate(cleanEmail, cleanHandle) { ok ->
                                            isSubmitting = false
                                            if (ok) {
                                                onClearDraft?.invoke()
                                                onDismiss()
                                            } else {
                                                submitError = "Could not update account details. Please try again."
                                            }
                                        }
                                    } else {
                                        onGuestCredentialsReady(
                                            PendingSignUpProfile(
                                                fullName = initialName.trim().ifBlank { cleanHandle },
                                                username = cleanHandle,
                                                dateOfBirth = "",
                                                email = cleanEmail
                                            )
                                        )
                                        step = SignInStep.CONTINUE_WITH_GOOGLE
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.sign_in_page_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("signin_page_headline")
                                )
                                Text(
                                    text = stringResource(R.string.sign_in_page_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )

                                if (savedDraft != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                                            .testTag("signin_saved_draft_banner")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.BookmarkBorder,
                                                    contentDescription = null,
                                                    tint = palette.actionBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = stringResource(R.string.sign_in_saved_draft_title),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = AccountPreferencesStore.formatSignInDraftTimestamp(savedDraft.savedAtMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                            Text(
                                                text = buildString {
                                                    if (savedDraft.email.isNotBlank()) append(savedDraft.email)
                                                    if (savedDraft.email.isNotBlank() && savedDraft.username.isNotBlank()) append(" • ")
                                                    if (savedDraft.username.isNotBlank()) append("@${savedDraft.username}")
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.ink
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        if (savedDraft.email.isNotBlank()) emailAddress = savedDraft.email
                                                        if (savedDraft.username.isNotBlank()) username = savedDraft.username
                                                        submitError = null
                                                        draftSavedBannerText = null
                                                    },
                                                    modifier = Modifier.testTag("signin_apply_draft_button")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.sign_in_apply_draft_action),
                                                        color = palette.actionBlue
                                                    )
                                                }
                                                TextButton(
                                                    onClick = {
                                                        onClearDraft?.invoke()
                                                        draftSavedBannerText = null
                                                    },
                                                    modifier = Modifier.testTag("signin_discard_draft_button")
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.sign_in_discard_draft_action),
                                                        color = palette.mutedInk
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = emailAddress,
                                    onValueChange = { emailAddress = it },
                                    label = { Text(stringResource(R.string.sign_in_email_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Email,
                                            contentDescription = null
                                        )
                                    },
                                    isError = attemptedNext && validation.emailError != null,
                                    supportingText = {
                                        if (attemptedNext && validation.emailError != null) {
                                            Text(validation.emailError)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signin_email_input")
                                )

                                val sanitizedPreview = sanitizeSignUpUsername(username)
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { input ->
                                        username = input.removePrefix("@").take(30)
                                    },
                                    label = { Text(stringResource(R.string.sign_in_username_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AlternateEmail,
                                            contentDescription = null
                                        )
                                    },
                                    isError = attemptedNext && validation.usernameError != null,
                                    supportingText = {
                                        if (attemptedNext && validation.usernameError != null) {
                                            Text(validation.usernameError)
                                        } else if (sanitizedPreview.isNotBlank()) {
                                            Text("Profile URL: /u/$sanitizedPreview")
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signin_username_input")
                                )

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.sign_in_password_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.testTag("signin_password_visibility_icon")
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = if (passwordVisible) {
                                                    stringResource(R.string.signup_hide_password)
                                                } else {
                                                    stringResource(R.string.signup_show_password)
                                                },
                                                tint = palette.ink
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    isError = attemptedNext && validation.passwordError != null,
                                    supportingText = {
                                        if (attemptedNext && validation.passwordError != null) {
                                            Text(validation.passwordError)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitCredentials() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signin_password_input")
                                )

                                if (submitError != null) {
                                    Text(
                                        text = submitError ?: "",
                                        color = palette.badgeRed,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                if (draftSavedBannerText != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.75.dp, palette.hairline, RoundedCornerShape(12.dp))
                                            .testTag("signin_draft_saved_banner")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = palette.actionBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.sign_in_draft_saved_notice,
                                                        draftSavedBannerText ?: ""
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.ink
                                                )
                                                Text(
                                                    text = stringResource(R.string.sign_in_draft_password_note),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.mutedInk
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Button(
                                    onClick = submitCredentials,
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("signin_next_button")
                                ) {
                                    if (isSubmitting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = palette.canvas,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.sign_in_next_action),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }

                                if (onSaveDraft != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val saved = onSaveDraft(emailAddress, username)
                                            if (saved == null) {
                                                submitError = emptyDraftErrorText
                                                draftSavedBannerText = null
                                            } else {
                                                submitError = null
                                                draftSavedBannerText =
                                                    AccountPreferencesStore.formatSignInDraftTimestamp(saved.savedAtMillis)
                                            }
                                        },
                                        enabled = !isSubmitting,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("signin_save_draft_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkBorder,
                                            contentDescription = null,
                                            tint = palette.ink,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.sign_in_save_draft_action),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.ink
                                        )
                                    }
                                }

                                if (onOpenCreateAccount != null) {
                                    OutlinedButton(
                                        onClick = onOpenCreateAccount,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("signin_create_account_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.create_account_action),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.ink
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onOpenSupportHelp != null) {
                                        TextButton(
                                            onClick = onOpenSupportHelp,
                                            modifier = Modifier.testTag("signin_support_help_button")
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
                                            modifier = Modifier.testTag("signin_account_recovery_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.account_recovery_title),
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

                        SignInStep.CONTINUE_WITH_GOOGLE -> {
                            val cleanEmail = emailAddress.trim()
                            val cleanHandle = validation.normalizedUsername
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.sign_in_google_step_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("signin_google_step_title")
                                )
                                Text(
                                    text = stringResource(
                                        R.string.sign_in_google_step_subtitle,
                                        cleanEmail,
                                        cleanHandle
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.75.dp, palette.hairline, RoundedCornerShape(14.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(palette.ink.copy(alpha = 0.08f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = null,
                                                tint = palette.ink
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "@$cleanHandle",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink
                                            )
                                            Text(
                                                text = cleanEmail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk
                                            )
                                        }
                                        TextButton(
                                            onClick = { step = SignInStep.CREDENTIALS },
                                            modifier = Modifier.testTag("signin_edit_credentials_button")
                                        ) {
                                            Text("Edit", color = palette.actionBlue)
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)

                                GoogleSignInActionButton(
                                    onAuthSuccess = {
                                        onClearDraft?.invoke()
                                        onGoogleAuthSuccess()
                                        onDismiss()
                                    },
                                    onOpenSupportHelp = onOpenSupportHelp,
                                    onOpenAccountRecovery = onOpenAccountRecovery,
                                    onAccountDisabled = onAccountDisabled,
                                    onCreateAccount = onOpenCreateAccount,
                                    buttonTestTag = "signin_google_button"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
