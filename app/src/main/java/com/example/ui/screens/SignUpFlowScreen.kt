package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PendingSignUpProfile
import com.example.ui.theme.PixgramTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class SignUpStep {
    ACCOUNT_DETAILS,
    CREATE_PASSWORD,
    ACCOUNT_CREATED
}

data class SignUpStep1Validation(
    val nameError: String? = null,
    val usernameError: String? = null,
    val dobError: String? = null,
    val emailError: String? = null
) {
    val isValid: Boolean
        get() = nameError == null && usernameError == null && dobError == null && emailError == null
}

data class PasswordValidationResult(
    val hasMinLength: Boolean,
    val hasLetter: Boolean,
    val hasDigit: Boolean,
    val error: String?
) {
    val isValid: Boolean get() = error == null
    val strengthScore: Float
        get() {
            var score = 0f
            if (hasMinLength) score += 0.4f
            if (hasLetter) score += 0.3f
            if (hasDigit) score += 0.3f
            return score.coerceIn(0f, 1f)
        }
}

private val SIGN_UP_EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val SIGN_UP_USERNAME_REGEX = Regex("^[a-z0-9_\\-]{2,30}$")

fun sanitizeSignUpUsername(raw: String): String {
    return raw.trim()
        .removePrefix("@")
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9_\\-]"), "_")
        .trim('_')
        .take(30)
}

fun formatUtcMillisToDob(millis: Long): String {
    val sdf = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(millis)
}

fun validateDateOfBirth(dob: String, nowMillis: Long = System.currentTimeMillis()): String? {
    val trimmed = dob.trim()
    if (trimmed.isEmpty()) return "Enter your date of birth (MM/DD/YYYY)"
    val sdf = SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
        isLenient = false
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val parsed = runCatching { sdf.parse(trimmed) }.getOrNull()
        ?: return "Use valid MM/DD/YYYY format"
    val parsedCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        time = parsed
    }
    val nowCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = nowMillis
    }
    if (parsedCal.timeInMillis > nowCal.timeInMillis) {
        return "Date of birth must be in the past"
    }
    var age = nowCal.get(Calendar.YEAR) - parsedCal.get(Calendar.YEAR)
    if (nowCal.get(Calendar.DAY_OF_YEAR) < parsedCal.get(Calendar.DAY_OF_YEAR)) {
        age -= 1
    }
    return if (age < 13) "You must be at least 13 years old to create an account" else null
}

fun validateSignUpStep1(
    name: String,
    username: String,
    dateOfBirth: String,
    email: String,
    nowMillis: Long = System.currentTimeMillis()
): SignUpStep1Validation {
    val cleanName = name.trim()
    val cleanUser = sanitizeSignUpUsername(username)
    val cleanEmail = email.trim()

    val nameError = when {
        cleanName.isEmpty() -> "Enter your full name"
        cleanName.length > 60 -> "Name must be 60 characters or fewer"
        else -> null
    }
    val usernameError = when {
        cleanUser.length < 2 -> "Username must be at least 2 characters"
        !SIGN_UP_USERNAME_REGEX.matches(cleanUser) -> "Use letters, numbers, underscores, or hyphens"
        else -> null
    }
    val dobError = validateDateOfBirth(dateOfBirth, nowMillis)
    val emailError = when {
        cleanEmail.isEmpty() -> "Enter your email address"
        !SIGN_UP_EMAIL_REGEX.matches(cleanEmail) -> "Enter a valid email address"
        else -> null
    }
    return SignUpStep1Validation(
        nameError = nameError,
        usernameError = usernameError,
        dobError = dobError,
        emailError = emailError
    )
}

