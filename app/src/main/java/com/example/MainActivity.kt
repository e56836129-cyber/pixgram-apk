package com.example

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthManager
import com.example.data.StarterShowcase
import com.example.data.local.AccountPreferencesStore
import com.example.data.local.PixgramPlatformKind
import com.example.data.model.FeedPost
import com.example.data.model.NoteBubble
import com.example.data.model.NoteDraft
import com.example.data.model.PostItem
import com.example.data.model.RememberedAccount
import com.example.data.model.ShortCreativeDraft
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.StoryStickersDraft
import com.example.data.model.UserProfile
import com.example.data.repository.PixgramRepository
import com.example.data.social.SocialImportPlatform
import com.example.data.social.SocialImportRepository
import com.example.data.spotify.SpotifyRepository
import com.example.data.spotify.SpotifySessionState
import com.example.data.youtube.YouTubeRepository
import com.example.notifications.PixgramNotificationManager
import com.example.ui.FeedUiState
import com.example.ui.PixgramTab
import com.example.ui.PixgramViewModel
import com.example.ui.ShortsErrorReason
import com.example.ui.components.AddNoteSheet
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.ComposerMode
import com.example.ui.components.CreateMediaOverlay
import com.example.ui.components.LocalPixgramBottomBarPadding
import com.example.ui.components.Mar10DayCelebrationSheet
import com.example.ui.components.NoteDetailSheet
import com.example.ui.components.NotificationsOverlayScreen
import com.example.ui.components.PickedVisualMediaResult
import com.example.ui.components.PixgramBottomBar
import com.example.ui.components.StoryViewerOverlay
import com.example.ui.components.isNetworkAvailable
import com.example.ui.components.processPickedMultipleVisualMedia
import com.example.ui.components.processPickedVisualMedia
import com.example.ui.components.safeStartShareChooser
import com.example.ui.resolveShortsErrorReason
import com.example.ui.screens.AccountDisabledDialog
import com.example.ui.screens.AccountRecoveryScreen
import com.example.ui.screens.AppUpdateAvailableDialog
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.FollowAuthPage
import com.example.ui.screens.GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL
import com.example.ui.screens.GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
import com.example.ui.screens.GoogleSupportWebPageScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.HomeGuestScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LibrarySection
import com.example.ui.screens.LoginDevicesScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.PixgramIosScreen
import com.example.ui.screens.PixgramSmartTvScreen
import com.example.ui.screens.PixgramWebScreen
import com.example.ui.screens.ProfileRouteTarget
import com.example.ui.screens.SearchProfileItem
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SelectedAudioTrack
import com.example.ui.screens.SessionExpiredDialog
import com.example.ui.screens.SettingsAndAccountsScreen
import com.example.ui.screens.ShortsAnalyticsScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SignInFlowScreen
import com.example.ui.screens.SignInPromptDialog
import com.example.ui.screens.SignUpFlowScreen
import com.example.ui.screens.SocialImportScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.TabAuthPage
import com.example.ui.screens.UserProfileScreen
import com.example.ui.screens.VoiceSearchScreen
import com.example.ui.screens.YouTubeImportScreen
import com.example.ui.screens.launchAppUpdateInStore
import com.example.ui.theme.PixgramTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SharedSocialLinkIntent(
    val url: String,
    val platform: SocialImportPlatform
)