fun validateSignUpPassword(password: String): PasswordValidationResult {
    val hasMinLength = password.length >= 8
    val hasLetter = password.any { it.isLetter() }
    val hasDigit = password.any { it.isDigit() }
    val error = when {
        password.isEmpty() -> "Create a password"
        !hasMinLength -> "Password must be at least 8 characters"
        !hasLetter || !hasDigit -> "Include at least one letter and one number"
        else -> null
    }
    return PasswordValidationResult(
        hasMinLength = hasMinLength,
        hasLetter = hasLetter,
        hasDigit = hasDigit,
        error = error
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpFlowScreen(
    isSignedIn: Boolean,
    initialEmail: String = "",
    initialName: String = "",
    onGuestSignUpComplete: (PendingSignUpProfile) -> Unit,
    onSignedInSignUpComplete: (PendingSignUpProfile, (Boolean) -> Unit) -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onOpenSupportHelp: (() -> Unit)? = null,
    onOpenAccountRecovery: (() -> Unit)? = null,
    onAccountDisabled: ((String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = PixgramTheme.palette

    var step by remember { mutableStateOf(SignUpStep.ACCOUNT_DETAILS) }
    var fullName by remember { mutableStateOf(initialName) }
    var username by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var emailAddress by remember { mutableStateOf(initialEmail) }
    var step1Attempted by remember { mutableStateOf(false) }

    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var step2Attempted by remember { mutableStateOf(false) }
    var isSavingSignedInProfile by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }

    val handleBack: () -> Unit = {
        when (step) {
            SignUpStep.ACCOUNT_DETAILS -> onDismiss()
            SignUpStep.CREATE_PASSWORD -> step = SignUpStep.ACCOUNT_DETAILS
            SignUpStep.ACCOUNT_CREATED -> onDismiss()
        }
    }

    BackHandler(onBack = handleBack)

    val stepProgress by animateFloatAsState(
        targetValue = when (step) {
            SignUpStep.ACCOUNT_DETAILS -> 0.5f
            SignUpStep.CREATE_PASSWORD -> 1.0f
            SignUpStep.ACCOUNT_CREATED -> 1.0f
        },
        label = "signup_progress"
    )

    val step1Validation = remember(fullName, username, dateOfBirth, emailAddress) {
        validateSignUpStep1(fullName, username, dateOfBirth, emailAddress)
    }
    val passwordValidation = remember(password) {
        validateSignUpPassword(password)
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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = handleBack,
                    modifier = Modifier.testTag("signup_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink
                    )
                }
                Text(
                    text = stringResource(R.string.signup_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
                if (step != SignUpStep.ACCOUNT_CREATED) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.surfaceElevated,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .border(0.75.dp, palette.hairline, RoundedCornerShape(50))
                    ) {
                        Text(
                            text = if (step == SignUpStep.ACCOUNT_DETAILS) "Step 1 of 2" else "Step 2 of 2",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.mutedInk,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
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
                    label = "signup_step_content"
                ) { currentStep ->
                    when (currentStep) {
                        SignUpStep.ACCOUNT_DETAILS -> {
                            val submitStep1: () -> Unit = {
                                step1Attempted = true
                                if (step1Validation.isValid) {
                                    step = SignUpStep.CREATE_PASSWORD
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.create_account_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("signup_create_account_title")
                                )
                                Text(
                                    text = stringResource(R.string.signup_step_1_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )

                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text(stringResource(R.string.signup_name_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = null
                                        )
                                    },
                                    isError = step1Attempted && step1Validation.nameError != null,
                                    supportingText = {
                                        if (step1Attempted && step1Validation.nameError != null) {
                                            Text(step1Validation.nameError)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_name_input")
                                )

                                val sanitizedPreview = sanitizeSignUpUsername(username)
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { input ->
                                        username = input.removePrefix("@").take(30)
                                    },
                                    label = { Text(stringResource(R.string.signup_username_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AlternateEmail,
                                            contentDescription = null
                                        )
                                    },
                                    isError = step1Attempted && step1Validation.usernameError != null,
                                    supportingText = {
                                        if (step1Attempted && step1Validation.usernameError != null) {
                                            Text(step1Validation.usernameError)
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
                                        .testTag("signup_username_input")
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = dateOfBirth,
                                        onValueChange = { dateOfBirth = it.take(10) },
                                        label = { Text(stringResource(R.string.signup_dob_label)) },
                                        placeholder = { Text(stringResource(R.string.signup_dob_hint)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = null
                                            )
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showDatePicker = true },
                                                modifier = Modifier.testTag("signup_dob_picker_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CalendarToday,
                                                    contentDescription = stringResource(R.string.signup_pick_date),
                                                    tint = palette.actionBlue
                                                )
                                            }
                                        },
                                        isError = step1Attempted && step1Validation.dobError != null,
                                        supportingText = {
                                            if (step1Attempted && step1Validation.dobError != null) {
                                                Text(step1Validation.dobError)
                                            } else {
                                                Text("Format MM/DD/YYYY or tap calendar icon")
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("signup_dob_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = emailAddress,
                                    onValueChange = { emailAddress = it },
                                    label = { Text(stringResource(R.string.signup_email_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Email,
                                            contentDescription = null
                                        )
                                    },
                                    isError = step1Attempted && step1Validation.emailError != null,
                                    supportingText = {
                                        if (step1Attempted && step1Validation.emailError != null) {
                                            Text(step1Validation.emailError)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitStep1() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_email_input")
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Button(
                                    onClick = submitStep1,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("signup_step1_next_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.signup_next_action),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        SignUpStep.CREATE_PASSWORD -> {
                            val cleanHandle = sanitizeSignUpUsername(username)
                            val submitStep2: () -> Unit = {
                                step2Attempted = true
                                submitError = null
                                if (passwordValidation.isValid && !isSavingSignedInProfile) {
                                    val profileDraft = PendingSignUpProfile(
                                        fullName = fullName.trim(),
                                        username = cleanHandle,
                                        dateOfBirth = dateOfBirth.trim(),
                                        email = emailAddress.trim()
                                    )
                                    password = ""
                                    if (isSignedIn) {
                                        isSavingSignedInProfile = true
                                        onSignedInSignUpComplete(profileDraft) { ok ->
                                            isSavingSignedInProfile = false
                                            if (ok) {
                                                onDismiss()
                                            } else {
                                                submitError = "Could not update profile details. Please try again."
                                            }
                                        }
                                    } else {
                                        onGuestSignUpComplete(profileDraft)
                                        step = SignUpStep.ACCOUNT_CREATED
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.create_password_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("signup_create_password_title")
                                )
                                Text(
                                    text = stringResource(R.string.signup_step_2_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk
                                )

                                // Summary card of Step 1 account info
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
                                                text = "${fullName.trim()} (@$cleanHandle)",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.ink
                                            )
                                            Text(
                                                text = "${emailAddress.trim()} • DOB ${dateOfBirth.trim()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.mutedInk
                                            )
                                        }
                                        TextButton(
                                            onClick = { step = SignUpStep.ACCOUNT_DETAILS },
                                            modifier = Modifier.testTag("signup_edit_step1_button")
                                        ) {
                                            Text("Edit", color = palette.actionBlue)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(stringResource(R.string.signup_password_label)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible },
                                            modifier = Modifier.testTag("signup_password_visibility_icon")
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
                                    isError = step2Attempted && passwordValidation.error != null,
                                    supportingText = {
                                        if (step2Attempted && passwordValidation.error != null) {
                                            Text(passwordValidation.error)
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitStep2() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_password_input")
                                )

                                // Explicit Hide / Show action toggle + strength bar
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = palette.surfaceElevated,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .border(0.75.dp, palette.hairline, RoundedCornerShape(50))
                                            .clickable { passwordVisible = !passwordVisible }
                                            .testTag("signup_password_toggle_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = null,
                                                tint = palette.ink,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (passwordVisible) {
                                                    stringResource(R.string.signup_hide_password)
                                                } else {
                                                    stringResource(R.string.signup_show_password)
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.ink
                                            )
                                        }
                                    }

                                    val strengthLabel = when {
                                        password.isEmpty() -> ""
                                        passwordValidation.isValid -> "Strong"
                                        passwordValidation.strengthScore >= 0.6f -> "Medium"
                                        else -> "Weak"
                                    }
                                    if (strengthLabel.isNotEmpty()) {
                                        Text(
                                            text = "Strength: $strengthLabel",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (passwordValidation.isValid) Color(0xFF2E7D32) else palette.mutedInk
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { passwordValidation.strengthScore },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (passwordValidation.isValid) Color(0xFF2E7D32) else palette.actionBlue,
                                    trackColor = palette.surfaceElevated
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PasswordRequirementRow(
                                        met = passwordValidation.hasMinLength,
                                        text = "At least 8 characters"
                                    )
                                    PasswordRequirementRow(
                                        met = passwordValidation.hasLetter && passwordValidation.hasDigit,
                                        text = "Contains at least one letter and one number"
                                    )
                                }

                                if (submitError != null) {
                                    Text(
                                        text = submitError ?: "",
                                        color = palette.badgeRed,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Button(
                                    onClick = submitStep2,
                                    enabled = !isSavingSignedInProfile,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvas
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("signup_step2_next_button")
                                ) {
                                    if (isSavingSignedInProfile) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = palette.canvas,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.signup_next_action),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                        }

                        SignUpStep.ACCOUNT_CREATED -> {
                            val cleanHandle = sanitizeSignUpUsername(username)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEAF7EE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = stringResource(R.string.signup_account_ready_title),
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(38.dp)
                                    )
                                }

                                Text(
                                    text = stringResource(R.string.signup_account_ready_title),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.ink,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("signup_account_created_title")
                                )

                                Text(
                                    text = stringResource(R.string.signup_account_ready_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedInk,
                                    textAlign = TextAlign.Center
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.surfaceElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.75.dp, palette.hairline, RoundedCornerShape(16.dp))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AccountDetailSummaryRow("Name", fullName.trim())
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                        AccountDetailSummaryRow("Username", "@$cleanHandle")
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                        AccountDetailSummaryRow("Date of birth", dateOfBirth.trim())
                                        HorizontalDivider(thickness = 0.5.dp, color = palette.hairline)
                                        AccountDetailSummaryRow("Email address", emailAddress.trim())
                                    }
                                }

                                GoogleSignInActionButton(
                                    onAuthSuccess = {
                                        onGoogleAuthSuccess()
                                        onDismiss()
                                    },
                                    onOpenSupportHelp = onOpenSupportHelp,
                                    onOpenAccountRecovery = onOpenAccountRecovery,
                                    onAccountDisabled = onAccountDisabled,
                                    buttonTestTag = "signup_google_sync_button"
                                )

                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("signup_finish_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.signup_finish_action),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val currentMillis = System.currentTimeMillis()
        val datePickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= currentMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dateOfBirth = formatUtcMillisToDob(millis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("signup_dob_confirm_button")
                ) {
                    Text("OK", color = palette.actionBlue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel_action), color = palette.mutedInk)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PasswordRequirementRow(
    met: Boolean,
    text: String
) {
    val palette = PixgramTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (met) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircleOutline,
            contentDescription = null,
            tint = if (met) Color(0xFF2E7D32) else palette.mutedInk,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (met) Color(0xFF2E7D32) else palette.mutedInk
        )
    }
}

@Composable
private fun AccountDetailSummaryRow(
    label: String,
    value: String
) {
    val palette = PixgramTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.ink
        )
    }
}