class MainActivity : ComponentActivity() {
    private val _spotifyCallbackUri = MutableStateFlow<Uri?>(null)
    private val _sharedYouTubeText = MutableStateFlow<String?>(null)
    private val _sharedSocialIntent = MutableStateFlow<SharedSocialLinkIntent?>(null)
    private val _sharedMediaUri = MutableStateFlow<Uri?>(null)
    private val _sharedMediaUris = MutableStateFlow<List<Uri>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { PixgramNotificationManager.ensureChannels(this) }
        runCatching { captureIncomingIntent(intent) }
        setContent {
            PixgramTheme {
                val pendingSpotifyUri by _spotifyCallbackUri.asStateFlow().collectAsStateWithLifecycle()
                val pendingSharedYouTube by _sharedYouTubeText.asStateFlow().collectAsStateWithLifecycle()
                val pendingSharedSocial by _sharedSocialIntent.asStateFlow().collectAsStateWithLifecycle()
                val pendingSharedMedia by _sharedMediaUri.asStateFlow().collectAsStateWithLifecycle()
                val pendingSharedMediaList by _sharedMediaUris.asStateFlow().collectAsStateWithLifecycle()
                AppNavigation(
                    spotifyCallbackUri = pendingSpotifyUri,
                    onConsumeSpotifyCallback = { _spotifyCallbackUri.value = null },
                    sharedYouTubeText = pendingSharedYouTube,
                    onConsumeSharedYouTube = { _sharedYouTubeText.value = null },
                    sharedSocialLink = pendingSharedSocial,
                    onConsumeSharedSocial = { _sharedSocialIntent.value = null },
                    sharedMediaUri = pendingSharedMedia,
                    onConsumeSharedMedia = { _sharedMediaUri.value = null },
                    sharedMediaUris = pendingSharedMediaList,
                    onConsumeSharedMediaList = { _sharedMediaUris.value = emptyList() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { captureIncomingIntent(intent) }
    }

    private fun captureIncomingIntent(intent: Intent?) {
        val data = intent?.data
        if (data != null && data.scheme == "pixgram" && data.host == "spotify-callback") {
            _spotifyCallbackUri.value = data
        }
        if (intent?.action == Intent.ACTION_SEND) {
            val mimeType = intent.type.orEmpty()
            if (mimeType.startsWith("text/")) {
                val sharedText = (intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)).orEmpty().trim()
                if (sharedText.isNotEmpty()) {
                    val lower = sharedText.lowercase()
                    val socialPlatform = when {
                        lower.contains("instagram.com") || lower.contains("instagr.am") -> SocialImportPlatform.INSTAGRAM
                        lower.contains("tiktok.com") -> SocialImportPlatform.TIKTOK
                        lower.contains("facebook.com") || lower.contains("fb.watch") || lower.contains("fb.com") -> SocialImportPlatform.FACEBOOK
                        else -> null
                    }
                    if (socialPlatform != null) {
                        _sharedSocialIntent.value = SharedSocialLinkIntent(sharedText, socialPlatform)
                    } else {
                        _sharedYouTubeText.value = sharedText
                    }
                }
            } else if (mimeType.startsWith("image/") || mimeType.startsWith("video/")) {
                val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                if (streamUri != null) {
                    _sharedMediaUri.value = streamUri
                }
            }
        } else if (intent?.action == Intent.ACTION_SEND_MULTIPLE) {
            val mimeType = intent.type.orEmpty()
            if (mimeType.startsWith("image/") || mimeType.startsWith("video/") || mimeType == "*/*") {
                val streamUris = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.filterNotNull()
                    ?.take(PostItem.MAX_CAROUSEL_ITEMS)
                    .orEmpty()
                if (streamUris.isNotEmpty()) {
                    _sharedMediaUris.value = streamUris
                }
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(
    auth: FirebaseAuth? = null,
    spotifyCallbackUri: Uri? = null,
    onConsumeSpotifyCallback: () -> Unit = {},
    sharedYouTubeText: String? = null,
    onConsumeSharedYouTube: () -> Unit = {},
    sharedSocialLink: SharedSocialLinkIntent? = null,
    onConsumeSharedSocial: () -> Unit = {},
    sharedMediaUri: Uri? = null,
    onConsumeSharedMedia: () -> Unit = {},
    sharedMediaUris: List<Uri> = emptyList(),
    onConsumeSharedMediaList: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val resolvedAuth = remember(auth, context) {
        auth ?: runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            Firebase.auth
        }.getOrNull()
    }
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val prefsStore = remember(context) { AccountPreferencesStore(context) }
    val authFlow = remember(resolvedAuth) {
        resolvedAuth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(
        initialValue = runCatching { resolvedAuth?.currentUser }.getOrNull()
    )
    val isIncognito by prefsStore.incognitoEnabled.collectAsStateWithLifecycle()
    val rememberedAccounts by prefsStore.rememberedAccounts.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(PixgramTab.HOME) }
    var libraryResetNonce by remember { mutableIntStateOf(0) }
    var startupDisabledMessage by remember { mutableStateOf<String?>(null) }
    var startupSessionExpiredMessage by remember { mutableStateOf<String?>(null) }
    val handleSelectTab: (PixgramTab) -> Unit = { tab ->
        if (tab == PixgramTab.LIBRARY && activeTab == PixgramTab.LIBRARY) {
            libraryResetNonce += 1
        }
        activeTab = tab
    }

    LaunchedEffect(resolvedAuth, credentialManager) {
        if (resolvedAuth != null && credentialManager != null && resolvedAuth.currentUser == null) {
            runCatching {
                AuthManager.attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = coroutineScope,
                    onAccountDisabled = { msg -> startupDisabledMessage = msg }
                )
            }
        }
    }

    LaunchedEffect(resolvedAuth, currentUser?.uid) {
        val u = currentUser
        if (u != null) {
            prefsStore.upsertRememberedAccount(
                uid = u.uid,
                displayName = u.displayName,
                email = u.email,
                avatarUrl = u.photoUrl?.toString()
            )
            prefsStore.ensureCurrentDeviceSession(
                accountUid = u.uid,
                accountLabel = u.email?.takeIf { it.isNotBlank() } ?: u.displayName ?: "Pixgram Account"
            )
            if (prefsStore.consumeUnexpectedSessionExpiry(u.uid)) {
                resolvedAuth?.let { authRef -> runCatching { authRef.signOut() } }
                startupSessionExpiredMessage = AuthManager.SESSION_EXPIRED_MESSAGE
            } else {
                prefsStore.markSignedInSessionActive(u.uid)
                if (resolvedAuth != null) {
                    AuthManager.verifyActiveSessionStatus(
                        auth = resolvedAuth,
                        onAccountDisabled = { msg ->
                            prefsStore.clearActiveSignedInSession(manualSignOut = true)
                            startupDisabledMessage = msg
                        },
                        onSessionExpired = { msg ->
                            prefsStore.clearActiveSignedInSession(manualSignOut = true)
                            startupSessionExpiredMessage = msg
                        }
                    )
                }
            }
        } else {
            prefsStore.ensureCurrentDeviceSession(
                accountUid = "guest",
                accountLabel = "Guest device session"
            )
            if (prefsStore.consumeUnexpectedSessionExpiry(null)) {
                startupSessionExpiredMessage = AuthManager.SESSION_EXPIRED_MESSAGE
            }
        }
    }

    val user = currentUser
    if (user == null || resolvedAuth == null) {
        GuestMainShell(
            prefsStore = prefsStore,
            isIncognito = isIncognito,
            rememberedAccounts = rememberedAccounts,
            startupDisabledMessage = startupDisabledMessage,
            onConsumeStartupDisabledMessage = { startupDisabledMessage = null },
            startupSessionExpiredMessage = startupSessionExpiredMessage,
            onConsumeStartupSessionExpiredMessage = { startupSessionExpiredMessage = null },
            sharedYouTubeText = sharedYouTubeText,
            onConsumeSharedYouTube = onConsumeSharedYouTube,
            sharedSocialLink = sharedSocialLink,
            onConsumeSharedSocial = onConsumeSharedSocial,
            sharedMediaUri = sharedMediaUri,
            onConsumeSharedMedia = onConsumeSharedMedia,
            sharedMediaUris = sharedMediaUris,
            onConsumeSharedMediaList = onConsumeSharedMediaList,
            selectedTab = activeTab,
            libraryResetNonce = libraryResetNonce,
            onSelectTab = handleSelectTab
        )
    } else {
        key(user.uid) {
            PixgramMainShell(
                prefsStore = prefsStore,
                isIncognito = isIncognito,
                rememberedAccounts = rememberedAccounts,
                currentUserId = user.uid,
                displayName = user.displayName,
                email = user.email,
                avatarUrl = user.photoUrl?.toString(),
                startupSessionExpiredMessage = startupSessionExpiredMessage,
                onTriggerSessionExpired = { msg ->
                    prefsStore.clearActiveSignedInSession(manualSignOut = true)
                    startupSessionExpiredMessage = msg
                    AuthManager.signOut(credentialManager, coroutineScope)
                },
                onConsumeStartupSessionExpiredMessage = { startupSessionExpiredMessage = null },
                spotifyCallbackUri = spotifyCallbackUri,
                onConsumeSpotifyCallback = onConsumeSpotifyCallback,
                sharedYouTubeText = sharedYouTubeText,
                onConsumeSharedYouTube = onConsumeSharedYouTube,
                sharedSocialLink = sharedSocialLink,
                onConsumeSharedSocial = onConsumeSharedSocial,
                sharedMediaUri = sharedMediaUri,
                onConsumeSharedMedia = onConsumeSharedMedia,
                sharedMediaUris = sharedMediaUris,
                onConsumeSharedMediaList = onConsumeSharedMediaList,
                selectedTab = activeTab,
                libraryResetNonce = libraryResetNonce,
                onSelectTab = handleSelectTab
            )
        }
    }
}

@Composable
private fun GuestMainShell(
    prefsStore: AccountPreferencesStore,
    isIncognito: Boolean,
    rememberedAccounts: List<RememberedAccount>,
    startupDisabledMessage: String? = null,
    onConsumeStartupDisabledMessage: () -> Unit = {},
    startupSessionExpiredMessage: String? = null,
    onConsumeStartupSessionExpiredMessage: () -> Unit = {},
    sharedYouTubeText: String?,
    onConsumeSharedYouTube: () -> Unit,
    sharedSocialLink: SharedSocialLinkIntent?,
    onConsumeSharedSocial: () -> Unit,
    sharedMediaUri: Uri?,
    onConsumeSharedMedia: () -> Unit,
    sharedMediaUris: List<Uri>,
    onConsumeSharedMediaList: () -> Unit,
    selectedTab: PixgramTab,
    libraryResetNonce: Int = 0,
    onSelectTab: (PixgramTab) -> Unit
) {
    val context = LocalContext.current
    val palette = PixgramTheme.palette
    val coroutineScope = rememberCoroutineScope()
    val guestSearchHistory by prefsStore.guestSearchHistory.collectAsStateWithLifecycle()
    val accountAppeals by prefsStore.accountAppeals.collectAsStateWithLifecycle()
    val suspensionRecord by prefsStore.suspensionRecord.collectAsStateWithLifecycle()
    val privateAccountEnabled by prefsStore.privateAccountEnabled.collectAsStateWithLifecycle()
    val pushNotificationsEnabled by prefsStore.pushNotificationsEnabled.collectAsStateWithLifecycle()
    val notifyCreatorsEnabled by prefsStore.notifyCreatorsEnabled.collectAsStateWithLifecycle()
    val notifyInteractionsEnabled by prefsStore.notifyInteractionsEnabled.collectAsStateWithLifecycle()
    val notifyShortsEnabled by prefsStore.notifyShortsEnabled.collectAsStateWithLifecycle()
    val notificationPromptDismissed by prefsStore.notificationPromptDismissed.collectAsStateWithLifecycle()
    val liquidGlassNavEnabled by prefsStore.liquidGlassNavEnabled.collectAsStateWithLifecycle()
    val loginDeviceSessions by prefsStore.loginDeviceSessions.collectAsStateWithLifecycle()
    val webDesktopLayoutEnabled by prefsStore.webDesktopLayoutEnabled.collectAsStateWithLifecycle()
    val iosHandoffSyncEnabled by prefsStore.iosHandoffSyncEnabled.collectAsStateWithLifecycle()
    val tvAutoplayEnabled by prefsStore.tvAutoplayEnabled.collectAsStateWithLifecycle()
    val linkedWebSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.WEB }
    }
    val linkedIosSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.IOS }
    }
    val linkedTvSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.SMART_TV }
    }
    val shortViewCounts by prefsStore.shortViewCounts.collectAsStateWithLifecycle()
    val signInDraft by prefsStore.signInDraft.collectAsStateWithLifecycle()
    val mar10CoinCount by prefsStore.mar10CoinCount.collectAsStateWithLifecycle()
    val guestYouTubeRepo = remember(context) { YouTubeRepository(context) }
    val guestSocialRepo = remember(context) { SocialImportRepository(context) }
    val guestSnackbarHostState = remember { SnackbarHostState() }

    var showSignInDialog by remember { mutableStateOf(false) }
    var selectedGuestNote by remember { mutableStateOf<NoteBubble?>(null) }
    var showMar10Hub by remember { mutableStateOf(false) }
    var showSignInPage by remember { mutableStateOf(false) }
    var showSignUpPage by remember { mutableStateOf(false) }
    var showSearchPage by remember { mutableStateOf(false) }
    var showVoiceSearch by remember { mutableStateOf(false) }
    var showSettingsPage by remember { mutableStateOf(false) }
    var showLoginDevicesPage by remember { mutableStateOf(false) }
    var showPixgramWebPage by remember { mutableStateOf(false) }
    var showPixgramIosPage by remember { mutableStateOf(false) }
    var showPixgramSmartTvPage by remember { mutableStateOf(false) }
    var showMessagesPage by remember { mutableStateOf(false) }
    var showSupportWebPage by remember { mutableStateOf(false) }
    var supportWebUrl by remember { mutableStateOf(GOOGLE_ACCOUNT_YOUTUBE_HELP_URL) }
    var supportWebTitle by remember { mutableStateOf<String?>(null) }
    var showAccountRecoveryPage by remember { mutableStateOf(false) }
    var disabledAccountDialogMessage by remember { mutableStateOf<String?>(null) }
    var sessionExpiredDialogMessage by remember { mutableStateOf<String?>(null) }
    var showAppUpdateDialog by remember {
        mutableStateOf(prefsStore.shouldPromptAppUpdateOnStartup())
    }
    var showAudioLibraryPage by remember { mutableStateOf(false) }
    var showShortsAnalyticsPage by remember { mutableStateOf(false) }
    var showYouTubeImportPage by remember { mutableStateOf(false) }
    var showSocialImportPage by remember { mutableStateOf(false) }
    var socialImportInitialPlatform by remember { mutableStateOf(SocialImportPlatform.INSTAGRAM) }
    var pendingSharedYouTubeUrl by remember { mutableStateOf("") }
    var pendingSharedSocialUrl by remember { mutableStateOf("") }
    var activeProfileRoute by remember { mutableStateOf<ProfileRouteTarget?>(null) }
    var followAuthTarget by remember { mutableStateOf<ProfileRouteTarget?>(null) }
    var guestSearchQuery by remember { mutableStateOf("") }
    var isGuestRefreshing by remember { mutableStateOf(false) }
    var guestFeedErrorMessage by remember { mutableStateOf<String?>(null) }
    var guestShortsErrorReason by remember { mutableStateOf<ShortsErrorReason?>(null) }
    var libraryInitialSection by remember { mutableStateOf<LibrarySection?>(null) }
    var guestPollVotes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var guestPollAdjustments by remember { mutableStateOf<Map<String, Pair<Long, Long>>>(emptyMap()) }
    LaunchedEffect(selectedTab) {
        if (selectedTab != PixgramTab.LIBRARY) {
            libraryInitialSection = null
        }
        if (selectedTab == PixgramTab.SHORTS && !isDeviceOnline(context)) {
            guestFeedErrorMessage = context.getString(R.string.feed_refresh_offline_body)
            guestShortsErrorReason = ShortsErrorReason.NO_INTERNET
        }
    }
    LaunchedEffect(libraryResetNonce) {
        if (libraryResetNonce > 0) {
            libraryInitialSection = null
        }
    }
    val onGuestVotePoll: (StorySlide, String) -> Unit = { slide, option ->
        if (slide.hasPollSticker && !guestPollVotes.containsKey(slide.id)) {
            val clean = if (option == "B") "B" else "A"
            guestPollVotes = guestPollVotes + (slide.id to clean)
            val adj = guestPollAdjustments[slide.id] ?: (0L to 0L)
            guestPollAdjustments = guestPollAdjustments + (
                slide.id to if (clean == "A") (adj.first + 1L) to adj.second else adj.first to (adj.second + 1L)
            )
        }
    }
    val guestCredentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val triggerGuestFeedRefresh: () -> Unit = {
        if (!isGuestRefreshing) {
            guestFeedErrorMessage = null
            guestShortsErrorReason = null
            if (!isDeviceOnline(context)) {
                guestFeedErrorMessage = context.getString(R.string.feed_refresh_offline_body)
                guestShortsErrorReason = ShortsErrorReason.NO_INTERNET
            } else {
                isGuestRefreshing = true
                AuthManager.attemptAutoSignIn(
                    context = context,
                    credentialManager = guestCredentialManager,
                    onAuthSuccess = {
                        isGuestRefreshing = false
                    },
                    onUnauthenticated = {
                        isGuestRefreshing = false
                        coroutineScope.launch {
                            guestSnackbarHostState.showSnackbar("Sign in to load community posts")
                        }
                    },
                    scope = coroutineScope,
                    onAccountDisabled = { disabledMsg ->
                        isGuestRefreshing = false
                        disabledAccountDialogMessage = disabledMsg
                    }
                )
            }
        }
    }

    LaunchedEffect(startupDisabledMessage) {
        val msg = startupDisabledMessage
        if (!msg.isNullOrBlank()) {
            disabledAccountDialogMessage = msg
            onConsumeStartupDisabledMessage()
        }
    }

    LaunchedEffect(startupSessionExpiredMessage) {
        val msg = startupSessionExpiredMessage
        if (!msg.isNullOrBlank()) {
            sessionExpiredDialogMessage = msg
            onConsumeStartupSessionExpiredMessage()
        }
    }

    LaunchedEffect(sharedYouTubeText) {
        val text = sharedYouTubeText
        if (!text.isNullOrBlank()) {
            pendingSharedYouTubeUrl = text
            showYouTubeImportPage = true
            onConsumeSharedYouTube()
        }
    }

    LaunchedEffect(sharedSocialLink) {
        val incoming = sharedSocialLink
        if (incoming != null) {
            socialImportInitialPlatform = incoming.platform
            pendingSharedSocialUrl = incoming.url
            showSocialImportPage = true
            onConsumeSharedSocial()
        }
    }

    LaunchedEffect(sharedMediaUri) {
        if (sharedMediaUri != null) {
            onConsumeSharedMedia()
            showSignInDialog = true
        }
    }

    LaunchedEffect(sharedMediaUris) {
        if (sharedMediaUris.isNotEmpty()) {
            onConsumeSharedMediaList()
            showSignInDialog = true
        }
    }

    val guestShorts = remember {
        StarterShowcase.starterPosts.filter { it.mediaType == PostItem.MEDIA_SHORT }
    }

    val hasFullScreenOverlay = showSearchPage ||
        showVoiceSearch ||
        showSettingsPage ||
        showLoginDevicesPage ||
        showPixgramWebPage ||
        showPixgramIosPage ||
        showPixgramSmartTvPage ||
        showMessagesPage ||
        showSupportWebPage ||
        showAccountRecoveryPage ||
        showSignInPage ||
        showSignUpPage ||
        showAudioLibraryPage ||
        showShortsAnalyticsPage ||
        showYouTubeImportPage ||
        showSocialImportPage ||
        activeProfileRoute != null ||
        followAuthTarget != null

    if (selectedTab != PixgramTab.HOME && !hasFullScreenOverlay) {
        BackHandler { onSelectTab(PixgramTab.HOME) }
    }

    val guestBottomOverlayPadding = if (liquidGlassNavEnabled && !hasFullScreenOverlay) 96.dp else 0.dp

    CompositionLocalProvider(LocalPixgramBottomBarPadding provides guestBottomOverlayPadding) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = guestSnackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (liquidGlassNavEnabled && !hasFullScreenOverlay) 88.dp else 0.dp
                    )
                )
            },
            bottomBar = {
                if (!hasFullScreenOverlay && !liquidGlassNavEnabled) {
                    PixgramBottomBar(
                        selectedTab = selectedTab,
                        hasUnreadSubscriptions = true,
                        isLiquidGlass = false,
                        onSelectTab = onSelectTab
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            when (selectedTab) {
                PixgramTab.HOME -> HomeGuestScreen(
                    isIncognito = isIncognito,
                    pushNotificationsEnabled = pushNotificationsEnabled,
                    notificationPromptDismissed = notificationPromptDismissed,
                    onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                    onDismissNotificationPrompt = prefsStore::dismissNotificationPrompt,
                    onOpenNotifications = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                    onOpenSearch = { showSearchPage = true },
                    onOpenSettings = { showSettingsPage = true },
                    onOpenShorts = { onSelectTab(PixgramTab.SHORTS) },
                    onRequestSignIn = { showSignInDialog = true },
                    onCreateAccount = { showSignUpPage = true },
                    onOpenSignInPage = { showSignInPage = true },
                    isRefreshing = isGuestRefreshing,
                    feedErrorMessage = guestFeedErrorMessage,
                    onRefreshFeed = triggerGuestFeedRefresh,
                    onRetryFeed = triggerGuestFeedRefresh,
                    onDismissFeedError = {
                        guestFeedErrorMessage = null
                        guestShortsErrorReason = null
                    },
                    notes = StarterShowcase.starterNotes,
                    onAddOrEditNote = { showSignInDialog = true },
                    onNoteClick = { note -> selectedGuestNote = note },
                    mar10Coins = mar10CoinCount,
                    onTapMar10Coin = { prefsStore.incrementMar10Coins() },
                    onOpenMar10Hub = { showMar10Hub = true },
                    onOpenSmartTv = { showPixgramSmartTvPage = true }
                )

                PixgramTab.SHORTS -> ShortsScreen(
                    currentUserId = "",
                    shorts = guestShorts,
                    onToggleLike = { showSignInDialog = true },
                    onOpenComments = { showSignInDialog = true },
                    onSharePost = { post ->
                        safeStartShareChooser(
                            context = context,
                            shareText = "@${post.authorHandle} on Pixgram: ${post.caption}",
                            chooserTitle = "Share post"
                        )
                    },
                    onShareToStory = { showSignInDialog = true },
                    onToggleBookmark = { showSignInDialog = true },
                    onToggleWatchLater = { showSignInDialog = true },
                    onToggleDownload = { showSignInDialog = true },
                    onToggleSubscribe = { showSignInDialog = true },
                    onCreatorClick = { post ->
                        activeProfileRoute = ProfileRouteTarget(
                            handle = post.authorHandle,
                            displayName = post.authorName,
                            avatarKey = post.authorAvatarKey
                        )
                    },
                    onOpenCreatorByHandle = { handle, avatar ->
                        activeProfileRoute = ProfileRouteTarget(
                            handle = handle,
                            displayName = handle,
                            avatarKey = avatar
                        )
                    },
                    onUseSound = { _ -> showSignInDialog = true },
                    onRemixShort = { _ -> showSignInDialog = true },
                    onRequestSignIn = { showSignInDialog = true },
                    onOpenAnalytics = { showShortsAnalyticsPage = true },
                    onOpenAudioLibrary = { showAudioLibraryPage = true },
                    onOpenYouTubeImport = { showYouTubeImportPage = true },
                    onOpenSocialImport = {
                        socialImportInitialPlatform = SocialImportPlatform.INSTAGRAM
                        showSocialImportPage = true
                    },
                    onOpenSmartTv = { showPixgramSmartTvPage = true },
                    onCreateShort = { showSignInDialog = true },
                    feedErrorMessage = guestFeedErrorMessage,
                    shortsErrorReason = guestShortsErrorReason ?: resolveShortsErrorReason(
                        failureKind = null,
                        errorMessage = guestFeedErrorMessage,
                        rawError = null
                    ),
                    isRefreshing = isGuestRefreshing,
                    onRetryFeed = triggerGuestFeedRefresh,
                    onDismissFeedError = {
                        guestFeedErrorMessage = null
                        guestShortsErrorReason = null
                    }
                )

                PixgramTab.SUBSCRIPTIONS -> TabAuthPage(
                    tab = PixgramTab.SUBSCRIPTIONS,
                    onAuthSuccess = {},
                    onCreateAccount = { showSignUpPage = true },
                    onOpenSignInPage = { showSignInPage = true },
                    onOpenSupportHelp = {
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenAccountRecovery = { showAccountRecoveryPage = true },
                    onAccountDisabled = { msg -> disabledAccountDialogMessage = msg }
                )

                PixgramTab.NOTIFICATIONS -> NotificationsOverlayScreen(
                    pushNotificationsEnabled = pushNotificationsEnabled,
                    notifyCreatorsEnabled = notifyCreatorsEnabled,
                    notifyInteractionsEnabled = notifyInteractionsEnabled,
                    notifyShortsEnabled = notifyShortsEnabled,
                    subscriptions = emptyList(),
                    recentPosts = StarterShowcase.starterPosts,
                    onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                    onSetNotifyCreatorsEnabled = prefsStore::setNotifyCreatorsEnabled,
                    onSetNotifyInteractionsEnabled = prefsStore::setNotifyInteractionsEnabled,
                    onSetNotifyShortsEnabled = prefsStore::setNotifyShortsEnabled,
                    onOpenSubscriptions = { onSelectTab(PixgramTab.SUBSCRIPTIONS) },
                    onStatusMessage = { msg ->
                        coroutineScope.launch { guestSnackbarHostState.showSnackbar(msg) }
                    },
                    onDismiss = { onSelectTab(PixgramTab.HOME) },
                    isTopLevelTab = true
                )

                PixgramTab.LIBRARY -> {
                    val pendingGuest = remember(showSignUpPage, showSignInPage, rememberedAccounts) {
                        prefsStore.peekPendingSignUpProfile()
                    }
                    val guestProfile = remember(pendingGuest, rememberedAccounts) {
                        when {
                            pendingGuest != null -> UserProfile(
                                userId = "guest_${pendingGuest.username}",
                                username = pendingGuest.username,
                                displayName = pendingGuest.fullName,
                                email = pendingGuest.email,
                                avatarKey = StarterShowcase.ASSET_COFFEE
                            )
                            rememberedAccounts.any { !it.isChildAccount } -> {
                                val acc = rememberedAccounts.first { !it.isChildAccount }
                                UserProfile(
                                    userId = acc.uid,
                                    username = acc.username,
                                    displayName = acc.displayName,
                                    email = acc.email,
                                    avatarKey = acc.avatarKey
                                )
                            }
                            else -> null
                        }
                    }
                    val offlineBundles = remember(selectedTab, showSignUpPage) {
                        prefsStore.listOfflinePostBundles()
                    }
                    LibraryScreen(
                        currentUserId = "",
                        profile = guestProfile,
                        userPosts = emptyList(),
                        bookmarks = emptyList(),
                        watchLater = emptyList(),
                        downloads = offlineBundles,
                        watchHistory = emptyList(),
                        allPosts = StarterShowcase.starterPosts,
                        likedPostIds = emptySet(),
                        subscriptionsCount = 0,
                        importedSoundsCount = 0,
                        importedVideos = emptyList(),
                        isIncognito = isIncognito,
                        isPrivateAccount = privateAccountEnabled,
                        onCreatePost = { showSignInDialog = true },
                        onImportGooglePhoto = { showSignInDialog = true },
                        onPickVisualMedia = { showSignInDialog = true },
                        onOpenAudioLibrary = { showAudioLibraryPage = true },
                        onOpenShortsAnalytics = { showShortsAnalyticsPage = true },
                        onOpenYouTubeImport = { showYouTubeImportPage = true },
                        onOpenSocialImport = { platform ->
                            socialImportInitialPlatform = platform
                            showSocialImportPage = true
                        },
                        onOpenSearch = { showSearchPage = true },
                        onOpenSettings = { showSettingsPage = true },
                        onOpenProfilePage = {
                            if (guestProfile != null) {
                                activeProfileRoute = ProfileRouteTarget(
                                    handle = guestProfile.username,
                                    displayName = guestProfile.displayName,
                                    avatarKey = guestProfile.avatarKey,
                                    bio = guestProfile.bio
                                )
                            } else {
                                val firstCreator = StarterShowcase.creators.firstOrNull()
                                if (firstCreator != null) {
                                    activeProfileRoute = ProfileRouteTarget(
                                        handle = firstCreator.handle,
                                        displayName = firstCreator.displayName,
                                        avatarKey = firstCreator.avatarKey,
                                        bio = firstCreator.tagline
                                    )
                                } else {
                                    showSignInDialog = true
                                }
                            }
                        },
                        pushNotificationsEnabled = pushNotificationsEnabled,
                        onOpenNotifications = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                        onOpenMessages = { showMessagesPage = true },
                        onClearWatchHistory = {},
                        onDoubleTapLike = { showSignInDialog = true },
                        onToggleLike = { showSignInDialog = true },
                        onOpenComments = { showSignInDialog = true },
                        onSharePost = { post ->
                            safeStartShareChooser(
                                context = context,
                                shareText = "@${post.authorHandle} on Pixgram: ${post.caption}",
                                chooserTitle = "Share post"
                            )
                        },
                        onShareToStory = { showSignInDialog = true },
                        onOpenCreateStory = { showSignInDialog = true },
                        onToggleBookmark = { showSignInDialog = true },
                        onToggleWatchLater = { showSignInDialog = true },
                        onToggleDownload = { showSignInDialog = true },
                        onToggleSubscribe = { showSignInDialog = true },
                        onRecordWatchHistory = {},
                        onDeletePost = {},
                        onShareSlideToStory = { showSignInDialog = true },
                        pollVotesByStoryId = guestPollVotes,
                        pollCountAdjustments = guestPollAdjustments,
                        onVotePoll = onGuestVotePoll,
                        initialSection = libraryInitialSection,
                        isSignedIn = false,
                        onRequestSignIn = { showSignInDialog = true },
                        onCreateAccount = { showSignUpPage = true },
                        onOpenSignInPage = { showSignInPage = true },
                        navResetKey = libraryResetNonce
                    )
                }
            }

            if (liquidGlassNavEnabled && !hasFullScreenOverlay) {
                PixgramBottomBar(
                    selectedTab = selectedTab,
                    hasUnreadSubscriptions = true,
                    isLiquidGlass = true,
                    useDarkGlass = selectedTab == PixgramTab.SHORTS,
                    onSelectTab = onSelectTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("main_liquid_glass_nav_bar")
                )
            }

            if (showSearchPage) {
                SearchScreen(
                    currentUserId = "",
                    initialQuery = guestSearchQuery,
                    isIncognito = isIncognito,
                    allPosts = StarterShowcase.starterPosts,
                    searchHistory = guestSearchHistory,
                    onQueryChange = { guestSearchQuery = it },
                    onSubmitSearch = { q -> prefsStore.recordGuestSearch(q) },
                    onDeleteHistoryEntry = prefsStore::deleteGuestSearch,
                    onClearAllHistory = prefsStore::clearGuestSearchHistory,
                    onOpenVoiceSearch = { showVoiceSearch = true },
                    onDoubleTapLike = { showSignInDialog = true },
                    onToggleLike = { showSignInDialog = true },
                    onOpenComments = { showSignInDialog = true },
                    onSharePost = { post ->
                        safeStartShareChooser(
                            context = context,
                            shareText = "@${post.authorHandle} on Pixgram: ${post.caption}",
                            chooserTitle = "Share post"
                        )
                    },
                    onShareToStory = { showSignInDialog = true },
                    onToggleBookmark = { showSignInDialog = true },
                    onToggleWatchLater = { showSignInDialog = true },
                    onToggleDownload = { showSignInDialog = true },
                    onToggleSubscribe = { showSignInDialog = true },
                    onRecordWatchHistory = {},
                    onCreatorClick = { handle, name, avatar ->
                        activeProfileRoute = ProfileRouteTarget(
                            handle = handle,
                            displayName = name,
                            avatarKey = avatar
                        )
                    },
                    onDeletePost = {},
                    onBack = { showSearchPage = false },
                    onOpenYouTubeLink = { link ->
                        showSearchPage = false
                        pendingSharedYouTubeUrl = link
                        showYouTubeImportPage = true
                    },
                    onOpenSocialLink = { link, platform ->
                        showSearchPage = false
                        socialImportInitialPlatform = platform
                        pendingSharedSocialUrl = link
                        showSocialImportPage = true
                    },
                    onRequestSignIn = { showSignInDialog = true }
                )
            }

            if (showVoiceSearch) {
                VoiceSearchScreen(
                    onResult = { spoken ->
                        guestSearchQuery = spoken
                        prefsStore.recordGuestSearch(spoken)
                        showVoiceSearch = false
                        showSearchPage = true
                    },
                    onDismiss = { showVoiceSearch = false }
                )
            }

            if (showSettingsPage) {
                SettingsAndAccountsScreen(
                    isSignedIn = false,
                    currentUserId = "",
                    profile = null,
                    rememberedAccounts = rememberedAccounts,
                    isIncognito = isIncognito,
                    isPrivateAccount = privateAccountEnabled,
                    pushNotificationsEnabled = pushNotificationsEnabled,
                    selectedTab = selectedTab,
                    hasUnreadSubscriptions = true,
                    onSelectTab = onSelectTab,
                    isLiquidGlassNav = liquidGlassNavEnabled,
                    onSetLiquidGlassNav = prefsStore::setLiquidGlassNavEnabled,
                    onToggleIncognito = prefsStore::setIncognitoEnabled,
                    onSetPrivateAccount = { isPrivate ->
                        prefsStore.setPrivateAccountEnabled(isPrivate)
                        coroutineScope.launch {
                            guestSnackbarHostState.showSnackbar(
                                if (isPrivate) "Account set to Private" else "Account set to Public"
                            )
                        }
                    },
                    onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                    onOpenNotificationsCenter = {
                        showSettingsPage = false
                        onSelectTab(PixgramTab.NOTIFICATIONS)
                    },
                    onOpenSignInPage = {
                        showSettingsPage = false
                        showSignInPage = true
                    },
                    onOpenCreateAccount = {
                        showSettingsPage = false
                        showSignUpPage = true
                    },
                    onOpenProfilePage = {
                        val firstCreator = StarterShowcase.creators.firstOrNull()
                        showSettingsPage = false
                        if (firstCreator != null) {
                            activeProfileRoute = ProfileRouteTarget(
                                handle = firstCreator.handle,
                                displayName = firstCreator.displayName,
                                avatarKey = firstCreator.avatarKey,
                                bio = firstCreator.tagline
                            )
                        }
                    },
                    onOpenStoriesArchive = {
                        showSettingsPage = false
                        libraryInitialSection = LibrarySection.STORIES_ARCHIVE
                        onSelectTab(PixgramTab.LIBRARY)
                    },
                    onAddChildAccount = { name, handle ->
                        prefsStore.addChildAccountProfile(name, handle)
                    },
                    onOpenEditProfile = null,
                    onOpenAudioLibrary = {
                        showSettingsPage = false
                        showAudioLibraryPage = true
                    },
                    onOpenYouTubeImport = {
                        showSettingsPage = false
                        showYouTubeImportPage = true
                    },
                    onOpenSocialImport = { platform ->
                        showSettingsPage = false
                        socialImportInitialPlatform = platform
                        showSocialImportPage = true
                    },
                    onOpenSupportHelp = {
                        showSettingsPage = false
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenChangePasswordPage = {
                        showSettingsPage = false
                        supportWebTitle = context.getString(R.string.settings_change_password_title)
                        supportWebUrl = GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL
                        showSupportWebPage = true
                    },
                    onOpenAccountRecovery = {
                        showSettingsPage = false
                        showAccountRecoveryPage = true
                    },
                    onOpenLoginDevices = {
                        showSettingsPage = false
                        showLoginDevicesPage = true
                    },
                    loginDevicesCount = loginDeviceSessions.size.coerceAtLeast(1),
                    onOpenPixgramWeb = {
                        showSettingsPage = false
                        showPixgramWebPage = true
                    },
                    onOpenPixgramIos = {
                        showSettingsPage = false
                        showPixgramIosPage = true
                    },
                    onOpenPixgramSmartTv = {
                        showSettingsPage = false
                        showPixgramSmartTvPage = true
                    },
                    linkedWebCount = linkedWebSessions.size,
                    linkedIosCount = linkedIosSessions.size,
                    linkedTvCount = linkedTvSessions.size,
                    onCheckAppUpdates = {
                        showSettingsPage = false
                        showAppUpdateDialog = true
                    },
                    onAccountDisabled = { msg ->
                        showSettingsPage = false
                        disabledAccountDialogMessage = msg
                    },
                    onClearSearchHistory = prefsStore::clearGuestSearchHistory,
                    onClearWatchHistory = null,
                    onSignOut = {},
                    onDismiss = { showSettingsPage = false }
                )
            }

            if (showLoginDevicesPage) {
                LoginDevicesScreen(
                    deviceSessions = loginDeviceSessions,
                    isSignedIn = false,
                    currentUserLabel = "Guest device session",
                    onLogOutSelectedDevices = { ids ->
                        val result = prefsStore.logOutDeviceSessions(ids, "")
                        if (result.loggedOutCount > 0) {
                            coroutineScope.launch {
                                guestSnackbarHostState.showSnackbar("Logged out of ${result.loggedOutCount} device(s)")
                            }
                        }
                    },
                    onLogOutCurrentDevice = {},
                    onOpenWebPlatform = {
                        showLoginDevicesPage = false
                        showPixgramWebPage = true
                    },
                    onOpenIosPlatform = {
                        showLoginDevicesPage = false
                        showPixgramIosPage = true
                    },
                    onOpenSmartTvPlatform = {
                        showLoginDevicesPage = false
                        showPixgramSmartTvPage = true
                    },
                    onBack = {
                        showLoginDevicesPage = false
                        showSettingsPage = true
                    }
                )
            }

            if (showSignInPage) {
                SignInFlowScreen(
                    isSignedIn = false,
                    savedDraft = signInDraft,
                    onSaveDraft = prefsStore::saveSignInDraft,
                    onClearDraft = prefsStore::clearSignInDraft,
                    onGuestCredentialsReady = { draft ->
                        prefsStore.savePendingSignUpProfile(draft)
                        prefsStore.upsertRememberedAccount(
                            uid = "signin_${draft.username}",
                            displayName = draft.fullName,
                            email = draft.email,
                            avatarUrl = StarterShowcase.ASSET_COFFEE,
                            username = draft.username
                        )
                    },
                    onSignedInProfileUpdate = { _, _, onDone -> onDone(true) },
                    onGoogleAuthSuccess = { showSignInPage = false },
                    onOpenCreateAccount = {
                        showSignInPage = false
                        showSignUpPage = true
                    },
                    onOpenSupportHelp = {
                        showSignInPage = false
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenAccountRecovery = {
                        showSignInPage = false
                        showAccountRecoveryPage = true
                    },
                    onAccountDisabled = { msg ->
                        showSignInPage = false
                        disabledAccountDialogMessage = msg
                    },
                    onDismiss = { showSignInPage = false }
                )
            }

            if (showSignUpPage) {
                SignUpFlowScreen(
                    isSignedIn = false,
                    onGuestSignUpComplete = { draft ->
                        prefsStore.savePendingSignUpProfile(draft)
                        prefsStore.upsertRememberedAccount(
                            uid = "signup_${draft.username}",
                            displayName = draft.fullName,
                            email = draft.email,
                            avatarUrl = StarterShowcase.ASSET_COFFEE,
                            username = draft.username
                        )
                        coroutineScope.launch {
                            guestSnackbarHostState.showSnackbar("Account @${draft.username} created")
                        }
                    },
                    onSignedInSignUpComplete = { _, onDone -> onDone(true) },
                    onGoogleAuthSuccess = { showSignUpPage = false },
                    onOpenSupportHelp = {
                        showSignUpPage = false
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenAccountRecovery = {
                        showSignUpPage = false
                        showAccountRecoveryPage = true
                    },
                    onAccountDisabled = { msg ->
                        showSignUpPage = false
                        disabledAccountDialogMessage = msg
                    },
                    onDismiss = { showSignUpPage = false }
                )
            }

            if (showSocialImportPage) {
                SocialImportScreen(
                    initialPlatform = socialImportInitialPlatform,
                    importedItems = emptyList(),
                    resolvedPreview = null,
                    isLoading = false,
                    isSignedIn = false,
                    initialSharedUrl = pendingSharedSocialUrl,
                    onOpenPlatformApp = { platform -> guestSocialRepo.openPlatformApp(platform) },
                    onImportLink = { _, _ ->
                        showSocialImportPage = false
                        showSignInDialog = true
                    },
                    onDeleteImportedItem = {},
                    onShareToPixgram = {
                        showSocialImportPage = false
                        showSignInDialog = true
                    },
                    onRequireSignIn = {
                        showSocialImportPage = false
                        showSignInDialog = true
                    },
                    onDismiss = {
                        showSocialImportPage = false
                        pendingSharedSocialUrl = ""
                    }
                )
            }

            if (showYouTubeImportPage) {
                YouTubeImportScreen(
                    importedVideos = emptyList(),
                    youtubeResults = emptyList(),
                    isLoading = false,
                    isSearchConfigured = guestYouTubeRepo.isApiKeyConfigured(),
                    isSignedIn = false,
                    initialSharedUrl = pendingSharedYouTubeUrl,
                    onOpenYouTubeApp = { guestYouTubeRepo.openYouTubeApp() },
                    onImportYouTubeLink = {
                        showYouTubeImportPage = false
                        showSignInDialog = true
                    },
                    onSearchYouTube = {
                        showYouTubeImportPage = false
                        showSignInDialog = true
                    },
                    onSaveYouTubeVideo = {},
                    onDeleteImportedVideo = {},
                    onShareToPixgram = {
                        showYouTubeImportPage = false
                        showSignInDialog = true
                    },
                    onRequireSignIn = {
                        showYouTubeImportPage = false
                        showSignInDialog = true
                    },
                    onDismiss = {
                        showYouTubeImportPage = false
                        pendingSharedYouTubeUrl = ""
                    }
                )
            }

            if (showAudioLibraryPage) {
                AudioLibraryScreen(
                    importedSounds = emptyList(),
                    spotifySession = SpotifySessionState(),
                    spotifyTracks = emptyList(),
                    spotifyPlaylists = emptyList(),
                    isSpotifyLoading = false,
                    isSignedIn = false,
                    onConnectSpotify = {
                        showAudioLibraryPage = false
                        showSignInDialog = true
                    },
                    onDisconnectSpotify = {},
                    onLoadSpotifySaved = {},
                    onLoadSpotifyPlaylist = {},
                    onSearchSpotify = {},
                    onImportSpotifyLink = {
                        showAudioLibraryPage = false
                        showSignInDialog = true
                    },
                    onSaveSpotifyTrack = {},
                    onImportLocalAudio = { _, _ ->
                        showAudioLibraryPage = false
                        showSignInDialog = true
                    },
                    onDeleteImportedSound = {},
                    onUseAudio = {
                        showAudioLibraryPage = false
                        showSignInDialog = true
                    },
                    onRequireSignIn = {
                        showAudioLibraryPage = false
                        showSignInDialog = true
                    },
                    onDismiss = { showAudioLibraryPage = false }
                )
            }

            val guestProfileRoute = activeProfileRoute
            if (guestProfileRoute != null) {
                UserProfileScreen(
                    target = guestProfileRoute,
                    currentUserId = "",
                    ownProfile = null,
                    allPosts = StarterShowcase.starterPosts,
                    isSubscribed = false,
                    isIncognito = isIncognito,
                    onToggleSubscribe = {
                        prefsStore.savePendingFollowCreator(
                            handle = guestProfileRoute.handle,
                            displayName = guestProfileRoute.displayName,
                            avatarKey = guestProfileRoute.avatarKey
                        )
                        followAuthTarget = guestProfileRoute
                    },
                    onOpenEditProfile = null,
                    onOpenSettings = {
                        activeProfileRoute = null
                        showSettingsPage = true
                    },
                    onDoubleTapLike = { showSignInDialog = true },
                    onToggleLike = { showSignInDialog = true },
                    onOpenComments = { showSignInDialog = true },
                    onSharePost = { post ->
                        safeStartShareChooser(
                            context = context,
                            shareText = "@${post.authorHandle} on Pixgram: ${post.caption}",
                            chooserTitle = "Share post"
                        )
                    },
                    onToggleBookmark = { showSignInDialog = true },
                    onToggleWatchLater = { showSignInDialog = true },
                    onToggleDownload = { showSignInDialog = true },
                    onRecordWatchHistory = {},
                    onDeletePost = {},
                    onBack = { activeProfileRoute = null },
                    allStories = StarterShowcase.starterStories,
                    onOpenCreateStory = { showSignInDialog = true },
                    onShareToStory = { showSignInDialog = true },
                    onShareSlideToStory = { showSignInDialog = true },
                    pollVotesByStoryId = guestPollVotes,
                    pollCountAdjustments = guestPollAdjustments,
                    onVotePoll = onGuestVotePoll,
                    onRequestSignIn = { showSignInDialog = true }
                )
            }

            val pendingFollowAuth = followAuthTarget
            if (pendingFollowAuth != null) {
                FollowAuthPage(
                    targetHandle = pendingFollowAuth.handle,
                    targetDisplayName = pendingFollowAuth.displayName,
                    targetAvatarKey = pendingFollowAuth.avatarKey,
                    onAuthSuccess = {
                        followAuthTarget = null
                    },
                    onCreateAccount = {
                        followAuthTarget = null
                        showSignUpPage = true
                    },
                    onOpenSignInPage = {
                        followAuthTarget = null
                        showSignInPage = true
                    },
                    onOpenSupportHelp = {
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenAccountRecovery = {
                        followAuthTarget = null
                        showAccountRecoveryPage = true
                    },
                    onAccountDisabled = { msg ->
                        followAuthTarget = null
                        disabledAccountDialogMessage = msg
                    },
                    onBack = {
                        prefsStore.clearPendingFollowCreator()
                        followAuthTarget = null
                    }
                )
            }

            if (showMessagesPage) {
                MessagesScreen(
                    ownerId = "guest",
                    prefsStore = prefsStore,
                    isIncognito = isIncognito,
                    onOpenSupportPage = {
                        supportWebTitle = null
                        supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                        showSupportWebPage = true
                    },
                    onOpenCreatorProfile = { handle, name, avatar ->
                        showMessagesPage = false
                        activeProfileRoute = ProfileRouteTarget(
                            handle = handle,
                            displayName = name,
                            avatarKey = avatar
                        )
                    },
                    onBack = { showMessagesPage = false },
                    notes = StarterShowcase.starterNotes,
                    ownNote = null,
                    userAvatarKey = StarterShowcase.ASSET_COFFEE,
                    onAddOrEditNote = { showSignInDialog = true },
                    onNoteClick = { note -> selectedGuestNote = note }
                )
            }

            if (showAccountRecoveryPage) {
                AccountRecoveryScreen(
                    initialAccountIdentifier = rememberedAccounts.firstOrNull { !it.isChildAccount }?.email.orEmpty(),
                    suspensionRecord = suspensionRecord,
                    onEnsureSuspensionRecorded = prefsStore::ensureSuspensionRecorded,
                    onMarkSuspensionDisagreed = prefsStore::markSuspensionDisagreed,
                    submittedAppeals = accountAppeals,
                    onSubmitAppeal = prefsStore::submitAccountAppeal,
                    onRemoveAppeal = prefsStore::removeAccountAppeal,
                    onSwitchGoogleAccountSuccess = {
                        prefsStore.clearSuspensionRecord()
                        showAccountRecoveryPage = false
                    },
                    onCreateNewAccount = {
                        showAccountRecoveryPage = false
                        showSignUpPage = true
                    },
                    onOpenGoogleSupport = { url ->
                        supportWebTitle = null
                        supportWebUrl = url
                        showSupportWebPage = true
                    },
                    onBack = { showAccountRecoveryPage = false }
                )
            }

            if (showSupportWebPage) {
                GoogleSupportWebPageScreen(
                    url = supportWebUrl,
                    title = supportWebTitle ?: stringResource(R.string.support_page_title),
                    onBack = { showSupportWebPage = false }
                )
            }

            if (showShortsAnalyticsPage) {
                ShortsAnalyticsScreen(
                    currentUserId = "",
                    allShorts = guestShorts,
                    localViewCounts = shortViewCounts,
                    watchedPostIds = emptySet(),
                    onCreateShort = {
                        showShortsAnalyticsPage = false
                        showSignInDialog = true
                    },
                    onOpenShortsFeed = {
                        showShortsAnalyticsPage = false
                        onSelectTab(PixgramTab.SHORTS)
                    },
                    onBack = { showShortsAnalyticsPage = false }
                )
            }

            if (showPixgramWebPage) {
                PixgramWebScreen(
                    profile = null,
                    feedPosts = StarterShowcase.starterPosts,
                    shortsPosts = guestShorts,
                    isDesktopLayout = webDesktopLayoutEnabled,
                    onSetDesktopLayout = prefsStore::setWebDesktopLayoutEnabled,
                    linkedWebSessions = linkedWebSessions,
                    onLinkWebBrowser = { name, code ->
                        prefsStore.linkCompanionDevice(
                            platform = PixgramPlatformKind.WEB,
                            deviceName = name,
                            pairingCode = code,
                            accountUid = "guest",
                            accountLabel = "Guest Web Session"
                        )
                    },
                    onDisconnectWebSession = { sessionId ->
                        prefsStore.logOutDeviceSessions(setOf(sessionId), "")
                    },
                    onBack = { showPixgramWebPage = false }
                )
            }

            if (showPixgramIosPage) {
                PixgramIosScreen(
                    profile = null,
                    feedCount = StarterShowcase.starterPosts.size,
                    shortsCount = guestShorts.size,
                    iosHandoffSyncEnabled = iosHandoffSyncEnabled,
                    onSetIosHandoffSyncEnabled = prefsStore::setIosHandoffSyncEnabled,
                    linkedIosSessions = linkedIosSessions,
                    onLinkIosDevice = { name, code ->
                        prefsStore.linkCompanionDevice(
                            platform = PixgramPlatformKind.IOS,
                            deviceName = name,
                            pairingCode = code,
                            accountUid = "guest",
                            accountLabel = "Guest iOS Companion"
                        )
                    },
                    onDisconnectIosSession = { sessionId ->
                        prefsStore.logOutDeviceSessions(setOf(sessionId), "")
                    },
                    onBack = { showPixgramIosPage = false }
                )
            }

            if (showPixgramSmartTvPage) {
                PixgramSmartTvScreen(
                    feedPosts = StarterShowcase.starterPosts,
                    shortsPosts = guestShorts,
                    tvAutoplayEnabled = tvAutoplayEnabled,
                    onSetTvAutoplayEnabled = prefsStore::setTvAutoplayEnabled,
                    linkedTvSessions = linkedTvSessions,
                    onPairSmartTv = { name, code ->
                        prefsStore.linkCompanionDevice(
                            platform = PixgramPlatformKind.SMART_TV,
                            deviceName = name,
                            pairingCode = code,
                            accountUid = "guest",
                            accountLabel = "Guest Smart TV"
                        )
                    },
                    onDisconnectTvSession = { sessionId ->
                        prefsStore.logOutDeviceSessions(setOf(sessionId), "")
                    },
                    onToggleLike = { showSignInDialog = true },
                    onToggleBookmark = { showSignInDialog = true },
                    onToggleWatchLater = { showSignInDialog = true },
                    onBack = { showPixgramSmartTvPage = false }
                )
            }

            val guestNoteTarget = selectedGuestNote
            if (guestNoteTarget != null) {
                NoteDetailSheet(
                    note = guestNoteTarget,
                    onOpenAuthorProfile = {
                        selectedGuestNote = null
                        activeProfileRoute = ProfileRouteTarget(
                            handle = guestNoteTarget.authorHandle,
                            displayName = guestNoteTarget.authorName,
                            avatarKey = guestNoteTarget.authorAvatarKey
                        )
                    },
                    onDismiss = { selectedGuestNote = null }
                )
            }

            if (showMar10Hub) {
                Mar10DayCelebrationSheet(
                    coinCount = mar10CoinCount,
                    onTapCoin = { prefsStore.incrementMar10Coins() },
                    isSignedIn = false,
                    onPostMar10Story = {
                        showMar10Hub = false
                        showSignInDialog = true
                    },
                    onCreateMar10Short = {
                        showMar10Hub = false
                        showSignInDialog = true
                    },
                    onApplyMar10Banner = {
                        showMar10Hub = false
                        showSignInDialog = true
                    },
                    onApplyMar10Wallpaper = {
                        prefsStore.setMessagesBackground("guest", StarterShowcase.ASSET_MAR10_WALLPAPER)
                        showMar10Hub = false
                        coroutineScope.launch {
                            guestSnackbarHostState.showSnackbar("MAR10 Night wallpaper applied to Messages!")
                        }
                    },
                    onOpenMar10Note = {
                        showMar10Hub = false
                        showSignInDialog = true
                    },
                    onDismiss = { showMar10Hub = false }
                )
            }
        }
    }
    }

    if (showSignInDialog) {
        SignInPromptDialog(
            onDismiss = { showSignInDialog = false },
            onAuthSuccess = {},
            onCreateAccount = { showSignUpPage = true },
            onOpenSignInPage = { showSignInPage = true },
            onOpenSupportHelp = {
                supportWebTitle = null
                supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                showSupportWebPage = true
            },
            onOpenAccountRecovery = { showAccountRecoveryPage = true },
            onAccountDisabled = { msg -> disabledAccountDialogMessage = msg }
        )
    }

    val activeDisabledMessage = disabledAccountDialogMessage
    if (activeDisabledMessage != null) {
        AccountDisabledDialog(
            errorMessage = activeDisabledMessage,
            onLearnMore = {
                disabledAccountDialogMessage = null
                showAccountRecoveryPage = true
            },
            onDismiss = { disabledAccountDialogMessage = null }
        )
    }

    val activeSessionExpiredMessage = sessionExpiredDialogMessage
    if (activeSessionExpiredMessage != null) {
        SessionExpiredDialog(
            message = activeSessionExpiredMessage,
            onConfirmOk = {
                sessionExpiredDialogMessage = null
                showSignInDialog = true
            },
            onDismiss = {
                sessionExpiredDialogMessage = null
            }
        )
    }

    if (showAppUpdateDialog && !showSignInDialog && activeDisabledMessage == null && activeSessionExpiredMessage == null) {
        AppUpdateAvailableDialog(
            versionName = AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION,
            onUpdate = {
                prefsStore.markAppUpdateRequested()
                showAppUpdateDialog = false
                val opened = launchAppUpdateInStore(context)
                coroutineScope.launch {
                    guestSnackbarHostState.showSnackbar(
                        context.getString(
                            if (opened) R.string.app_update_started_notice
                            else R.string.app_update_ready_notice,
                            AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION
                        )
                    )
                }
            },
            onUpdateLater = {
                prefsStore.snoozeAppUpdate()
                showAppUpdateDialog = false
            }
        )
    }
}

@Composable
private fun PixgramMainShell(
    prefsStore: AccountPreferencesStore,
    isIncognito: Boolean,
    rememberedAccounts: List<RememberedAccount>,
    currentUserId: String,
    displayName: String?,
    email: String?,
    avatarUrl: String?,
    startupSessionExpiredMessage: String? = null,
    onTriggerSessionExpired: (String) -> Unit = {},
    onConsumeStartupSessionExpiredMessage: () -> Unit = {},
    spotifyCallbackUri: Uri?,
    onConsumeSpotifyCallback: () -> Unit,
    sharedYouTubeText: String?,
    onConsumeSharedYouTube: () -> Unit,
    sharedSocialLink: SharedSocialLinkIntent?,
    onConsumeSharedSocial: () -> Unit,
    sharedMediaUri: Uri?,
    onConsumeSharedMedia: () -> Unit,
    sharedMediaUris: List<Uri>,
    onConsumeSharedMediaList: () -> Unit,
    selectedTab: PixgramTab,
    libraryResetNonce: Int = 0,
    onSelectTab: (PixgramTab) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val palette = PixgramTheme.palette

    val firestoreSetup = remember(context) {
        runCatching {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            val databaseId = appCtx.getString(R.string.firestore_database_id)
            require(databaseId.isNotBlank()) { "Missing firestore_database_id" }
            FirebaseFirestore.getInstance(databaseId)
        }
    }
    val resolvedDb = firestoreSetup.getOrNull()
    if (resolvedDb == null) {
        GuestMainShell(
            prefsStore = prefsStore,
            isIncognito = isIncognito,
            rememberedAccounts = rememberedAccounts,
            sharedYouTubeText = sharedYouTubeText,
            onConsumeSharedYouTube = onConsumeSharedYouTube,
            sharedSocialLink = sharedSocialLink,
            onConsumeSharedSocial = onConsumeSharedSocial,
            sharedMediaUri = sharedMediaUri,
            onConsumeSharedMedia = onConsumeSharedMedia,
            sharedMediaUris = sharedMediaUris,
            onConsumeSharedMediaList = onConsumeSharedMediaList,
            selectedTab = selectedTab,
            libraryResetNonce = libraryResetNonce,
            onSelectTab = onSelectTab
        )
        return
    }

    val viewModel: PixgramViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val authInstance = runCatching { Firebase.auth }.getOrElse { FirebaseAuth.getInstance() }
                PixgramViewModel(
                    repository = PixgramRepository(resolvedDb, authInstance),
                    prefsStore = prefsStore,
                    spotifyRepository = SpotifyRepository(app),
                    youtubeRepository = YouTubeRepository(app),
                    socialImportRepository = SocialImportRepository(app),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialAvatarUrl = avatarUrl
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val creatorFilter by viewModel.selectedCreatorFilter.collectAsStateWithLifecycle()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeComments.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val spotifySession by viewModel.spotifySession.collectAsStateWithLifecycle()
    val spotifyTracks by viewModel.spotifyTracks.collectAsStateWithLifecycle()
    val spotifyPlaylists by viewModel.spotifyPlaylists.collectAsStateWithLifecycle()
    val isSpotifyLoading by viewModel.isSpotifyLoading.collectAsStateWithLifecycle()
    val youtubeResults by viewModel.youtubeResults.collectAsStateWithLifecycle()
    val isYouTubeLoading by viewModel.isYouTubeLoading.collectAsStateWithLifecycle()
    val socialResolvedItem by viewModel.socialResolvedItem.collectAsStateWithLifecycle()
    val isSocialImportLoading by viewModel.isSocialImportLoading.collectAsStateWithLifecycle()
    val accountAppeals by prefsStore.accountAppeals.collectAsStateWithLifecycle()
    val suspensionRecord by prefsStore.suspensionRecord.collectAsStateWithLifecycle()
    val pushNotificationsEnabled by prefsStore.pushNotificationsEnabled.collectAsStateWithLifecycle()
    val notifyCreatorsEnabled by prefsStore.notifyCreatorsEnabled.collectAsStateWithLifecycle()
    val notifyInteractionsEnabled by prefsStore.notifyInteractionsEnabled.collectAsStateWithLifecycle()
    val notifyShortsEnabled by prefsStore.notifyShortsEnabled.collectAsStateWithLifecycle()
    val notificationPromptDismissed by prefsStore.notificationPromptDismissed.collectAsStateWithLifecycle()
    val liquidGlassNavEnabled by prefsStore.liquidGlassNavEnabled.collectAsStateWithLifecycle()
    val loginDeviceSessions by prefsStore.loginDeviceSessions.collectAsStateWithLifecycle()
    val webDesktopLayoutEnabled by prefsStore.webDesktopLayoutEnabled.collectAsStateWithLifecycle()
    val iosHandoffSyncEnabled by prefsStore.iosHandoffSyncEnabled.collectAsStateWithLifecycle()
    val tvAutoplayEnabled by prefsStore.tvAutoplayEnabled.collectAsStateWithLifecycle()
    val linkedWebSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.WEB }
    }
    val linkedIosSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.IOS }
    }
    val linkedTvSessions = remember(loginDeviceSessions) {
        loginDeviceSessions.filter { AccountPreferencesStore.detectDevicePlatformKind(it.platformLabel) == PixgramPlatformKind.SMART_TV }
    }
    val shortViewCounts by prefsStore.shortViewCounts.collectAsStateWithLifecycle()
    val signInDraft by prefsStore.signInDraft.collectAsStateWithLifecycle()
    val vmSessionExpiredMessage by viewModel.sessionExpiredMessage.collectAsStateWithLifecycle()
    val isRefreshingFeed by viewModel.isRefreshingFeed.collectAsStateWithLifecycle()
    val userPollVotes by viewModel.userPollVotes.collectAsStateWithLifecycle()
    val pollCountAdjustments by viewModel.localPollCountAdjustments.collectAsStateWithLifecycle()
    val storyQuestionAnswers by viewModel.storyQuestionAnswers.collectAsStateWithLifecycle()
    val mar10CoinCount by prefsStore.mar10CoinCount.collectAsStateWithLifecycle()

    var activeStoryId by remember { mutableStateOf<String?>(null) }
    var showAddNoteSheet by remember { mutableStateOf(false) }
    var addNoteInitialDraft by remember { mutableStateOf(NoteDraft()) }
    var isEditingExistingNote by remember { mutableStateOf(false) }
    var selectedNoteDetail by remember { mutableStateOf<NoteBubble?>(null) }
    var showMar10Hub by remember { mutableStateOf(false) }
    var composerMode by remember { mutableStateOf<ComposerMode?>(null) }
    var preloadedComposerImageKey by remember { mutableStateOf<String?>(null) }
    var preloadedComposerVideoUrl by remember { mutableStateOf<String?>(null) }
    var preloadedComposerExternalSource by remember { mutableStateOf<String?>(null) }
    var preloadedComposerExternalUrl by remember { mutableStateOf<String?>(null) }
    var preloadedComposerExternalVideoId by remember { mutableStateOf<String?>(null) }
    var preloadedComposerCaption by remember { mutableStateOf<String?>(null) }
    var preloadedComposerMediaItems by remember { mutableStateOf<List<PickedVisualMediaResult>>(emptyList()) }
    var preloadedStoryStickers by remember { mutableStateOf(StoryStickersDraft()) }
    var preloadedCreativeDraft by remember { mutableStateOf(ShortCreativeDraft()) }
    var libraryInitialSection by remember { mutableStateOf<LibrarySection?>(null) }
    var composerAudioTrack by remember { mutableStateOf<SelectedAudioTrack?>(null) }
    var showSearchPage by remember { mutableStateOf(false) }
    var showVoiceSearch by remember { mutableStateOf(false) }
    var showSettingsPage by remember { mutableStateOf(false) }
    var showLoginDevicesPage by remember { mutableStateOf(false) }
    var showPixgramWebPage by remember { mutableStateOf(false) }
    var showPixgramIosPage by remember { mutableStateOf(false) }
    var showPixgramSmartTvPage by remember { mutableStateOf(false) }
    var showMessagesPage by remember { mutableStateOf(false) }
    var showSupportWebPage by remember { mutableStateOf(false) }
    var supportWebUrl by remember { mutableStateOf(GOOGLE_ACCOUNT_YOUTUBE_HELP_URL) }
    var supportWebTitle by remember { mutableStateOf<String?>(null) }
    var showAccountRecoveryPage by remember { mutableStateOf(false) }
    var disabledAccountDialogMessage by remember { mutableStateOf<String?>(null) }
    var sessionExpiredDialogMessage by remember { mutableStateOf<String?>(null) }
    var showAppUpdateDialog by remember {
        mutableStateOf(prefsStore.shouldPromptAppUpdateOnStartup())
    }
    var showSignInPage by remember { mutableStateOf(false) }
    var showSignUpPage by remember { mutableStateOf(false) }
    var showEditProfilePage by remember { mutableStateOf(false) }
    var showAudioLibraryPage by remember { mutableStateOf(false) }
    var showShortsAnalyticsPage by remember { mutableStateOf(false) }
    var showYouTubeImportPage by remember { mutableStateOf(false) }
    var showSocialImportPage by remember { mutableStateOf(false) }
    var socialImportInitialPlatform by remember { mutableStateOf(SocialImportPlatform.INSTAGRAM) }
    var pendingSharedYouTubeUrl by remember { mutableStateOf("") }
    var pendingSharedSocialUrl by remember { mutableStateOf("") }
    var activeProfileRoute by remember { mutableStateOf<ProfileRouteTarget?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(startupSessionExpiredMessage) {
        val msg = startupSessionExpiredMessage
        if (!msg.isNullOrBlank()) {
            sessionExpiredDialogMessage = msg
            onConsumeStartupSessionExpiredMessage()
        }
    }

    LaunchedEffect(vmSessionExpiredMessage) {
        val msg = vmSessionExpiredMessage
        if (!msg.isNullOrBlank()) {
            viewModel.clearSessionExpiredMessage()
            onTriggerSessionExpired(msg)
        }
    }

    val resetComposerSeed = {
        preloadedComposerImageKey = null
        preloadedComposerVideoUrl = null
        preloadedComposerExternalSource = null
        preloadedComposerExternalUrl = null
        preloadedComposerExternalVideoId = null
        preloadedComposerCaption = null
        preloadedComposerMediaItems = emptyList()
        preloadedStoryStickers = StoryStickersDraft()
        preloadedCreativeDraft = ShortCreativeDraft()
        composerAudioTrack = null
    }

    LaunchedEffect(selectedTab) {
        viewModel.selectTab(selectedTab)
        if (selectedTab != PixgramTab.LIBRARY) {
            libraryInitialSection = null
        }
        if (selectedTab == PixgramTab.SHORTS && !isDeviceOnline(context)) {
            viewModel.refreshFeed(isDeviceOnline = false)
        }
    }

    LaunchedEffect(libraryResetNonce) {
        if (libraryResetNonce > 0) {
            libraryInitialSection = null
        }
    }

    LaunchedEffect(spotifyCallbackUri) {
        val uri = spotifyCallbackUri
        if (uri != null) {
            showAudioLibraryPage = true
            viewModel.handleSpotifyCallback(uri)
            onConsumeSpotifyCallback()
        }
    }

    LaunchedEffect(sharedYouTubeText) {
        val text = sharedYouTubeText
        if (!text.isNullOrBlank()) {
            pendingSharedYouTubeUrl = text
            showYouTubeImportPage = true
            viewModel.importYouTubeInput(text)
            onConsumeSharedYouTube()
        }
    }

    LaunchedEffect(sharedSocialLink) {
        val incoming = sharedSocialLink
        if (incoming != null) {
            socialImportInitialPlatform = incoming.platform
            pendingSharedSocialUrl = incoming.url
            showSocialImportPage = true
            viewModel.importSocialInput(incoming.url, incoming.platform)
            onConsumeSharedSocial()
        }
    }

    LaunchedEffect(sharedMediaUri) {
        val incomingUri = sharedMediaUri
        if (incomingUri != null) {
            val picked = withContext(Dispatchers.IO) {
                processPickedVisualMedia(context, incomingUri)
            }
            onConsumeSharedMedia()
            if (picked != null) {
                resetComposerSeed()
                preloadedComposerImageKey = picked.thumbnailKey
                if (picked.isVideo) {
                    preloadedComposerVideoUrl = picked.videoUriString
                    preloadedComposerExternalSource = PostItem.SOURCE_GALLERY
                    composerMode = ComposerMode.VIDEO_POST
                } else {
                    composerMode = ComposerMode.FEED_POST
                }
            }
        }
    }

    LaunchedEffect(sharedMediaUris) {
        val incomingUris = sharedMediaUris
        if (incomingUris.isNotEmpty()) {
            val pickedList = withContext(Dispatchers.IO) {
                processPickedMultipleVisualMedia(context, incomingUris, PostItem.MAX_CAROUSEL_ITEMS)
            }
            onConsumeSharedMediaList()
            if (pickedList.isNotEmpty()) {
                resetComposerSeed()
                preloadedComposerMediaItems = pickedList
                val first = pickedList.first()
                preloadedComposerImageKey = first.thumbnailKey
                if (first.isVideo) {
                    preloadedComposerVideoUrl = first.videoUriString
                    preloadedComposerExternalSource = PostItem.SOURCE_GALLERY
                }
                composerMode = if (pickedList.size == 1 && first.isVideo) {
                    ComposerMode.VIDEO_POST
                } else {
                    ComposerMode.FEED_POST
                }
            }
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val hasFullScreenOverlay = activeStoryId != null ||
        composerMode != null ||
        showSearchPage ||
        showVoiceSearch ||
        showSettingsPage ||
        showLoginDevicesPage ||
        showPixgramWebPage ||
        showPixgramIosPage ||
        showPixgramSmartTvPage ||
        showMessagesPage ||
        showSupportWebPage ||
        showAccountRecoveryPage ||
        showSignInPage ||
        showSignUpPage ||
        showEditProfilePage ||
        showAudioLibraryPage ||
        showShortsAnalyticsPage ||
        showYouTubeImportPage ||
        showSocialImportPage ||
        activeProfileRoute != null

    if (selectedTab != PixgramTab.HOME && !hasFullScreenOverlay) {
        BackHandler {
            onSelectTab(PixgramTab.HOME)
        }
    }

    val readyState = uiState as? FeedUiState.Ready

    LaunchedEffect(currentUserId, readyState != null) {
        if (readyState != null) {
            val pendingFollow = prefsStore.consumePendingFollowCreator()
            if (pendingFollow != null) {
                val alreadySubscribed = readyState.subscriptions.any {
                    it.creatorHandle.equals(pendingFollow.handle, ignoreCase = true)
                }
                if (!alreadySubscribed) {
                    viewModel.toggleSubscription(
                        creatorHandle = pendingFollow.handle,
                        creatorName = pendingFollow.displayName,
                        avatarKey = pendingFollow.avatarKey,
                        currentlySubscribed = false
                    )
                }
                activeProfileRoute = ProfileRouteTarget(
                    handle = pendingFollow.handle,
                    displayName = pendingFollow.displayName,
                    avatarKey = pendingFollow.avatarKey,
                    isOwnProfile = readyState.profile?.username.equals(pendingFollow.handle, ignoreCase = true)
                )
            }
        }
    }

    val sharePostIntent: (String, String) -> Unit = { handle, caption ->
        val shareText = if (caption.isNotBlank()) {
            "@$handle on Pixgram: $caption"
        } else {
            "Check out @$handle on Pixgram"
        }
        safeStartShareChooser(context = context, shareText = shareText, chooserTitle = "Share post")
    }

    val mainBottomOverlayPadding = if (liquidGlassNavEnabled && !hasFullScreenOverlay) 96.dp else 0.dp

    CompositionLocalProvider(LocalPixgramBottomBarPadding provides mainBottomOverlayPadding) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (liquidGlassNavEnabled && !hasFullScreenOverlay) 88.dp else 0.dp
                    )
                )
            },
            bottomBar = {
                if (!hasFullScreenOverlay && !liquidGlassNavEnabled) {
                    PixgramBottomBar(
                        selectedTab = selectedTab,
                        hasUnreadSubscriptions = readyState?.hasUnreadSubscriptions ?: false,
                        isLiquidGlass = false,
                        onSelectTab = onSelectTab
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
            when (val state = uiState) {
                is FeedUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.canvas),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = palette.ink)
                    }
                }

                is FeedUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.canvas)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Could not load Pixgram feed",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk,
                                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                            )
                            Button(onClick = { viewModel.refreshFeed(isDeviceOnline(context)) }) {
                                Text("Retry")
                            }
                        }
                    }
                }

                is FeedUiState.Ready -> {
                    val openCreatorRoute: (String, String, String) -> Unit = { handle, name, avatar ->
                        val isOwn = state.profile?.username.equals(handle, ignoreCase = true)
                        activeProfileRoute = ProfileRouteTarget(
                            handle = handle,
                            displayName = name,
                            avatarKey = avatar,
                            isOwnProfile = isOwn
                        )
                    }

                    val openOwnProfileRoute: () -> Unit = {
                        activeProfileRoute = ProfileRouteTarget(
                            handle = state.profile?.username ?: "creator",
                            displayName = state.profile?.displayName ?: (displayName ?: "Pixgram Creator"),
                            avatarKey = state.profile?.avatarKey ?: StarterShowcase.ASSET_COFFEE,
                            bio = state.profile?.bio ?: "",
                            bannerImageKey = state.profile?.bannerImageKey ?: "",
                            isOwnProfile = true
                        )
                    }

                    val launchStoryShareFromPost: (FeedPost) -> Unit = { post ->
                        resetComposerSeed()
                        preloadedComposerImageKey = post.imageKey
                        preloadedComposerVideoUrl = post.videoUrl.ifBlank { post.externalUrl }
                        preloadedComposerExternalSource = post.externalSource
                        preloadedComposerExternalUrl = post.externalUrl
                        preloadedComposerExternalVideoId = post.externalVideoId
                        preloadedComposerCaption = if (post.caption.isNotBlank()) {
                            "Via @${post.authorHandle}: ${post.caption}"
                        } else {
                            "Shared from @${post.authorHandle}"
                        }
                        composerMode = ComposerMode.STORY
                    }

                    val launchStoryShareFromSlide: (StorySlide) -> Unit = { slide ->
                        activeStoryId = null
                        activeProfileRoute = null
                        resetComposerSeed()
                        preloadedComposerImageKey = slide.imageKey
                        preloadedComposerVideoUrl = slide.videoUrl.ifBlank { slide.externalUrl }
                        preloadedComposerExternalSource = slide.externalSource
                        preloadedComposerExternalUrl = slide.externalUrl
                        preloadedComposerCaption = slide.caption
                        preloadedStoryStickers = StoryStickersDraft(
                            musicTitle = slide.musicTitle,
                            musicArtist = slide.musicArtist,
                            musicSource = slide.musicSource,
                            musicExternalUrl = slide.musicExternalUrl,
                            musicPreviewUrl = slide.musicPreviewUrl,
                            musicArtworkKey = slide.musicArtworkKey,
                            pollQuestion = slide.pollQuestion,
                            pollOptionA = slide.pollOptionA,
                            pollOptionB = slide.pollOptionB,
                            questionPrompt = slide.questionPrompt,
                            gifStickerKey = slide.gifStickerKey,
                            gifStickerLabel = slide.gifStickerLabel,
                            linkUrl = slide.linkUrl,
                            linkLabel = slide.linkLabel,
                            locationSticker = slide.locationSticker,
                            mentionSticker = slide.mentionSticker,
                            moodSticker = slide.moodSticker
                        )
                        composerMode = ComposerMode.STORY
                    }

                    when (selectedTab) {
                        PixgramTab.HOME -> HomeFeedScreen(
                            currentUserId = currentUserId,
                            profile = state.profile,
                            posts = state.feedPosts,
                            stories = state.stories,
                            searchQuery = "",
                            isIncognito = isIncognito,
                            hasUnreadActivity = state.hasUnreadSubscriptions,
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            notificationPromptDismissed = notificationPromptDismissed,
                            onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                            onDismissNotificationPrompt = prefsStore::dismissNotificationPrompt,
                            onOpenSearch = { showSearchPage = true },
                            onOpenSettings = { showSettingsPage = true },
                            onOpenCreatePost = {
                                resetComposerSeed()
                                composerMode = ComposerMode.FEED_POST
                            },
                            onOpenCreateStory = {
                                resetComposerSeed()
                                composerMode = ComposerMode.STORY
                            },
                            onOpenActivityTab = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                            onStoryClick = { story -> activeStoryId = story.id },
                            onDoubleTapLike = { post -> viewModel.toggleLike(post, forceLikeOnly = true) },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onShareToStory = launchStoryShareFromPost,
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) },
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onToggleSubscribe = { post ->
                                viewModel.toggleSubscription(
                                    creatorHandle = post.authorHandle,
                                    creatorName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    currentlySubscribed = post.isSubscribed
                                )
                                if (!post.isSubscribed && pushNotificationsEnabled && notifyCreatorsEnabled) {
                                    PixgramNotificationManager.postNotification(
                                        context = context,
                                        channelId = PixgramNotificationManager.CHANNEL_CREATORS,
                                        title = "Subscribed to @${post.authorHandle}",
                                        body = "Push alerts enabled for new posts from ${post.authorName}."
                                    )
                                }
                            },
                            onRecordWatchHistory = viewModel::recordWatchHistory,
                            onCreatorClick = { post ->
                                openCreatorRoute(post.authorHandle, post.authorName, post.authorAvatarKey)
                            },
                            onDeletePost = viewModel::deletePost,
                            isRefreshing = isRefreshingFeed,
                            feedErrorMessage = state.feedErrorMessage,
                            onRefreshFeed = { viewModel.refreshFeed(isDeviceOnline(context)) },
                            onRetryFeed = { viewModel.refreshFeed(isDeviceOnline(context)) },
                            onDismissFeedError = viewModel::dismissFeedError,
                            onRequestSignIn = { showSignInPage = true },
                            notes = state.notes,
                            ownNote = state.ownNote,
                            onAddOrEditNote = {
                                addNoteInitialDraft = state.ownNote?.toDraft() ?: NoteDraft()
                                isEditingExistingNote = state.ownNote != null
                                showAddNoteSheet = true
                            },
                            onNoteClick = { note -> selectedNoteDetail = note },
                            mar10Coins = mar10CoinCount,
                            onTapMar10Coin = { prefsStore.incrementMar10Coins() },
                            onOpenMar10Hub = { showMar10Hub = true },
                            onOpenSmartTv = { showPixgramSmartTvPage = true }
                        )

                        PixgramTab.SHORTS -> ShortsScreen(
                            currentUserId = currentUserId,
                            shorts = state.shortsPosts,
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onShareToStory = launchStoryShareFromPost,
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onRecordWatchHistory = viewModel::recordWatchHistory,
                            onToggleSubscribe = { post ->
                                viewModel.toggleSubscription(
                                    creatorHandle = post.authorHandle,
                                    creatorName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    currentlySubscribed = post.isSubscribed
                                )
                            },
                            onCreatorClick = { post ->
                                openCreatorRoute(post.authorHandle, post.authorName, post.authorAvatarKey)
                            },
                            onOpenCreatorByHandle = { handle, avatar ->
                                openCreatorRoute(handle, handle, avatar)
                            },
                            onUseSound = { selectedTrack ->
                                resetComposerSeed()
                                composerAudioTrack = selectedTrack
                                composerMode = ComposerMode.SHORT_REEL
                            },
                            onRemixShort = { sourceShort ->
                                resetComposerSeed()
                                preloadedComposerImageKey = sourceShort.imageKey
                                preloadedComposerVideoUrl = sourceShort.videoUrl
                                preloadedComposerExternalSource = sourceShort.externalSource
                                preloadedComposerExternalUrl = sourceShort.externalUrl
                                preloadedComposerExternalVideoId = sourceShort.externalVideoId
                                preloadedComposerCaption = if (sourceShort.caption.isNotBlank()) {
                                    "Remix @${sourceShort.authorHandle}: ${sourceShort.caption}".take(240)
                                } else {
                                    "Remix @${sourceShort.authorHandle}"
                                }
                                composerAudioTrack = SelectedAudioTrack(
                                    title = StarterShowcase.resolveSoundTitle(sourceShort),
                                    authorHandle = StarterShowcase.resolveSoundAuthor(sourceShort),
                                    source = StarterShowcase.resolveSoundSource(sourceShort),
                                    externalUrl = sourceShort.soundExternalUrl,
                                    previewUrl = sourceShort.soundPreviewUrl,
                                    artworkUrl = StarterShowcase.resolveSoundArtwork(sourceShort)
                                )
                                preloadedCreativeDraft = ShortCreativeDraft(
                                    filterPreset = sourceShort.filterPreset.ifBlank { "ORIGINAL" },
                                    effectPreset = sourceShort.effectPreset.ifBlank { "NONE" },
                                    overlaySticker = sourceShort.overlaySticker,
                                    remixSourcePostId = sourceShort.id,
                                    remixAuthorHandle = sourceShort.authorHandle
                                )
                                composerMode = ComposerMode.SHORT_REEL
                            },
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) },
                            onOpenAnalytics = { showShortsAnalyticsPage = true },
                            onOpenAudioLibrary = { showAudioLibraryPage = true },
                            onOpenYouTubeImport = { showYouTubeImportPage = true },
                            onOpenSocialImport = {
                                socialImportInitialPlatform = SocialImportPlatform.INSTAGRAM
                                showSocialImportPage = true
                            },
                            onOpenSmartTv = { showPixgramSmartTvPage = true },
                            onCreateShort = {
                                resetComposerSeed()
                                composerMode = ComposerMode.SHORT_REEL
                            },
                            onRequestSignIn = { showSignInPage = true },
                            feedErrorMessage = state.feedErrorMessage,
                            shortsErrorReason = state.shortsErrorReason,
                            isRefreshing = isRefreshingFeed,
                            onRetryFeed = { viewModel.refreshFeed(isDeviceOnline(context)) },
                            onDismissFeedError = viewModel::dismissFeedError
                        )

                        PixgramTab.SUBSCRIPTIONS -> SubscriptionsScreen(
                            currentUserId = currentUserId,
                            subscriptions = state.subscriptions,
                            allPosts = state.feedPosts,
                            selectedCreatorFilter = creatorFilter,
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                            onSelectCreatorFilter = viewModel::selectCreatorFilter,
                            onToggleSubscribeCreator = { creator, isFollowing ->
                                viewModel.toggleSubscription(
                                    creatorHandle = creator.handle,
                                    creatorName = creator.displayName,
                                    avatarKey = creator.avatarKey,
                                    currentlySubscribed = isFollowing
                                )
                                if (!isFollowing && pushNotificationsEnabled && notifyCreatorsEnabled) {
                                    PixgramNotificationManager.postNotification(
                                        context = context,
                                        channelId = PixgramNotificationManager.CHANNEL_CREATORS,
                                        title = "Subscribed to @${creator.handle}",
                                        body = "Push alerts enabled for new posts from ${creator.displayName}."
                                    )
                                }
                            },
                            onDoubleTapLike = { post -> viewModel.toggleLike(post, forceLikeOnly = true) },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onShareToStory = launchStoryShareFromPost,
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onToggleSubscribePost = { post ->
                                viewModel.toggleSubscription(
                                    creatorHandle = post.authorHandle,
                                    creatorName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    currentlySubscribed = post.isSubscribed
                                )
                            },
                            onCreatorClick = openCreatorRoute,
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) }
                        )

                        PixgramTab.NOTIFICATIONS -> NotificationsOverlayScreen(
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            notifyCreatorsEnabled = notifyCreatorsEnabled,
                            notifyInteractionsEnabled = notifyInteractionsEnabled,
                            notifyShortsEnabled = notifyShortsEnabled,
                            subscriptions = state.subscriptions,
                            recentPosts = state.feedPosts,
                            onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                            onSetNotifyCreatorsEnabled = prefsStore::setNotifyCreatorsEnabled,
                            onSetNotifyInteractionsEnabled = prefsStore::setNotifyInteractionsEnabled,
                            onSetNotifyShortsEnabled = prefsStore::setNotifyShortsEnabled,
                            onOpenSubscriptions = { onSelectTab(PixgramTab.SUBSCRIPTIONS) },
                            onStatusMessage = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onDismiss = { onSelectTab(PixgramTab.HOME) },
                            isTopLevelTab = true
                        )

                        PixgramTab.LIBRARY -> LibraryScreen(
                            currentUserId = currentUserId,
                            profile = state.profile,
                            userPosts = state.userPosts,
                            bookmarks = state.bookmarks,
                            watchLater = state.watchLater,
                            downloads = state.downloads,
                            watchHistory = state.watchHistory,
                            allPosts = state.feedPosts,
                            likedPostIds = state.likedPostIds,
                            subscriptionsCount = state.subscriptions.size,
                            importedSoundsCount = state.importedSounds.size,
                            importedVideos = state.importedVideos,
                            isIncognito = isIncognito,
                            isPrivateAccount = state.isPrivateAccount,
                            onCreatePost = {
                                resetComposerSeed()
                                composerMode = ComposerMode.FEED_POST
                            },
                            onImportGooglePhoto = { encodedPhoto ->
                                resetComposerSeed()
                                preloadedComposerImageKey = encodedPhoto
                                composerMode = ComposerMode.FEED_POST
                            },
                            onPickVisualMedia = { picked ->
                                resetComposerSeed()
                                preloadedComposerImageKey = picked.thumbnailKey
                                if (picked.isVideo) {
                                    preloadedComposerVideoUrl = picked.videoUriString
                                    preloadedComposerExternalSource = PostItem.SOURCE_GALLERY
                                    composerMode = ComposerMode.VIDEO_POST
                                } else {
                                    composerMode = ComposerMode.FEED_POST
                                }
                            },
                            onOpenAudioLibrary = { showAudioLibraryPage = true },
                            onOpenShortsAnalytics = { showShortsAnalyticsPage = true },
                            onOpenYouTubeImport = { showYouTubeImportPage = true },
                            onOpenSocialImport = { platform ->
                                socialImportInitialPlatform = platform
                                showSocialImportPage = true
                            },
                            onOpenSearch = { showSearchPage = true },
                            onOpenSettings = { showSettingsPage = true },
                            onOpenProfilePage = openOwnProfileRoute,
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            onOpenNotifications = { onSelectTab(PixgramTab.NOTIFICATIONS) },
                            onOpenMessages = { showMessagesPage = true },
                            onClearWatchHistory = viewModel::clearWatchHistory,
                            onDoubleTapLike = { post -> viewModel.toggleLike(post, forceLikeOnly = true) },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onShareToStory = launchStoryShareFromPost,
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) },
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onToggleSubscribe = { post ->
                                viewModel.toggleSubscription(
                                    creatorHandle = post.authorHandle,
                                    creatorName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    currentlySubscribed = post.isSubscribed
                                )
                            },
                            onRecordWatchHistory = viewModel::recordWatchHistory,
                            onDeletePost = viewModel::deletePost,
                            userOwnStories = state.userStories,
                            storyHighlights = state.storyHighlights,
                            onOpenCreateStory = {
                                resetComposerSeed()
                                composerMode = ComposerMode.STORY
                            },
                            onSaveHighlight = { highlightId, title, coverImageKey, slide, onDone ->
                                viewModel.saveStoryToHighlight(
                                    highlightId = highlightId,
                                    title = title,
                                    coverImageKey = coverImageKey,
                                    slide = slide,
                                    onComplete = onDone
                                )
                            },
                            onSaveHighlightSlides = { highlightId, title, coverImageKey, slides, onDone ->
                                viewModel.saveStoriesToHighlight(
                                    highlightId = highlightId,
                                    title = title,
                                    coverImageKey = coverImageKey,
                                    slides = slides,
                                    onComplete = onDone
                                )
                            },
                            onShareSlideToStory = launchStoryShareFromSlide,
                            onRepostStorySlide = { slide, author, note ->
                                viewModel.repostStorySlide(slide, author, note)
                            },
                            pollVotesByStoryId = userPollVotes,
                            pollCountAdjustments = pollCountAdjustments,
                            onVotePoll = viewModel::voteOnStoryPoll,
                            questionAnswersByStoryId = storyQuestionAnswers,
                            onSubmitQuestionAnswer = viewModel::submitStoryQuestionAnswer,
                            onLoadStoryDetails = viewModel::loadStoryDetails,
                            initialSection = libraryInitialSection,
                            isSignedIn = true,
                            navResetKey = libraryResetNonce
                        )
                    }

                    if (showSearchPage) {
                        val ownSearchProfile = state.profile?.let { prof ->
                            listOf(
                                SearchProfileItem(
                                    handle = prof.username,
                                    displayName = prof.displayName,
                                    avatarKey = prof.avatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                                    tagline = prof.bio,
                                    postCount = state.userPosts.size
                                )
                            )
                        } ?: emptyList()
                        SearchScreen(
                            currentUserId = currentUserId,
                            initialQuery = searchQuery,
                            isIncognito = isIncognito,
                            allPosts = state.feedPosts,
                            searchHistory = state.searchHistory,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSubmitSearch = viewModel::submitSearch,
                            onDeleteHistoryEntry = viewModel::deleteSearchHistory,
                            onClearAllHistory = viewModel::clearSearchHistory,
                            onOpenVoiceSearch = { showVoiceSearch = true },
                            onDoubleTapLike = { post -> viewModel.toggleLike(post, forceLikeOnly = true) },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onShareToStory = launchStoryShareFromPost,
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onToggleSubscribe = { post ->
                                viewModel.toggleSubscription(
                                    creatorHandle = post.authorHandle,
                                    creatorName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    currentlySubscribed = post.isSubscribed
                                )
                            },
                            onRecordWatchHistory = viewModel::recordWatchHistory,
                            onCreatorClick = openCreatorRoute,
                            onDeletePost = viewModel::deletePost,
                            onBack = { showSearchPage = false },
                            extraProfiles = ownSearchProfile,
                            onOpenYouTubeLink = { link ->
                                showSearchPage = false
                                pendingSharedYouTubeUrl = link
                                showYouTubeImportPage = true
                                viewModel.importYouTubeInput(link)
                            },
                            onOpenSocialLink = { link, platform ->
                                showSearchPage = false
                                socialImportInitialPlatform = platform
                                pendingSharedSocialUrl = link
                                showSocialImportPage = true
                                viewModel.importSocialInput(link, platform)
                            },
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) }
                        )
                    }

                    if (showVoiceSearch) {
                        VoiceSearchScreen(
                            onResult = { spoken ->
                                viewModel.submitSearch(spoken)
                                showVoiceSearch = false
                                showSearchPage = true
                            },
                            onDismiss = { showVoiceSearch = false }
                        )
                    }

                    if (showSettingsPage) {
                        SettingsAndAccountsScreen(
                            isSignedIn = true,
                            currentUserId = currentUserId,
                            profile = state.profile,
                            rememberedAccounts = rememberedAccounts,
                            isIncognito = isIncognito,
                            isPrivateAccount = state.isPrivateAccount,
                            pushNotificationsEnabled = pushNotificationsEnabled,
                            selectedTab = selectedTab,
                            hasUnreadSubscriptions = state.hasUnreadSubscriptions,
                            onSelectTab = onSelectTab,
                            isLiquidGlassNav = liquidGlassNavEnabled,
                            onSetLiquidGlassNav = prefsStore::setLiquidGlassNavEnabled,
                            onToggleIncognito = prefsStore::setIncognitoEnabled,
                            onSetPrivateAccount = viewModel::setAccountPrivacy,
                            onSetPushNotificationsEnabled = prefsStore::setPushNotificationsEnabled,
                            onOpenNotificationsCenter = {
                                showSettingsPage = false
                                onSelectTab(PixgramTab.NOTIFICATIONS)
                            },
                            onOpenSignInPage = {
                                showSettingsPage = false
                                showSignInPage = true
                            },
                            onOpenCreateAccount = {
                                showSettingsPage = false
                                showSignUpPage = true
                            },
                            onOpenProfilePage = {
                                showSettingsPage = false
                                openOwnProfileRoute()
                            },
                            onOpenStoriesArchive = {
                                showSettingsPage = false
                                libraryInitialSection = LibrarySection.STORIES_ARCHIVE
                                onSelectTab(PixgramTab.LIBRARY)
                            },
                            onAddChildAccount = { name, handle ->
                                prefsStore.addChildAccountProfile(name, handle)
                            },
                            onOpenEditProfile = {
                                showSettingsPage = false
                                showEditProfilePage = true
                            },
                            onOpenAudioLibrary = {
                                showSettingsPage = false
                                showAudioLibraryPage = true
                            },
                            onOpenYouTubeImport = {
                                showSettingsPage = false
                                showYouTubeImportPage = true
                            },
                            onOpenSocialImport = { platform ->
                                showSettingsPage = false
                                socialImportInitialPlatform = platform
                                showSocialImportPage = true
                            },
                            onOpenSupportHelp = {
                                showSettingsPage = false
                                supportWebTitle = null
                                supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                                showSupportWebPage = true
                            },
                            onOpenChangePasswordPage = {
                                showSettingsPage = false
                                supportWebTitle = context.getString(R.string.settings_change_password_title)
                                supportWebUrl = GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL
                                showSupportWebPage = true
                            },
                            onOpenAccountRecovery = {
                                showSettingsPage = false
                                showAccountRecoveryPage = true
                            },
                            onOpenLoginDevices = {
                                showSettingsPage = false
                                showLoginDevicesPage = true
                            },
                            loginDevicesCount = loginDeviceSessions.size.coerceAtLeast(1),
                            onOpenPixgramWeb = {
                                showSettingsPage = false
                                showPixgramWebPage = true
                            },
                            onOpenPixgramIos = {
                                showSettingsPage = false
                                showPixgramIosPage = true
                            },
                            onOpenPixgramSmartTv = {
                                showSettingsPage = false
                                showPixgramSmartTvPage = true
                            },
                            linkedWebCount = linkedWebSessions.size,
                            linkedIosCount = linkedIosSessions.size,
                            linkedTvCount = linkedTvSessions.size,
                            onCheckAppUpdates = {
                                showSettingsPage = false
                                showAppUpdateDialog = true
                            },
                            onAccountDisabled = { msg ->
                                showSettingsPage = false
                                disabledAccountDialogMessage = msg
                            },
                            onClearSearchHistory = viewModel::clearSearchHistory,
                            onClearWatchHistory = viewModel::clearWatchHistory,
                            onSignOut = {
                                prefsStore.clearActiveSignedInSession(manualSignOut = true)
                                AuthManager.signOut(credentialManager, coroutineScope)
                            },
                            onDismiss = { showSettingsPage = false }
                        )
                    }

                    if (showLoginDevicesPage) {
                        val currentAccountLabel = email?.takeIf { it.isNotBlank() }
                            ?: state.profile?.username?.let { "/u/$it" }
                            ?: displayName
                            ?: "Pixgram Account"
                        LoginDevicesScreen(
                            deviceSessions = loginDeviceSessions,
                            isSignedIn = true,
                            currentUserLabel = currentAccountLabel,
                            onLogOutSelectedDevices = { ids ->
                                val result = prefsStore.logOutDeviceSessions(ids, currentUserId)
                                if (result.currentDeviceLoggedOut) {
                                    showLoginDevicesPage = false
                                    onTriggerSessionExpired(AuthManager.SESSION_EXPIRED_MESSAGE)
                                } else if (result.loggedOutCount > 0) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Logged out of ${result.loggedOutCount} device(s)")
                                    }
                                }
                            },
                            onLogOutCurrentDevice = {
                                prefsStore.clearActiveSignedInSession(manualSignOut = true)
                                showLoginDevicesPage = false
                                AuthManager.signOut(credentialManager, coroutineScope)
                            },
                            onOpenWebPlatform = {
                                showLoginDevicesPage = false
                                showPixgramWebPage = true
                            },
                            onOpenIosPlatform = {
                                showLoginDevicesPage = false
                                showPixgramIosPage = true
                            },
                            onOpenSmartTvPlatform = {
                                showLoginDevicesPage = false
                                showPixgramSmartTvPage = true
                            },
                            onBack = {
                                showLoginDevicesPage = false
                                showSettingsPage = true
                            }
                        )
                    }

                    if (showSignInPage) {
                        SignInFlowScreen(
                            isSignedIn = true,
                            initialEmail = state.profile?.email ?: (email ?: ""),
                            initialUsername = state.profile?.username ?: "",
                            initialName = state.profile?.displayName ?: (displayName ?: ""),
                            savedDraft = signInDraft,
                            onSaveDraft = prefsStore::saveSignInDraft,
                            onClearDraft = prefsStore::clearSignInDraft,
                            onGuestCredentialsReady = {},
                            onSignedInProfileUpdate = { newEmail, newHandle, onDone ->
                                val resolvedName = state.profile?.displayName?.ifBlank { newHandle }
                                    ?: (displayName?.ifBlank { newHandle } ?: newHandle)
                                val resolvedBio = state.profile?.bio ?: "Visual storyteller on Pixgram"
                                viewModel.updateProfile(
                                    username = newHandle,
                                    displayName = resolvedName,
                                    bio = resolvedBio,
                                    email = newEmail
                                ) { ok ->
                                    if (ok) {
                                        prefsStore.upsertRememberedAccount(
                                            uid = currentUserId,
                                            displayName = resolvedName,
                                            email = newEmail,
                                            avatarUrl = state.profile?.avatarKey ?: avatarUrl,
                                            username = newHandle
                                        )
                                    }
                                    onDone(ok)
                                }
                            },
                            onGoogleAuthSuccess = { showSignInPage = false },
                            onOpenCreateAccount = {
                                showSignInPage = false
                                showSignUpPage = true
                            },
                            onOpenSupportHelp = {
                                showSignInPage = false
                                supportWebTitle = null
                                supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                                showSupportWebPage = true
                            },
                            onOpenAccountRecovery = {
                                showSignInPage = false
                                showAccountRecoveryPage = true
                            },
                            onAccountDisabled = { msg ->
                                showSignInPage = false
                                disabledAccountDialogMessage = msg
                            },
                            onDismiss = { showSignInPage = false }
                        )
                    }

                    if (showSignUpPage) {
                        SignUpFlowScreen(
                            isSignedIn = true,
                            initialEmail = state.profile?.email ?: (email ?: ""),
                            initialName = state.profile?.displayName ?: (displayName ?: ""),
                            onGuestSignUpComplete = {},
                            onSignedInSignUpComplete = { draft, onDone ->
                                viewModel.applySignUpProfile(
                                    fullName = draft.fullName,
                                    username = draft.username,
                                    dateOfBirth = draft.dateOfBirth,
                                    email = draft.email
                                ) { ok ->
                                    if (ok) {
                                        prefsStore.upsertRememberedAccount(
                                            uid = currentUserId,
                                            displayName = draft.fullName,
                                            email = draft.email,
                                            avatarUrl = state.profile?.avatarKey ?: avatarUrl,
                                            username = draft.username
                                        )
                                    }
                                    onDone(ok)
                                }
                            },
                            onGoogleAuthSuccess = { showSignUpPage = false },
                            onOpenSupportHelp = {
                                showSignUpPage = false
                                supportWebTitle = null
                                supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                                showSupportWebPage = true
                            },
                            onOpenAccountRecovery = {
                                showSignUpPage = false
                                showAccountRecoveryPage = true
                            },
                            onAccountDisabled = { msg ->
                                showSignUpPage = false
                                disabledAccountDialogMessage = msg
                            },
                            onDismiss = { showSignUpPage = false }
                        )
                    }

                    val targetRoute = activeProfileRoute
                    if (targetRoute != null) {
                        val isFollowingTarget = state.subscriptions.any {
                            it.creatorHandle.equals(targetRoute.handle, ignoreCase = true)
                        }
                        UserProfileScreen(
                            target = targetRoute,
                            currentUserId = currentUserId,
                            ownProfile = state.profile,
                            allPosts = state.feedPosts,
                            isSubscribed = isFollowingTarget,
                            isIncognito = isIncognito,
                            isPrivateAccount = state.isPrivateAccount,
                            onToggleSubscribe = {
                                viewModel.toggleSubscription(
                                    creatorHandle = targetRoute.handle,
                                    creatorName = targetRoute.displayName,
                                    avatarKey = targetRoute.avatarKey,
                                    currentlySubscribed = isFollowingTarget
                                )
                            },
                            onOpenEditProfile = if (targetRoute.isOwnProfile) {
                                { showEditProfilePage = true }
                            } else {
                                null
                            },
                            onOpenSettings = {
                                activeProfileRoute = null
                                showSettingsPage = true
                            },
                            onDoubleTapLike = { post -> viewModel.toggleLike(post, forceLikeOnly = true) },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onOpenComments = { post -> viewModel.openComments(post.id) },
                            onSharePost = { post -> sharePostIntent(post.authorHandle, post.caption) },
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onToggleDownload = { post -> viewModel.toggleDownloadOffline(post) },
                            onRecordWatchHistory = viewModel::recordWatchHistory,
                            onDeletePost = viewModel::deletePost,
                            onBack = { activeProfileRoute = null },
                            allStories = state.stories,
                            userOwnStories = state.userStories,
                            storyHighlights = state.storyHighlights,
                            onOpenCreateStory = if (targetRoute.isOwnProfile) {
                                {
                                    resetComposerSeed()
                                    composerMode = ComposerMode.STORY
                                }
                            } else {
                                null
                            },
                            onStoryViewed = viewModel::markStoryViewed,
                            onSaveHighlight = { highlightId, title, coverImageKey, slide, onDone ->
                                viewModel.saveStoryToHighlight(
                                    highlightId = highlightId,
                                    title = title,
                                    coverImageKey = coverImageKey,
                                    slide = slide,
                                    onComplete = onDone
                                )
                            },
                            onSaveHighlightSlides = { highlightId, title, coverImageKey, slides, onDone ->
                                viewModel.saveStoriesToHighlight(
                                    highlightId = highlightId,
                                    title = title,
                                    coverImageKey = coverImageKey,
                                    slides = slides,
                                    onComplete = onDone
                                )
                            },
                            onUpdateHighlightCover = { highlightId, newCoverImageKey, newTitle, onDone ->
                                viewModel.updateHighlightCover(
                                    highlightId = highlightId,
                                    newCoverImageKey = newCoverImageKey,
                                    newTitle = newTitle,
                                    onComplete = onDone
                                )
                            },
                            onDeleteHighlight = { highlightId, onDone ->
                                viewModel.deleteHighlight(
                                    highlightId = highlightId,
                                    onComplete = onDone
                                )
                            },
                            onShareToStory = launchStoryShareFromPost,
                            onShareSlideToStory = launchStoryShareFromSlide,
                            pollVotesByStoryId = userPollVotes,
                            pollCountAdjustments = pollCountAdjustments,
                            onVotePoll = viewModel::voteOnStoryPoll,
                            questionAnswersByStoryId = storyQuestionAnswers,
                            onSubmitQuestionAnswer = viewModel::submitStoryQuestionAnswer,
                            onLoadStoryDetails = viewModel::loadStoryDetails,
                            onRepostPost = { post, note -> viewModel.repostPost(post, note) },
                            onRepostStorySlide = { slide, author, note ->
                                viewModel.repostStorySlide(slide, author, note)
                            }
                        )
                    }

                    if (showEditProfilePage) {
                        EditProfileScreen(
                            profile = state.profile,
                            userPosts = state.userPosts,
                            isIncognito = isIncognito,
                            importedSounds = state.importedSounds,
                            spotifyTracks = spotifyTracks,
                            onSearchSpotify = viewModel::searchSpotifyTracks,
                            onOpenAudioLibrary = {
                                showEditProfilePage = false
                                showAudioLibraryPage = true
                            },
                            onSaveProfile = { username, display, bio, avatarKey, avatarCaption, bannerImageKey, profileLinks, profileMusic, onDone ->
                                viewModel.updateProfile(
                                    username = username,
                                    displayName = display,
                                    bio = bio,
                                    avatarKey = avatarKey,
                                    avatarCaption = avatarCaption,
                                    bannerImageKey = bannerImageKey,
                                    clearBannerImage = bannerImageKey.isNullOrBlank(),
                                    profileLinks = profileLinks,
                                    profileMusicTitle = profileMusic.title,
                                    profileMusicArtist = profileMusic.artist,
                                    profileMusicSource = profileMusic.source,
                                    profileMusicExternalUrl = profileMusic.externalUrl,
                                    profileMusicPreviewUrl = profileMusic.previewUrl,
                                    profileMusicArtworkKey = profileMusic.artworkKey,
                                    clearProfileMusic = !profileMusic.hasMusic,
                                    onComplete = onDone
                                )
                            },
                            onUpdatePostCaption = viewModel::updatePostCaption,
                            onDismiss = { showEditProfilePage = false }
                        )
                    }

                    if (showAudioLibraryPage) {
                        AudioLibraryScreen(
                            importedSounds = state.importedSounds,
                            spotifySession = spotifySession,
                            spotifyTracks = spotifyTracks,
                            spotifyPlaylists = spotifyPlaylists,
                            isSpotifyLoading = isSpotifyLoading,
                            isSignedIn = true,
                            onConnectSpotify = {
                                viewModel.startSpotifyOAuthIntent().onSuccess { oauthIntent ->
                                    runCatching { context.startActivity(oauthIntent) }
                                }
                            },
                            onDisconnectSpotify = viewModel::disconnectSpotify,
                            onLoadSpotifySaved = viewModel::loadSpotifySavedTracks,
                            onLoadSpotifyPlaylist = viewModel::loadSpotifyPlaylistTracks,
                            onSearchSpotify = viewModel::searchSpotifyTracks,
                            onImportSpotifyLink = { url -> viewModel.importSpotifyLink(url) },
                            onSaveSpotifyTrack = { track -> viewModel.saveSpotifyTrackToLibrary(track) },
                            onImportLocalAudio = { title, uri -> viewModel.saveLocalAudioToLibrary(title, uri) },
                            onDeleteImportedSound = viewModel::deleteImportedSound,
                            onUseAudio = { selectedTrack ->
                                showAudioLibraryPage = false
                                resetComposerSeed()
                                composerAudioTrack = selectedTrack
                                composerMode = ComposerMode.SHORT_REEL
                            },
                            onDismiss = { showAudioLibraryPage = false }
                        )
                    }

                    if (showYouTubeImportPage) {
                        YouTubeImportScreen(
                            importedVideos = state.importedVideos,
                            youtubeResults = youtubeResults,
                            isLoading = isYouTubeLoading,
                            isSearchConfigured = viewModel.isYouTubeSearchConfigured,
                            isSignedIn = true,
                            initialSharedUrl = pendingSharedYouTubeUrl,
                            onOpenYouTubeApp = viewModel::openYouTubeApp,
                            onImportYouTubeLink = { link -> viewModel.importYouTubeInput(link) },
                            onSearchYouTube = viewModel::searchYouTube,
                            onSaveYouTubeVideo = { item -> viewModel.saveYouTubeVideoToLibrary(item) },
                            onDeleteImportedVideo = viewModel::deleteImportedVideo,
                            onShareToPixgram = { selected ->
                                showYouTubeImportPage = false
                                pendingSharedYouTubeUrl = ""
                                resetComposerSeed()
                                preloadedComposerImageKey = selected.thumbnailUrl
                                preloadedComposerVideoUrl = selected.watchUrl
                                preloadedComposerExternalSource = PostItem.SOURCE_YOUTUBE
                                preloadedComposerExternalUrl = selected.watchUrl
                                preloadedComposerExternalVideoId = selected.videoId
                                preloadedComposerCaption = "${selected.title} — ${selected.channelName}"
                                composerMode = if (selected.isShort) {
                                    ComposerMode.SHORT_REEL
                                } else {
                                    ComposerMode.VIDEO_POST
                                }
                            },
                            onDismiss = {
                                showYouTubeImportPage = false
                                pendingSharedYouTubeUrl = ""
                            }
                        )
                    }

                    if (showSocialImportPage) {
                        SocialImportScreen(
                            initialPlatform = socialImportInitialPlatform,
                            importedItems = state.importedVideos,
                            resolvedPreview = socialResolvedItem,
                            isLoading = isSocialImportLoading,
                            isSignedIn = true,
                            initialSharedUrl = pendingSharedSocialUrl,
                            onOpenPlatformApp = viewModel::openSocialApp,
                            onImportLink = viewModel::importSocialInput,
                            onDeleteImportedItem = viewModel::deleteImportedVideo,
                            onShareToPixgram = { selected ->
                                showSocialImportPage = false
                                pendingSharedSocialUrl = ""
                                viewModel.clearSocialResolvedItem()
                                resetComposerSeed()
                                preloadedComposerImageKey = selected.thumbnailUrl
                                preloadedComposerVideoUrl = selected.canonicalUrl
                                preloadedComposerExternalSource = selected.platform.sourceKey
                                preloadedComposerExternalUrl = selected.canonicalUrl
                                preloadedComposerExternalVideoId = selected.mediaId
                                preloadedComposerCaption = listOf(selected.title, selected.creatorName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" — ")
                                composerMode = when {
                                    selected.isShortForm -> ComposerMode.SHORT_REEL
                                    selected.isVideo -> ComposerMode.VIDEO_POST
                                    else -> ComposerMode.FEED_POST
                                }
                            },
                            onDismiss = {
                                showSocialImportPage = false
                                pendingSharedSocialUrl = ""
                                viewModel.clearSocialResolvedItem()
                            }
                        )
                    }

                    if (showMessagesPage) {
                        MessagesScreen(
                            ownerId = currentUserId,
                            prefsStore = prefsStore,
                            isIncognito = isIncognito,
                            onOpenSupportPage = {
                                supportWebTitle = null
                                supportWebUrl = GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
                                showSupportWebPage = true
                            },
                            onOpenCreatorProfile = { handle, name, avatar ->
                                showMessagesPage = false
                                openCreatorRoute(handle, name, avatar)
                            },
                            onBack = { showMessagesPage = false },
                            notes = state.notes,
                            ownNote = state.ownNote,
                            userAvatarKey = state.profile?.avatarKey ?: "",
                            onAddOrEditNote = {
                                addNoteInitialDraft = state.ownNote?.toDraft() ?: NoteDraft()
                                isEditingExistingNote = state.ownNote != null
                                showAddNoteSheet = true
                            },
                            onNoteClick = { note -> selectedNoteDetail = note }
                        )
                    }

                    if (showAccountRecoveryPage) {
                        AccountRecoveryScreen(
                            initialAccountIdentifier = state.profile?.email?.takeIf { it.isNotBlank() }
                                ?: email
                                ?: "",
                            suspensionRecord = suspensionRecord,
                            onEnsureSuspensionRecorded = prefsStore::ensureSuspensionRecorded,
                            onMarkSuspensionDisagreed = prefsStore::markSuspensionDisagreed,
                            submittedAppeals = accountAppeals,
                            onSubmitAppeal = prefsStore::submitAccountAppeal,
                            onRemoveAppeal = prefsStore::removeAccountAppeal,
                            onSwitchGoogleAccountSuccess = {
                                prefsStore.clearSuspensionRecord()
                                showAccountRecoveryPage = false
                            },
                            onCreateNewAccount = {
                                showAccountRecoveryPage = false
                                showSignUpPage = true
                            },
                            onOpenGoogleSupport = { url ->
                                supportWebTitle = null
                                supportWebUrl = url
                                showSupportWebPage = true
                            },
                            onBack = { showAccountRecoveryPage = false }
                        )
                    }

                    if (showSupportWebPage) {
                        GoogleSupportWebPageScreen(
                            url = supportWebUrl,
                            title = supportWebTitle ?: stringResource(R.string.support_page_title),
                            onBack = { showSupportWebPage = false }
                        )
                    }

                    if (showShortsAnalyticsPage) {
                        ShortsAnalyticsScreen(
                            currentUserId = currentUserId,
                            allShorts = state.shortsPosts,
                            localViewCounts = shortViewCounts,
                            watchedPostIds = state.watchHistory.map { it.postId }.toSet(),
                            onCreateShort = {
                                showShortsAnalyticsPage = false
                                resetComposerSeed()
                                composerMode = ComposerMode.SHORT_REEL
                            },
                            onOpenShortsFeed = {
                                showShortsAnalyticsPage = false
                                onSelectTab(PixgramTab.SHORTS)
                            },
                            onBack = { showShortsAnalyticsPage = false }
                        )
                    }

                    if (showPixgramWebPage) {
                        val activeAccountLabel = email?.takeIf { it.isNotBlank() }
                            ?: state.profile?.username?.let { "@$it" }
                            ?: "Pixgram Creator"
                        PixgramWebScreen(
                            profile = state.profile,
                            feedPosts = state.feedPosts,
                            shortsPosts = state.shortsPosts,
                            isDesktopLayout = webDesktopLayoutEnabled,
                            onSetDesktopLayout = prefsStore::setWebDesktopLayoutEnabled,
                            linkedWebSessions = linkedWebSessions,
                            onLinkWebBrowser = { name, code ->
                                prefsStore.linkCompanionDevice(
                                    platform = PixgramPlatformKind.WEB,
                                    deviceName = name,
                                    pairingCode = code,
                                    accountUid = currentUserId,
                                    accountLabel = activeAccountLabel
                                )
                            },
                            onDisconnectWebSession = { sessionId ->
                                prefsStore.logOutDeviceSessions(setOf(sessionId), currentUserId)
                            },
                            onBack = { showPixgramWebPage = false }
                        )
                    }

                    if (showPixgramIosPage) {
                        val activeAccountLabel = email?.takeIf { it.isNotBlank() }
                            ?: state.profile?.username?.let { "@$it" }
                            ?: "Pixgram Creator"
                        PixgramIosScreen(
                            profile = state.profile,
                            feedCount = state.feedPosts.size,
                            shortsCount = state.shortsPosts.size,
                            iosHandoffSyncEnabled = iosHandoffSyncEnabled,
                            onSetIosHandoffSyncEnabled = prefsStore::setIosHandoffSyncEnabled,
                            linkedIosSessions = linkedIosSessions,
                            onLinkIosDevice = { name, code ->
                                prefsStore.linkCompanionDevice(
                                    platform = PixgramPlatformKind.IOS,
                                    deviceName = name,
                                    pairingCode = code,
                                    accountUid = currentUserId,
                                    accountLabel = activeAccountLabel
                                )
                            },
                            onDisconnectIosSession = { sessionId ->
                                prefsStore.logOutDeviceSessions(setOf(sessionId), currentUserId)
                            },
                            onBack = { showPixgramIosPage = false }
                        )
                    }

                    if (showPixgramSmartTvPage) {
                        val activeAccountLabel = email?.takeIf { it.isNotBlank() }
                            ?: state.profile?.username?.let { "@$it" }
                            ?: "Pixgram Creator"
                        PixgramSmartTvScreen(
                            feedPosts = state.feedPosts,
                            shortsPosts = state.shortsPosts,
                            tvAutoplayEnabled = tvAutoplayEnabled,
                            onSetTvAutoplayEnabled = prefsStore::setTvAutoplayEnabled,
                            linkedTvSessions = linkedTvSessions,
                            onPairSmartTv = { name, code ->
                                prefsStore.linkCompanionDevice(
                                    platform = PixgramPlatformKind.SMART_TV,
                                    deviceName = name,
                                    pairingCode = code,
                                    accountUid = currentUserId,
                                    accountLabel = activeAccountLabel
                                )
                            },
                            onDisconnectTvSession = { sessionId ->
                                prefsStore.logOutDeviceSessions(setOf(sessionId), currentUserId)
                            },
                            onToggleLike = { post -> viewModel.toggleLike(post) },
                            onToggleBookmark = { post -> viewModel.toggleBookmark(post) },
                            onToggleWatchLater = { post -> viewModel.toggleWatchLater(post) },
                            onBack = { showPixgramSmartTvPage = false }
                        )
                    }
                }
            }

            if (liquidGlassNavEnabled && !hasFullScreenOverlay) {
                PixgramBottomBar(
                    selectedTab = selectedTab,
                    hasUnreadSubscriptions = readyState?.hasUnreadSubscriptions ?: false,
                    isLiquidGlass = true,
                    useDarkGlass = selectedTab == PixgramTab.SHORTS,
                    onSelectTab = onSelectTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .testTag("main_liquid_glass_nav_bar")
                )
            }

            if (activeStoryId != null && readyState != null) {
                StoryViewerOverlay(
                    stories = readyState.stories,
                    initialStoryId = activeStoryId ?: "",
                    onStoryViewed = viewModel::markStoryViewed,
                    onDismiss = { activeStoryId = null },
                    allHighlights = readyState.storyHighlights,
                    onAddSlideToHighlight = { highlightId, title, coverImageKey, slide, onDone ->
                        viewModel.saveStoryToHighlight(
                            highlightId = highlightId,
                            title = title,
                            coverImageKey = coverImageKey,
                            slide = slide,
                            onComplete = onDone
                        )
                    },
                    onSaveHighlightSlides = { highlightId, title, coverImageKey, slides, onDone ->
                        viewModel.saveStoriesToHighlight(
                            highlightId = highlightId,
                            title = title,
                            coverImageKey = coverImageKey,
                            slides = slides,
                            onComplete = onDone
                        )
                    },
                    currentUserId = currentUserId,
                    pollVotesByStoryId = userPollVotes,
                    pollCountAdjustments = pollCountAdjustments,
                    onVotePoll = viewModel::voteOnStoryPoll,
                    questionAnswersByStoryId = storyQuestionAnswers,
                    onSubmitQuestionAnswer = viewModel::submitStoryQuestionAnswer,
                    onLoadStoryDetails = viewModel::loadStoryDetails,
                    onShareSlideToStory = { slide ->
                        activeStoryId = null
                        resetComposerSeed()
                        preloadedComposerImageKey = slide.imageKey
                        preloadedComposerVideoUrl = slide.videoUrl.ifBlank { slide.externalUrl }
                        preloadedComposerExternalSource = slide.externalSource
                        preloadedComposerExternalUrl = slide.externalUrl
                        preloadedComposerCaption = slide.caption
                        preloadedStoryStickers = StoryStickersDraft(
                            musicTitle = slide.musicTitle,
                            musicArtist = slide.musicArtist,
                            musicSource = slide.musicSource,
                            musicExternalUrl = slide.musicExternalUrl,
                            musicPreviewUrl = slide.musicPreviewUrl,
                            musicArtworkKey = slide.musicArtworkKey,
                            pollQuestion = slide.pollQuestion,
                            pollOptionA = slide.pollOptionA,
                            pollOptionB = slide.pollOptionB,
                            questionPrompt = slide.questionPrompt,
                            gifStickerKey = slide.gifStickerKey,
                            gifStickerLabel = slide.gifStickerLabel,
                            linkUrl = slide.linkUrl,
                            linkLabel = slide.linkLabel,
                            locationSticker = slide.locationSticker,
                            mentionSticker = slide.mentionSticker,
                            moodSticker = slide.moodSticker
                        )
                        composerMode = ComposerMode.STORY
                    },
                    onRepostSlide = { slide, author, note ->
                        viewModel.repostStorySlide(slide, author, note)
                    }
                )
            }

            if (composerMode != null) {
                CreateMediaOverlay(
                    initialMode = composerMode ?: ComposerMode.FEED_POST,
                    initialImageKey = preloadedComposerImageKey,
                    initialVideoUrl = preloadedComposerVideoUrl,
                    initialExternalSource = preloadedComposerExternalSource,
                    initialExternalUrl = preloadedComposerExternalUrl,
                    initialExternalVideoId = preloadedComposerExternalVideoId,
                    initialCaption = preloadedComposerCaption,
                    initialAudioTrack = composerAudioTrack,
                    initialMediaItems = preloadedComposerMediaItems,
                    initialStoryStickers = preloadedStoryStickers,
                    initialCreativeDraft = preloadedCreativeDraft,
                    importedSounds = readyState?.importedSounds.orEmpty(),
                    spotifyTracks = spotifyTracks,
                    isSpotifyLoading = isSpotifyLoading,
                    onSearchSpotifyTracks = viewModel::searchSpotifyTracks,
                    onOpenAudioLibrary = {
                        composerMode = null
                        showAudioLibraryPage = true
                    },
                    onOpenYouTubeImport = {
                        composerMode = null
                        showYouTubeImportPage = true
                    },
                    onOpenSocialImport = { platform ->
                        composerMode = null
                        socialImportInitialPlatform = platform
                        showSocialImportPage = true
                    },
                    onPublishPost = { caption, location, mediaType, imageKey, videoUrl, externalSource, externalUrl, externalVideoId, soundTitle, soundAuthorHandle, soundSource, soundExternalUrl, soundPreviewUrl, soundArtworkUrl, filterPreset, effectPreset, overlayText, overlayTextStyle, overlaySticker, remixSourcePostId, remixAuthorHandle, mediaItems, onComplete ->
                        viewModel.createPost(
                            caption = caption,
                            location = location,
                            mediaType = mediaType,
                            imageKey = imageKey,
                            videoUrl = videoUrl,
                            externalSource = externalSource,
                            externalUrl = externalUrl,
                            externalVideoId = externalVideoId,
                            soundTitle = soundTitle,
                            soundAuthorHandle = soundAuthorHandle,
                            soundSource = soundSource,
                            soundExternalUrl = soundExternalUrl,
                            soundPreviewUrl = soundPreviewUrl,
                            soundArtworkUrl = soundArtworkUrl,
                            filterPreset = filterPreset,
                            effectPreset = effectPreset,
                            overlayText = overlayText,
                            overlayTextStyle = overlayTextStyle,
                            overlaySticker = overlaySticker,
                            remixSourcePostId = remixSourcePostId,
                            remixAuthorHandle = remixAuthorHandle,
                            mediaItems = mediaItems
                        ) { ok ->
                            if (ok && pushNotificationsEnabled) {
                                val isShort = mediaType == PostItem.MEDIA_SHORT
                                val channelAllowed = if (isShort) notifyShortsEnabled else notifyCreatorsEnabled
                                if (channelAllowed) {
                                    PixgramNotificationManager.postNotification(
                                        context = context,
                                        channelId = PixgramNotificationManager.CHANNEL_ACTIVITY,
                                        title = if (isShort) "Short published on Pixgram" else "Post published on Pixgram",
                                        body = caption.ifBlank { "Your new upload is now live." }
                                    )
                                }
                            }
                            onComplete(ok)
                        }
                    },
                    onPublishStory = { imageKey, caption, mediaKind, videoUrl, externalSource, externalUrl, stickers, onDone ->
                        viewModel.createStory(
                            imageKey = imageKey,
                            caption = caption,
                            mediaKind = mediaKind,
                            videoUrl = videoUrl,
                            externalSource = externalSource,
                            externalUrl = externalUrl,
                            stickers = stickers,
                            onComplete = onDone
                        )
                    },
                    onDismiss = {
                        composerMode = null
                        resetComposerSeed()
                    }
                )
            }

            val commentTarget = activeCommentsPostId?.let { id ->
                readyState?.feedPosts?.find { it.id == id }
            }
            if (commentTarget != null) {
                CommentsBottomSheet(
                    post = commentTarget,
                    comments = activeComments,
                    onSubmitComment = { text, gifKey, gifLabel ->
                        viewModel.submitComment(
                            post = commentTarget,
                            text = text,
                            gifKey = gifKey,
                            gifLabel = gifLabel
                        )
                    },
                    onDismiss = { viewModel.openComments(null) }
                )
            }

            val noteDetailTarget = selectedNoteDetail
            if (noteDetailTarget != null) {
                NoteDetailSheet(
                    note = noteDetailTarget,
                    onEditOwnNote = if (noteDetailTarget.isOwnNote) {
                        {
                            selectedNoteDetail = null
                            addNoteInitialDraft = noteDetailTarget.toDraft()
                            isEditingExistingNote = true
                            showAddNoteSheet = true
                        }
                    } else null,
                    onDeleteOwnNote = if (noteDetailTarget.isOwnNote) {
                        {
                            selectedNoteDetail = null
                            viewModel.deleteOwnNote()
                        }
                    } else null,
                    onOpenAuthorProfile = {
                        selectedNoteDetail = null
                        val isOwn = noteDetailTarget.isOwnNote ||
                            readyState?.profile?.username.equals(noteDetailTarget.authorHandle, ignoreCase = true)
                        activeProfileRoute = ProfileRouteTarget(
                            handle = noteDetailTarget.authorHandle,
                            displayName = noteDetailTarget.authorName,
                            avatarKey = noteDetailTarget.authorAvatarKey,
                            bannerImageKey = if (isOwn) readyState?.profile?.bannerImageKey.orEmpty() else "",
                            isOwnProfile = isOwn
                        )
                    },
                    onDismiss = { selectedNoteDetail = null }
                )
            }

            if (showAddNoteSheet) {
                AddNoteSheet(
                    avatarKey = readyState?.profile?.avatarKey ?: StarterShowcase.ASSET_COFFEE,
                    initialDraft = addNoteInitialDraft,
                    isEditingExisting = isEditingExistingNote,
                    importedSounds = readyState?.importedSounds.orEmpty(),
                    spotifyTracks = spotifyTracks,
                    onSearchSpotify = viewModel::searchSpotifyTracks,
                    onShareNote = { draft, onDone ->
                        viewModel.saveNote(draft, onComplete = onDone)
                    },
                    onDeleteNote = if (isEditingExistingNote) {
                        {
                            viewModel.deleteOwnNote { ok ->
                                if (ok) showAddNoteSheet = false
                            }
                        }
                    } else null,
                    onDismiss = { showAddNoteSheet = false }
                )
            }

            if (showMar10Hub) {
                Mar10DayCelebrationSheet(
                    coinCount = mar10CoinCount,
                    onTapCoin = { prefsStore.incrementMar10Coins() },
                    isSignedIn = true,
                    onPostMar10Story = {
                        showMar10Hub = false
                        resetComposerSeed()
                        preloadedComposerImageKey = StarterShowcase.ASSET_MAR10_BANNER
                        preloadedComposerCaption = "Happy MAR10 Day! 🎮🪙⭐"
                        preloadedStoryStickers = StoryStickersDraft(
                            musicTitle = "MAR10 Retro Chiptune Beat (8-Bit)",
                            musicArtist = "arcade_remix",
                            musicSource = PostItem.SOUND_ORIGINAL,
                            musicArtworkKey = StarterShowcase.ASSET_MAR10_BANNER,
                            gifStickerKey = "gif:mar10_coin",
                            gifStickerLabel = "MAR10 Coin",
                            moodSticker = "🎮 MAR10 Day"
                        )
                        composerMode = ComposerMode.STORY
                    },
                    onCreateMar10Short = {
                        showMar10Hub = false
                        resetComposerSeed()
                        preloadedComposerImageKey = StarterShowcase.ASSET_MAR10_BANNER
                        preloadedComposerCaption = "MAR10 Day Arcade Speedrun 🎮🪙 #MAR10Day"
                        preloadedCreativeDraft = ShortCreativeDraft(
                            overlayText = "HAPPY MAR10 DAY!",
                            overlaySticker = "🎮 🪙 ⭐"
                        )
                        composerAudioTrack = SelectedAudioTrack(
                            title = "MAR10 Retro Chiptune Beat (8-Bit)",
                            authorHandle = "arcade_remix",
                            source = PostItem.SOUND_ORIGINAL,
                            artworkUrl = StarterShowcase.ASSET_MAR10_BANNER
                        )
                        composerMode = ComposerMode.SHORT_REEL
                    },
                    onApplyMar10Banner = {
                        showMar10Hub = false
                        viewModel.applyMar10ProfileBanner()
                    },
                    onApplyMar10Wallpaper = {
                        prefsStore.setMessagesBackground(currentUserId, StarterShowcase.ASSET_MAR10_WALLPAPER)
                        showMar10Hub = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("MAR10 Night wallpaper applied to Messages!")
                        }
                    },
                    onOpenMar10Note = {
                        showMar10Hub = false
                        addNoteInitialDraft = NoteDraft(
                            text = "Happy MAR10 Day! 16-bit Arcade mode 🎮",
                            emoji = "🎮",
                            musicTitle = "MAR10 Retro Chiptune Beat (8-Bit)",
                            musicArtist = "arcade_remix",
                            musicSource = PostItem.SOUND_ORIGINAL,
                            musicArtworkKey = StarterShowcase.ASSET_MAR10_BANNER,
                            gifKey = "gif:mar10_coin",
                            gifLabel = "MAR10 Coin"
                        )
                        isEditingExistingNote = readyState?.ownNote != null
                        showAddNoteSheet = true
                    },
                    onDismiss = { showMar10Hub = false }
                )
            }

            val activeDisabledMessage = disabledAccountDialogMessage
            if (activeDisabledMessage != null) {
                AccountDisabledDialog(
                    errorMessage = activeDisabledMessage,
                    onLearnMore = {
                        disabledAccountDialogMessage = null
                        showAccountRecoveryPage = true
                    },
                    onDismiss = { disabledAccountDialogMessage = null }
                )
            }

            val activeSessionExpiredMessage = sessionExpiredDialogMessage
            if (activeSessionExpiredMessage != null) {
                SessionExpiredDialog(
                    message = activeSessionExpiredMessage,
                    onConfirmOk = {
                        sessionExpiredDialogMessage = null
                        onTriggerSessionExpired(activeSessionExpiredMessage)
                    },
                    onDismiss = {
                        sessionExpiredDialogMessage = null
                    }
                )
            }

            if (showAppUpdateDialog && activeDisabledMessage == null && activeSessionExpiredMessage == null) {
                AppUpdateAvailableDialog(
                    versionName = AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION,
                    onUpdate = {
                        prefsStore.markAppUpdateRequested()
                        showAppUpdateDialog = false
                        val opened = launchAppUpdateInStore(context)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(
                                    if (opened) R.string.app_update_started_notice
                                    else R.string.app_update_ready_notice,
                                    AccountPreferencesStore.CURRENT_APP_UPDATE_VERSION
                                )
                            )
                        }
                    },
                    onUpdateLater = {
                        prefsStore.snoozeAppUpdate()
                        showAppUpdateDialog = false
                    }
                )
            }
        }
    }
    }
}

private fun isDeviceOnline(context: Context): Boolean = isNetworkAvailable(context)
