package com.example.ui

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.AuthManager
import com.example.data.StarterShowcase
import com.example.data.local.AccountPreferencesStore
import com.example.data.model.BookmarkItem
import com.example.data.model.CommentItem
import com.example.data.model.FeedPost
import com.example.data.model.ImportedSoundItem
import com.example.data.model.ImportedVideoItem
import com.example.data.model.LikeRecord
import com.example.data.model.NoteBubble
import com.example.data.model.NoteDraft
import com.example.data.model.NoteItem
import com.example.data.model.PixgramDateUtils
import com.example.data.model.PostItem
import com.example.data.model.PostMediaItem
import com.example.data.model.ProfileLinkItem
import com.example.data.model.SearchHistoryItem
import com.example.data.model.sanitizeNoteDraft
import com.example.data.model.StoryCircle
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryHighlightItem
import com.example.data.model.StoryItem
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.StoryStickersDraft
import com.example.data.model.SubscriptionItem
import com.example.data.model.UserProfile
import com.example.data.repository.PixgramRepository
import com.example.data.spotify.SpotifyPlaylistSummary
import com.example.data.spotify.SpotifyRepository
import com.example.data.spotify.SpotifySessionState
import com.example.data.spotify.SpotifyTrackItem
import com.example.data.social.SocialImportPlatform
import com.example.data.social.SocialImportRepository
import com.example.data.social.SocialImportedMediaItem
import com.example.data.youtube.YouTubeRepository
import com.example.data.youtube.YouTubeVideoItem
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

enum class PixgramTab {
    HOME,
    SHORTS,
    SUBSCRIPTIONS,
    NOTIFICATIONS,
    LIBRARY
}

enum class FeedRefreshFailureKind {
    OFFLINE,
    TIMEOUT,
    PERMISSION,
    GENERIC
}

enum class ShortsErrorReason {
    NO_INTERNET,
    SERVER_ERROR,
    TRY_AGAIN
}

private fun isServerErrorThrowable(error: Throwable?): Boolean {
    if (error == null) return false
    val chain = generateSequence(error) { it.cause }.take(8).toList()
    for (item in chain) {
        if (item is FirebaseFirestoreException) {
            when (item.code.name) {
                "INTERNAL",
                "DATA_LOSS",
                "ABORTED",
                "RESOURCE_EXHAUSTED",
                "DEADLINE_EXCEEDED" -> return true
            }
        }
        val msg = (item.localizedMessage ?: item.message ?: "").lowercase()
        if (msg.contains("server error") ||
            msg.contains("internal error") ||
            msg.contains("status 500") ||
            msg.contains("status 502") ||
            msg.contains("status 503") ||
            msg.contains("status 504") ||
            msg.contains("http 500") ||
            msg.contains("http 502") ||
            msg.contains("http 503") ||
            msg.contains("http 504") ||
            msg.contains("500 internal") ||
            msg.contains("502 bad gateway") ||
            msg.contains("503 service") ||
            msg.contains("504 gateway")
        ) {
            return true
        }
    }
    return false
}

fun resolveShortsErrorReason(
    failureKind: FeedRefreshFailureKind?,
    errorMessage: String? = null,
    rawError: Throwable? = null
): ShortsErrorReason {
    if (failureKind == FeedRefreshFailureKind.OFFLINE) {
        return ShortsErrorReason.NO_INTERNET
    }
    val msg = errorMessage.orEmpty().lowercase()
    if (msg.contains("no internet") ||
        msg.contains("offline") ||
        msg.contains("wi-fi")
    ) {
        return ShortsErrorReason.NO_INTERNET
    }
    if (failureKind == FeedRefreshFailureKind.TIMEOUT ||
        failureKind == FeedRefreshFailureKind.PERMISSION ||
        isServerErrorThrowable(rawError) ||
        msg.contains("server error") ||
        msg.contains("timed out") ||
        msg.contains("unable to sync")
    ) {
        return ShortsErrorReason.SERVER_ERROR
    }
    return ShortsErrorReason.TRY_AGAIN
}

fun classifyFeedRefreshError(error: Throwable?): FeedRefreshFailureKind {
    if (error == null) return FeedRefreshFailureKind.GENERIC
    val chain = generateSequence(error) { it.cause }.take(8).toList()
    for (item in chain) {
        if (item is FirebaseFirestoreException) {
            when (item.code.name) {
                "UNAVAILABLE" -> return FeedRefreshFailureKind.OFFLINE
                "DEADLINE_EXCEEDED" -> return FeedRefreshFailureKind.TIMEOUT
                "PERMISSION_DENIED",
                "UNAUTHENTICATED" -> return FeedRefreshFailureKind.PERMISSION
            }
        }
        if (item is UnknownHostException || item is ConnectException) {
            return FeedRefreshFailureKind.OFFLINE
        }
        if (item is TimeoutCancellationException || item is SocketTimeoutException) {
            return FeedRefreshFailureKind.TIMEOUT
        }
        val msg = (item.localizedMessage ?: item.message ?: "").lowercase()
        if (msg.contains("offline") ||
            (msg.contains("unavailable") && !msg.contains("503") && !msg.contains("service unavailable")) ||
            msg.contains("unable to resolve host") ||
            msg.contains("network") ||
            msg.contains("failed to connect") ||
            msg.contains("no internet")
        ) {
            return FeedRefreshFailureKind.OFFLINE
        }
        if (msg.contains("timed out") ||
            msg.contains("timeout") ||
            msg.contains("deadline_exceeded") ||
            msg.contains("deadline exceeded")
        ) {
            return FeedRefreshFailureKind.TIMEOUT
        }
        if (msg.contains("permission_denied") ||
            msg.contains("permission denied") ||
            msg.contains("insufficient permissions") ||
            msg.contains("unauthenticated")
        ) {
            return FeedRefreshFailureKind.PERMISSION
        }
    }
    return FeedRefreshFailureKind.GENERIC
}

fun formatFeedRefreshError(error: Throwable?): String {
    return when {
        classifyFeedRefreshError(error) == FeedRefreshFailureKind.OFFLINE ->
            "No internet connection. Check Wi-Fi or mobile data and try again."
        classifyFeedRefreshError(error) == FeedRefreshFailureKind.TIMEOUT ->
            "Feed request timed out. Pull down or tap Retry to try again."
        classifyFeedRefreshError(error) == FeedRefreshFailureKind.PERMISSION ->
            "Unable to sync cloud posts right now. Please sign in again or tap Retry."
        isServerErrorThrowable(error) ->
            "Server error. Please tap Retry in a moment."
        else ->
            "Check your connection and pull down or tap Retry to refresh."
    }
}

fun formatWriteActionError(error: Throwable?, fallback: String): String {
    if (error == null) return fallback
    val chain = generateSequence(error) { it.cause }.take(8).toList()
    for (item in chain) {
        if (item is FirebaseFirestoreException) {
            return when (item.code.name) {
                "PERMISSION_DENIED",
                "UNAUTHENTICATED" ->
                    "Unable to sync right now. Please sign in again or retry."
                "UNAVAILABLE" ->
                    "No internet connection. Please check your connection and try again."
                "DEADLINE_EXCEEDED" ->
                    "Request timed out. Please try again."
                "NOT_FOUND" ->
                    "This item is no longer available."
                else -> fallback
            }
        }
        if (item is UnknownHostException || item is ConnectException) {
            return "No internet connection. Please check your connection and try again."
        }
        if (item is TimeoutCancellationException || item is SocketTimeoutException) {
            return "Request timed out. Please try again."
        }
        val msg = (item.localizedMessage ?: item.message ?: "").lowercase()
        if (msg.contains("permission_denied") ||
            msg.contains("permission denied") ||
            msg.contains("insufficient permissions") ||
            msg.contains("unauthenticated") ||
            msg.contains("must be signed in")
        ) {
            return "Unable to sync right now. Please sign in again or retry."
        }
        if (msg.contains("offline") ||
            msg.contains("unavailable") ||
            msg.contains("unable to resolve host") ||
            msg.contains("network") ||
            msg.contains("failed to connect") ||
            msg.contains("no internet")
        ) {
            return "No internet connection. Please check your connection and try again."
        }
        if (msg.contains("timed out") ||
            msg.contains("timeout") ||
            msg.contains("deadline_exceeded") ||
            msg.contains("deadline exceeded")
        ) {
            return "Request timed out. Please try again."
        }
        if (msg.contains("not_found") || msg.contains("no document to update")) {
            return "This item is no longer available."
        }
        if (item is IllegalArgumentException || item is IllegalStateException) {
            val raw = item.message?.trim().orEmpty()
            if (raw.isNotEmpty() &&
                raw.length <= 100 &&
                !raw.contains("permission", ignoreCase = true) &&
                !raw.contains("firestore", ignoreCase = true) &&
                !raw.contains("grpc", ignoreCase = true)
            ) {
                return raw
            }
        }
    }
    return fallback
}

private data class LibraryCollectionsSnapshot(
    val bookmarks: List<BookmarkItem>,
    val watchLater: List<BookmarkItem>,
    val downloads: List<BookmarkItem>,
    val watchHistory: List<BookmarkItem>,
    val searchHistory: List<SearchHistoryItem>,
    val importedSounds: List<ImportedSoundItem>,
    val importedVideos: List<ImportedVideoItem> = emptyList()
)

private data class FeedFeedbackSnapshot(
    val manualError: String?,
    val manualKind: FeedRefreshFailureKind?,
    val manualThrowable: Throwable?,
    val dismissedSignature: String?
)

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data class Ready(
        val feedPosts: List<FeedPost>,
        val shortsPosts: List<FeedPost>,
        val stories: List<StoryCircle>,
        val profile: UserProfile?,
        val bookmarks: List<BookmarkItem>,
        val watchLater: List<BookmarkItem>,
        val downloads: List<BookmarkItem>,
        val watchHistory: List<BookmarkItem>,
        val searchHistory: List<SearchHistoryItem>,
        val likedPostIds: Set<String>,
        val repostedTargetIds: Set<String> = emptySet(),
        val subscriptions: List<SubscriptionItem>,
        val hasUnreadSubscriptions: Boolean,
        val userPosts: List<FeedPost>,
        val importedSounds: List<ImportedSoundItem> = emptyList(),
        val importedVideos: List<ImportedVideoItem> = emptyList(),
        val userStories: List<StoryItem> = emptyList(),
        val storyHighlights: List<StoryHighlight> = emptyList(),
        val notes: List<NoteBubble> = emptyList(),
        val ownNote: NoteBubble? = null,
        val isPrivateAccount: Boolean = false,
        val feedErrorMessage: String? = null,
        val feedErrorKind: FeedRefreshFailureKind? = null,
        val shortsErrorReason: ShortsErrorReason? = null
    ) : FeedUiState
    data class Error(val message: String) : FeedUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PixgramViewModel(
    private val repository: PixgramRepository,
    private val prefsStore: AccountPreferencesStore,
    private val spotifyRepository: SpotifyRepository,
    private val youtubeRepository: YouTubeRepository,
    private val socialImportRepository: SocialImportRepository,
    private val currentUserId: String,
    initialDisplayName: String?,
    initialEmail: String?,
    initialAvatarUrl: String?
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(PixgramTab.HOME)
    val selectedTab: StateFlow<PixgramTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCreatorFilter = MutableStateFlow<String?>(null)
    val selectedCreatorFilter: StateFlow<String?> = _selectedCreatorFilter.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _sessionExpiredMessage = MutableStateFlow<String?>(null)
    val sessionExpiredMessage: StateFlow<String?> = _sessionExpiredMessage.asStateFlow()

    private val _viewedStoryIds = MutableStateFlow<Set<String>>(emptySet())
    private val _postMediaCache = MutableStateFlow<Map<String, List<PostMediaItem>>>(emptyMap())
    private val _highlightSlidesCache = MutableStateFlow<Map<String, List<StorySlide>>>(emptyMap())
    private val _userPollVotes = MutableStateFlow<Map<String, String>>(emptyMap())
    val userPollVotes: StateFlow<Map<String, String>> = _userPollVotes.asStateFlow()
    private val _localPollCountAdjustments = MutableStateFlow<Map<String, Pair<Long, Long>>>(emptyMap())
    val localPollCountAdjustments: StateFlow<Map<String, Pair<Long, Long>>> = _localPollCountAdjustments.asStateFlow()
    private val _storyQuestionAnswers = MutableStateFlow<Map<String, List<StoryQuestionAnswerItem>>>(emptyMap())
    val storyQuestionAnswers: StateFlow<Map<String, List<StoryQuestionAnswerItem>>> = _storyQuestionAnswers.asStateFlow()
    private val _feedRefreshTrigger = MutableStateFlow(0)
    private val _isRefreshingFeed = MutableStateFlow(false)
    val isRefreshingFeed: StateFlow<Boolean> = _isRefreshingFeed.asStateFlow()
    private val _manualFeedRefreshError = MutableStateFlow<String?>(null)
    private val _manualFeedRefreshKind = MutableStateFlow<FeedRefreshFailureKind?>(null)
    private val _manualFeedRefreshThrowable = MutableStateFlow<Throwable?>(null)
    private val _dismissedFeedErrorSignature = MutableStateFlow<String?>(null)
    private val _optimisticPrivacy = MutableStateFlow<Boolean?>(null)

    val spotifySession: StateFlow<SpotifySessionState> = spotifyRepository.session

    private val _spotifyTracks = MutableStateFlow<List<SpotifyTrackItem>>(emptyList())
    val spotifyTracks: StateFlow<List<SpotifyTrackItem>> = _spotifyTracks.asStateFlow()

    private val _spotifyPlaylists = MutableStateFlow<List<SpotifyPlaylistSummary>>(emptyList())
    val spotifyPlaylists: StateFlow<List<SpotifyPlaylistSummary>> = _spotifyPlaylists.asStateFlow()

    private val _isSpotifyLoading = MutableStateFlow(false)
    val isSpotifyLoading: StateFlow<Boolean> = _isSpotifyLoading.asStateFlow()

    val isYouTubeSearchConfigured: Boolean
        get() = youtubeRepository.isApiKeyConfigured()

    private val _youtubeResults = MutableStateFlow<List<YouTubeVideoItem>>(emptyList())
    val youtubeResults: StateFlow<List<YouTubeVideoItem>> = _youtubeResults.asStateFlow()

    private val _isYouTubeLoading = MutableStateFlow(false)
    val isYouTubeLoading: StateFlow<Boolean> = _isYouTubeLoading.asStateFlow()

    private val _socialResolvedItem = MutableStateFlow<SocialImportedMediaItem?>(null)
    val socialResolvedItem: StateFlow<SocialImportedMediaItem?> = _socialResolvedItem.asStateFlow()

    private val _isSocialImportLoading = MutableStateFlow(false)
    val isSocialImportLoading: StateFlow<Boolean> = _isSocialImportLoading.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val pending = prefsStore.consumePendingSignUpProfile()
                repository.ensureUserProfile(
                    displayName = pending?.fullName ?: initialDisplayName,
                    email = pending?.email ?: initialEmail,
                    avatarUrl = initialAvatarUrl,
                    preferredUsername = pending?.username,
                    applyIfExisting = pending != null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error ensuring initial user profile", e)
            }
        }
        if (spotifyRepository.session.value.isConnected) {
            loadSpotifySavedTracks()
            loadSpotifyPlaylists()
        }
        viewModelScope.launch {
            try {
                postsBundleFlow.collect { (pubResult, ownPosts) ->
                    val multiPosts = (pubResult.getOrNull().orEmpty() + ownPosts)
                        .distinctBy { it.id }
                        .filter { it.mediaCount > 1 }
                    multiPosts.forEach { post ->
                        if (!_postMediaCache.value.containsKey(post.id)) {
                            val slides = repository.fetchPostMedia(post.id)
                            if (slides.isNotEmpty()) {
                                _postMediaCache.value = _postMediaCache.value + (post.id to slides)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error pre-fetching carousel slides", e)
            }
        }
        viewModelScope.launch {
            try {
                combine(publicHighlightsFlow, userHighlightsFlow) { pubH, ownH ->
                    (ownH + pubH).distinctBy { it.id }
                }.collect { allHighlightItems ->
                    allHighlightItems.forEach { highlight ->
                        if (!_highlightSlidesCache.value.containsKey(highlight.id)) {
                            val loaded = repository.fetchStoryHighlightSlides(highlight.id, highlight.authorId)
                            val mapped = loaded.map { slide ->
                                StorySlide(
                                    id = slide.id,
                                    imageKey = slide.imageKey,
                                    caption = slide.caption,
                                    timeLabel = formatRelativeTime(slide.createdAt),
                                    createdAt = slide.createdAt,
                                    dateLabel = PixgramDateUtils.formatExplicitDate(slide.createdAt),
                                    mediaKind = slide.mediaKind.ifBlank { PostItem.MEDIA_PHOTO },
                                    videoUrl = slide.videoUrl,
                                    externalSource = slide.externalSource,
                                    externalUrl = slide.externalUrl,
                                    authorId = slide.authorId,
                                    musicTitle = slide.musicTitle,
                                    musicArtist = slide.musicArtist,
                                    musicSource = slide.musicSource,
                                    musicExternalUrl = slide.musicExternalUrl,
                                    musicPreviewUrl = slide.musicPreviewUrl,
                                    musicArtworkKey = slide.musicArtworkKey,
                                    pollQuestion = slide.pollQuestion,
                                    pollOptionA = slide.pollOptionA,
                                    pollOptionB = slide.pollOptionB,
                                    pollVotesA = slide.pollVotesA,
                                    pollVotesB = slide.pollVotesB,
                                    questionPrompt = slide.questionPrompt,
                                    gifStickerKey = slide.gifStickerKey,
                                    gifStickerLabel = slide.gifStickerLabel,
                                    linkUrl = slide.linkUrl,
                                    linkLabel = slide.linkLabel,
                                    locationSticker = slide.locationSticker,
                                    mentionSticker = slide.mentionSticker,
                                    moodSticker = slide.moodSticker
                                )
                            }
                            _highlightSlidesCache.value = _highlightSlidesCache.value + (highlight.id to mapped)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error pre-fetching highlight slides", e)
            }
        }
    }

    private fun <T> FlowErrorGuard(
        source: Flow<T>,
        fallback: T,
        label: String
    ): Flow<T> = source
        .onStart { emit(fallback) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing $label", rootError)
            if (AuthManager.isSessionExpiredError(rootError)) {
                _sessionExpiredMessage.value = AuthManager.SESSION_EXPIRED_MESSAGE
            }
            emit(fallback)
        }

    private val userProfileFlow = FlowErrorGuard(
        repository.observeUserProfile(currentUserId),
        null,
        "userProfile"
    )

    private val profilePrivacyFlow = combine(
        userProfileFlow,
        prefsStore.privateAccountEnabled,
        _optimisticPrivacy
    ) { profile, localPrivate, optimistic ->
        Triple(profile, localPrivate, optimistic)
    }

    private val publicPostsFlow = _feedRefreshTrigger.flatMapLatest {
        repository.observePublicPosts()
            .map<List<PostItem>, Result<List<PostItem>>> { Result.success(it) }
            .onStart { emit(Result.success(emptyList())) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                if (rootError is IllegalStateException &&
                    rootError.message?.contains("signed in", ignoreCase = true) == true
                ) {
                    emit(Result.success(emptyList()))
                    return@catch
                }
                Log.w(TAG, "Error observing public posts", rootError)
                if (AuthManager.isSessionExpiredError(rootError)) {
                    _sessionExpiredMessage.value = AuthManager.SESSION_EXPIRED_MESSAGE
                }
                emit(Result.failure(rootError))
            }
    }

    private val userPostsFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observeUserPosts(currentUserId),
            emptyList(),
            "userPosts"
        )
    }

    private val postsBundleFlow = combine(publicPostsFlow, userPostsFlow) { pubResult, ownPosts ->
        pubResult to ownPosts
    }

    private val storiesFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observeStories(),
            emptyList(),
            "stories"
        )
    }

    private val userStoriesFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observeUserStories(currentUserId),
            emptyList(),
            "userStories"
        )
    }

    private val storiesBundleFlow = combine(storiesFlow, userStoriesFlow) { pubStories, ownStories ->
        pubStories to ownStories
    }

    private val publicHighlightsFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observePublicStoryHighlights(),
            emptyList(),
            "publicHighlights"
        )
    }

    private val userHighlightsFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observeUserStoryHighlights(currentUserId),
            emptyList(),
            "userHighlights"
        )
    }

    private val highlightsBundleFlow = combine(
        publicHighlightsFlow,
        userHighlightsFlow,
        _highlightSlidesCache
    ) { pubHighlights, ownHighlights, slidesCache ->
        Triple(pubHighlights, ownHighlights, slidesCache)
    }

    private val publicNotesFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observePublicNotes(),
            emptyList(),
            "publicNotes"
        )
    }

    private val userNotesFlow = _feedRefreshTrigger.flatMapLatest {
        FlowErrorGuard(
            repository.observeUserNotes(currentUserId),
            emptyList(),
            "userNotes"
        )
    }

    private val notesBundleFlow = combine(publicNotesFlow, userNotesFlow) { pubNotes, ownNotes ->
        pubNotes to ownNotes
    }

    private val bookmarksFlow = FlowErrorGuard(
        repository.observeBookmarks(currentUserId),
        emptyList(),
        "bookmarks"
    )

    private val watchLaterFlow = FlowErrorGuard(
        repository.observeWatchLater(currentUserId),
        emptyList(),
        "watchLater"
    )

    private val downloadsFlow = FlowErrorGuard(
        repository.observeDownloads(currentUserId),
        emptyList(),
        "downloads"
    )

    private val watchHistoryFlow = FlowErrorGuard(
        repository.observeWatchHistory(currentUserId),
        emptyList(),
        "watchHistory"
    )

    private val searchHistoryFlow = FlowErrorGuard(
        repository.observeSearchHistory(currentUserId),
        emptyList(),
        "searchHistory"
    )

    private val importedSoundsFlow = FlowErrorGuard(
        repository.observeImportedSounds(currentUserId),
        emptyList(),
        "importedSounds"
    )

    private val importedVideosFlow = FlowErrorGuard(
        repository.observeImportedVideos(currentUserId),
        emptyList(),
        "importedVideos"
    )

    private val libraryBaseFlow = combine(
        bookmarksFlow,
        watchLaterFlow,
        downloadsFlow,
        watchHistoryFlow,
        searchHistoryFlow
    ) { bookmarks, watchLater, downloads, watchHistory, searchHistory ->
        LibraryCollectionsSnapshot(
            bookmarks = bookmarks,
            watchLater = watchLater,
            downloads = downloads,
            watchHistory = watchHistory,
            searchHistory = searchHistory,
            importedSounds = emptyList(),
            importedVideos = emptyList()
        )
    }

    private val libraryCollectionsFlow = combine(
        libraryBaseFlow,
        importedSoundsFlow,
        importedVideosFlow
    ) { base, sounds, videos ->
        base.copy(
            importedSounds = sounds.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            importedVideos = videos.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        )
    }

    private val likesFlow = FlowErrorGuard(
        repository.observeLikedPostIds(currentUserId),
        emptySet(),
        "likes"
    )

    private val repostsFlow = FlowErrorGuard(
        repository.observeRepostedTargetIds(currentUserId),
        emptySet(),
        "reposts"
    )

    private val interactionsFlow = combine(likesFlow, repostsFlow) { likes, reposts ->
        likes to reposts
    }

    private val subscriptionsFlow = FlowErrorGuard(
        repository.observeSubscriptions(currentUserId),
        emptyList(),
        "subscriptions"
    )

    private val editorialCommentsFlow = FlowErrorGuard(
        repository.observeEditorialComments(currentUserId),
        emptyList(),
        "editorialComments"
    )

    private val storyAndMediaFlow = combine(_viewedStoryIds, _postMediaCache) { viewed, mediaMap ->
        viewed to mediaMap
    }

    private val feedFeedbackFlow = combine(
        _manualFeedRefreshError,
        _manualFeedRefreshKind,
        _manualFeedRefreshThrowable,
        _dismissedFeedErrorSignature
    ) { manualError, manualKind, manualThrowable, dismissedSignature ->
        FeedFeedbackSnapshot(
            manualError = manualError,
            manualKind = manualKind,
            manualThrowable = manualThrowable,
            dismissedSignature = dismissedSignature
        )
    }

    val uiState: StateFlow<FeedUiState> = combine(
        postsBundleFlow,
        storiesBundleFlow,
        profilePrivacyFlow,
        libraryCollectionsFlow,
        interactionsFlow,
        subscriptionsFlow,
        storyAndMediaFlow,
        feedFeedbackFlow,
        highlightsBundleFlow,
        notesBundleFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val postsBundle = values[0] as Pair<Result<List<PostItem>>, List<PostItem>>
        val postsResult = postsBundle.first
        val ownPostItems = postsBundle.second
        @Suppress("UNCHECKED_CAST")
        val storiesBundle = values[1] as Pair<List<StoryItem>, List<StoryItem>>
        val publicStories = storiesBundle.first
        val ownStories = storiesBundle.second
        val stories = (ownStories + publicStories).distinctBy { it.id }
        @Suppress("UNCHECKED_CAST")
        val profilePrivacy = values[2] as Triple<UserProfile?, Boolean, Boolean?>
        val profile = profilePrivacy.first
        val localPrivate = profilePrivacy.second
        val optimisticPrivate = profilePrivacy.third
        val isPrivateAccount = optimisticPrivate ?: profile?.isPrivateProfile() ?: localPrivate
        val collections = values[3] as LibraryCollectionsSnapshot
        @Suppress("UNCHECKED_CAST")
        val interactionsBundle = values[4] as Pair<Set<String>, Set<String>>
        val likedIds = interactionsBundle.first
        val repostedIds = interactionsBundle.second
        @Suppress("UNCHECKED_CAST")
        val subscriptions = values[5] as List<SubscriptionItem>
        @Suppress("UNCHECKED_CAST")
        val storyAndMedia = values[6] as Pair<Set<String>, Map<String, List<PostMediaItem>>>
        val viewedStories = storyAndMedia.first
        val postMediaMap = storyAndMedia.second
        val feedFeedback = values[7] as FeedFeedbackSnapshot
        val manualRefreshError = feedFeedback.manualError
        val dismissedErrorSignature = feedFeedback.dismissedSignature
        @Suppress("UNCHECKED_CAST")
        val highlightsBundle = values[8] as Triple<List<StoryHighlightItem>, List<StoryHighlightItem>, Map<String, List<StorySlide>>>
        val publicHighlightItems = highlightsBundle.first
        val ownHighlightItems = highlightsBundle.second
        val highlightSlidesMap = highlightsBundle.third
        @Suppress("UNCHECKED_CAST")
        val notesBundle = values[9] as Pair<List<NoteItem>, List<NoteItem>>
        val publicNotes = notesBundle.first
        val ownNoteItems = notesBundle.second

        val rawStreamThrowable = postsResult.exceptionOrNull()
        val rawStreamError = if (postsResult.isFailure) {
            formatFeedRefreshError(rawStreamThrowable)
        } else {
            null
        }
        val effectiveFeedError = manualRefreshError ?: rawStreamError
        val feedError = if (effectiveFeedError != null && effectiveFeedError != dismissedErrorSignature) {
            effectiveFeedError
        } else {
            null
        }
        val effectiveErrorKind = if (feedError != null) {
            if (manualRefreshError != null) {
                feedFeedback.manualKind ?: classifyFeedRefreshError(feedFeedback.manualThrowable)
            } else {
                classifyFeedRefreshError(rawStreamThrowable)
            }
        } else {
            null
        }
        val effectiveRawThrowable = if (manualRefreshError != null) {
            feedFeedback.manualThrowable
        } else {
            rawStreamThrowable
        }
        val shortsErrorReason = if (feedError != null) {
            resolveShortsErrorReason(
                failureKind = effectiveErrorKind,
                errorMessage = feedError,
                rawError = effectiveRawThrowable
            )
        } else {
            null
        }

        val bookmarkedIds = collections.bookmarks.map { it.postId }.toSet()
        val watchLaterIds = collections.watchLater.map { it.postId }.toSet()
        val downloadedIds = collections.downloads.map { it.postId }.toSet()
        val subscribedHandles = subscriptions.map { it.creatorHandle }.toSet()

        fun mapPost(post: PostItem): FeedPost {
            val isLiked = likedIds.contains(post.id)
            val cachedSlides = postMediaMap[post.id].orEmpty()
            return FeedPost(
                id = post.id,
                authorId = post.authorId,
                authorHandle = post.authorHandle,
                authorName = post.authorName,
                authorAvatarKey = post.authorAvatarKey,
                caption = post.caption,
                location = post.location,
                mediaType = post.mediaType,
                imageKey = post.imageKey,
                likesCount = post.likesCount,
                commentsCount = post.commentsCount,
                createdAt = post.createdAt,
                isCommunityPost = true,
                isLiked = isLiked,
                isBookmarked = bookmarkedIds.contains(post.id),
                isSubscribed = subscribedHandles.contains(post.authorHandle),
                timeLabel = formatRelativeTime(post.createdAt),
                dateLabel = PixgramDateUtils.formatExplicitDate(post.createdAt),
                isWatchLater = watchLaterIds.contains(post.id),
                isDownloaded = downloadedIds.contains(post.id),
                videoUrl = post.videoUrl,
                externalSource = post.externalSource,
                externalUrl = post.externalUrl,
                externalVideoId = post.externalVideoId,
                soundTitle = post.soundTitle,
                soundAuthorHandle = post.soundAuthorHandle,
                soundSource = post.soundSource,
                soundExternalUrl = post.soundExternalUrl,
                soundPreviewUrl = post.soundPreviewUrl,
                soundArtworkUrl = post.soundArtworkUrl,
                filterPreset = post.filterPreset,
                effectPreset = post.effectPreset,
                overlayText = post.overlayText,
                overlayTextStyle = post.overlayTextStyle,
                overlaySticker = post.overlaySticker,
                remixSourcePostId = post.remixSourcePostId,
                remixAuthorHandle = post.remixAuthorHandle,
                visibility = post.visibility,
                repostsCount = post.repostsCount,
                repostOfId = post.repostOfId,
                repostOfAuthorHandle = post.repostOfAuthorHandle,
                repostOfKind = post.repostOfKind,
                isReposted = repostedIds.contains(post.id),
                mediaCount = maxOf(post.mediaCount, cachedSlides.size, 1),
                mediaItems = cachedSlides
            )
        }

        val ownMappedPosts = ownPostItems.map(::mapPost)
        val publicMappedPosts = postsResult.getOrDefault(emptyList()).map(::mapPost)
        val remotePosts = (ownMappedPosts + publicMappedPosts)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

        val enrichedStarter = StarterShowcase.starterPosts.map { starter ->
            val liked = likedIds.contains(starter.id)
            val reposted = repostedIds.contains(starter.id)
            starter.copy(
                isLiked = liked,
                likesCount = starter.likesCount + if (liked) 1L else 0L,
                isReposted = reposted,
                repostsCount = starter.repostsCount + if (reposted) 1L else 0L,
                isBookmarked = bookmarkedIds.contains(starter.id),
                isSubscribed = subscribedHandles.contains(starter.authorHandle),
                isWatchLater = watchLaterIds.contains(starter.id),
                isDownloaded = downloadedIds.contains(starter.id)
            )
        }

        val allFeedPosts = (remotePosts + enrichedStarter).distinctBy { it.id }
        val shorts = allFeedPosts.filter { it.mediaType == PostItem.MEDIA_SHORT }
        val userPosts = remotePosts.filter { it.authorId == currentUserId }.distinctBy { it.id }

        val groupedRemoteStories = stories
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            .groupBy { it.authorHandle }
            .map { (handle, items) ->
                val first = items.first()
                StoryCircle(
                    id = "story_$handle",
                    authorHandle = handle,
                    authorAvatarKey = first.authorAvatarKey.ifEmpty { StarterShowcase.ASSET_COFFEE },
                    slides = items.map { item ->
                        StorySlide(
                            id = item.id,
                            imageKey = item.imageKey,
                            caption = item.caption,
                            timeLabel = formatRelativeTime(item.createdAt),
                            createdAt = item.createdAt,
                            dateLabel = PixgramDateUtils.formatExplicitDate(item.createdAt),
                            mediaKind = item.mediaKind.ifBlank { PostItem.MEDIA_PHOTO },
                            videoUrl = item.videoUrl,
                            externalSource = item.externalSource,
                            externalUrl = item.externalUrl,
                            authorId = item.authorId,
                            musicTitle = item.musicTitle,
                            musicArtist = item.musicArtist,
                            musicSource = item.musicSource,
                            musicExternalUrl = item.musicExternalUrl,
                            musicPreviewUrl = item.musicPreviewUrl,
                            musicArtworkKey = item.musicArtworkKey,
                            pollQuestion = item.pollQuestion,
                            pollOptionA = item.pollOptionA,
                            pollOptionB = item.pollOptionB,
                            pollVotesA = item.pollVotesA,
                            pollVotesB = item.pollVotesB,
                            questionPrompt = item.questionPrompt,
                            gifStickerKey = item.gifStickerKey,
                            gifStickerLabel = item.gifStickerLabel,
                            linkUrl = item.linkUrl,
                            linkLabel = item.linkLabel,
                            locationSticker = item.locationSticker,
                            mentionSticker = item.mentionSticker,
                            moodSticker = item.moodSticker
                        )
                    },
                    isOwnStory = first.authorId == currentUserId,
                    isViewed = viewedStories.contains("story_$handle")
                )
            }

        val combinedStories = (groupedRemoteStories + StarterShowcase.starterStories.map { story ->
            story.copy(isViewed = viewedStories.contains(story.id))
        }).distinctBy { it.authorHandle }

        val mappedHighlights = (ownHighlightItems + publicHighlightItems)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            .map { item ->
                val cachedSlides = highlightSlidesMap[item.id].orEmpty()
                val fallbackSlide = listOf(
                    StorySlide(
                        id = "${item.id}_cover",
                        imageKey = item.coverImageKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                        caption = item.title,
                        timeLabel = formatRelativeTime(item.createdAt),
                        createdAt = item.createdAt,
                        dateLabel = PixgramDateUtils.formatExplicitDate(item.createdAt)
                    )
                )
                StoryHighlight(
                    id = item.id,
                    authorId = item.authorId,
                    authorHandle = item.authorHandle,
                    title = item.title,
                    coverImageKey = item.coverImageKey.ifBlank {
                        cachedSlides.firstOrNull()?.imageKey ?: StarterShowcase.ASSET_COFFEE
                    },
                    slides = cachedSlides.ifEmpty { fallbackSlide },
                    isOwnHighlight = item.authorId == currentUserId
                )
            }

        val remoteNoteBubbles = (ownNoteItems + publicNotes)
            .distinctBy { it.id }
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            .map { item ->
                NoteBubble(
                    id = item.id,
                    authorId = item.authorId,
                    authorHandle = item.authorHandle,
                    authorName = item.authorName,
                    authorAvatarKey = item.authorAvatarKey.ifBlank { StarterShowcase.ASSET_COFFEE },
                    text = item.text,
                    emoji = item.emoji,
                    musicTitle = item.musicTitle,
                    musicArtist = item.musicArtist,
                    musicSource = item.musicSource,
                    musicExternalUrl = item.musicExternalUrl,
                    musicPreviewUrl = item.musicPreviewUrl,
                    musicArtworkKey = item.musicArtworkKey,
                    gifKey = item.gifKey,
                    gifLabel = item.gifLabel,
                    mediaKind = item.mediaKind,
                    mediaKey = item.mediaKey,
                    videoUrl = item.videoUrl,
                    visibility = item.visibility,
                    timeLabel = formatRelativeTime(item.updatedAt ?: item.createdAt),
                    isOwnNote = item.authorId == currentUserId
                )
            }
        val ownNoteBubble = remoteNoteBubbles.firstOrNull { it.isOwnNote }
        val mergedNotes = (remoteNoteBubbles + StarterShowcase.starterNotes)
            .distinctBy { it.authorHandle.lowercase() + "_" + it.id }

        val offlineFallback = if (collections.downloads.isEmpty()) {
            prefsStore.listOfflinePostBundles()
        } else {
            collections.downloads.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

        FeedUiState.Ready(
            feedPosts = allFeedPosts,
            shortsPosts = shorts,
            stories = combinedStories,
            profile = profile,
            bookmarks = collections.bookmarks.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            watchLater = collections.watchLater.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            downloads = offlineFallback,
            watchHistory = collections.watchHistory.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            searchHistory = collections.searchHistory.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            likedPostIds = likedIds,
            repostedTargetIds = repostedIds,
            subscriptions = subscriptions.sortedBy { it.creatorHandle },
            hasUnreadSubscriptions = subscriptions.any { it.hasUnread },
            userPosts = userPosts,
            importedSounds = collections.importedSounds,
            importedVideos = collections.importedVideos,
            userStories = ownStories.sortedByDescending { it.createdAt ?: Timestamp(0, 0) },
            storyHighlights = mappedHighlights,
            notes = mergedNotes,
            ownNote = ownNoteBubble,
            isPrivateAccount = isPrivateAccount,
            feedErrorMessage = feedError,
            feedErrorKind = effectiveErrorKind,
            shortsErrorReason = shortsErrorReason
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = FeedUiState.Loading
    )

    val activeComments: StateFlow<List<CommentItem>> = combine(
        _activeCommentsPostId,
        editorialCommentsFlow
    ) { postId, editorialComments ->
        postId to editorialComments
    }.flatMapLatest { (postId, editorialComments) ->
        if (postId == null) {
            flowOf(emptyList())
        } else if (postId.startsWith("starter_")) {
            val base = StarterShowcase.starterComments[postId].orEmpty()
            val mine = editorialComments.filter { it.postId == postId }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            flowOf(base + mine)
        } else {
            FlowErrorGuard(
                repository.observePostComments(postId).map { list ->
                    list.sortedBy { it.createdAt ?: Timestamp(0, 0) }
                },
                emptyList(),
                "comments"
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    fun selectTab(tab: PixgramTab) {
        _selectedTab.value = tab
        if (tab == PixgramTab.SUBSCRIPTIONS) {
            val state = uiState.value
            if (state is FeedUiState.Ready && state.hasUnreadSubscriptions) {
                viewModelScope.launch {
                    repository.markSubscriptionsRead(state.subscriptions)
                }
            }
        }
    }

    fun retryFeed() {
        refreshFeed(isDeviceOnline = true)
    }

    fun dismissFeedError() {
        val currentMessage = (uiState.value as? FeedUiState.Ready)?.feedErrorMessage
            ?: _manualFeedRefreshError.value
        _manualFeedRefreshError.value = null
        _manualFeedRefreshKind.value = null
        _manualFeedRefreshThrowable.value = null
        if (!currentMessage.isNullOrBlank()) {
            _dismissedFeedErrorSignature.value = currentMessage
        }
    }

    fun refreshFeed(isDeviceOnline: Boolean = true) {
        if (_isRefreshingFeed.value) return
        val hadPreviousError = _manualFeedRefreshError.value != null ||
            ((uiState.value as? FeedUiState.Ready)?.feedErrorMessage != null)
        _manualFeedRefreshError.value = null
        _manualFeedRefreshKind.value = null
        _manualFeedRefreshThrowable.value = null
        _dismissedFeedErrorSignature.value = null

        if (!isDeviceOnline) {
            val offlineException = UnknownHostException("offline")
            _manualFeedRefreshThrowable.value = offlineException
            _manualFeedRefreshKind.value = FeedRefreshFailureKind.OFFLINE
            _manualFeedRefreshError.value = formatFeedRefreshError(offlineException)
            return
        }

        _isRefreshingFeed.value = true
        viewModelScope.launch {
            try {
                val result = repository.refreshFeedFromServer(currentUserId)
                if (result.isSuccess) {
                    _feedRefreshTrigger.value = _feedRefreshTrigger.value + 1
                    if (hadPreviousError) {
                        _statusMessage.value = "Feed updated"
                    }
                } else {
                    val error = result.exceptionOrNull()
                    if (AuthManager.isSessionExpiredError(error)) {
                        _sessionExpiredMessage.value = AuthManager.SESSION_EXPIRED_MESSAGE
                    } else {
                        _manualFeedRefreshThrowable.value = error
                        _manualFeedRefreshKind.value = classifyFeedRefreshError(error)
                        _manualFeedRefreshError.value = formatFeedRefreshError(error)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isRefreshingFeed.value = false
            }
        }
    }

    fun setAccountPrivacy(isPrivate: Boolean) {
        _optimisticPrivacy.value = isPrivate
        prefsStore.setPrivateAccountEnabled(isPrivate)
        _statusMessage.value = if (isPrivate) {
            "Account set to Private"
        } else {
            "Account set to Public"
        }
        viewModelScope.launch {
            val res = repository.updateAccountPrivacy(isPrivate)
            _optimisticPrivacy.value = null
            if (res.isFailure) {
                (uiState.value as? FeedUiState.Ready)?.profile?.let { prof ->
                    prefsStore.setPrivateAccountEnabled(prof.isPrivateProfile())
                }
                recordWriteFailure(
                    res.exceptionOrNull(),
                    "Couldn't update account privacy"
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        _searchQuery.value = trimmed
        if (trimmed.isEmpty() || prefsStore.incognitoEnabled.value) return
        val firstMatchThumb = (uiState.value as? FeedUiState.Ready)
            ?.feedPosts
            ?.firstOrNull {
                it.authorHandle.contains(trimmed, ignoreCase = true) ||
                    it.authorName.contains(trimmed, ignoreCase = true) ||
                    it.caption.contains(trimmed, ignoreCase = true) ||
                    it.location.contains(trimmed, ignoreCase = true)
            }
            ?.imageKey
            ?: ""
        viewModelScope.launch {
            repository.addSearchHistory(trimmed, firstMatchThumb)
        }
    }

    fun deleteSearchHistory(entryId: String) {
        viewModelScope.launch {
            repository.deleteSearchHistoryEntry(entryId)
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _statusMessage.value = "Search history cleared"
        }
    }

    fun selectCreatorFilter(handle: String?) {
        _selectedCreatorFilter.value = if (_selectedCreatorFilter.value == handle) null else handle
    }

    fun openComments(postId: String?) {
        _activeCommentsPostId.value = postId
    }

    fun markStoryViewed(storyId: String) {
        _viewedStoryIds.value = _viewedStoryIds.value + storyId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleLike(post: FeedPost, forceLikeOnly: Boolean = false) {
        if (forceLikeOnly && post.isLiked) return
        viewModelScope.launch {
            val res = repository.toggleLike(
                postId = post.id,
                currentlyLiked = post.isLiked,
                isCommunityPost = post.isCommunityPost,
                currentLikesCount = post.likesCount
            )
            if (res.isFailure) {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update like")
            }
        }
    }

    fun toggleBookmark(post: FeedPost) {
        viewModelScope.launch {
            val res = repository.toggleBookmark(post)
            if (res.isSuccess) {
                _statusMessage.value = if (res.getOrDefault(false)) "Saved to Library" else "Removed from Saved"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update Saved")
            }
        }
    }

    fun toggleWatchLater(post: FeedPost) {
        viewModelScope.launch {
            val res = repository.toggleWatchLater(post)
            if (res.isSuccess) {
                _statusMessage.value = if (res.getOrDefault(false)) "Added to Watch later" else "Removed from Watch later"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update Watch later")
            }
        }
    }

    fun toggleDownloadOffline(post: FeedPost) {
        viewModelScope.launch {
            val res = repository.toggleDownloadOffline(post, prefsStore)
            if (res.isSuccess) {
                _statusMessage.value = if (res.getOrDefault(false)) "Downloaded for Offline viewing" else "Removed offline download"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update Downloads")
            }
        }
    }

    fun recordWatchHistory(post: FeedPost) {
        if (post.mediaType == PostItem.MEDIA_SHORT) {
            prefsStore.recordShortViewImpression(post.id)
        }
        if (prefsStore.incognitoEnabled.value) return
        viewModelScope.launch {
            repository.recordWatchHistory(post)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            val res = repository.clearWatchHistory()
            if (res.isSuccess) {
                _statusMessage.value = "Watch History cleared"
            }
        }
    }

    fun toggleSubscription(creatorHandle: String, creatorName: String, avatarKey: String, currentlySubscribed: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleSubscription(creatorHandle, creatorName, avatarKey, currentlySubscribed)
            if (res.isSuccess) {
                _statusMessage.value = if (res.getOrDefault(false)) "Subscribed to @$creatorHandle" else "Unsubscribed"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update subscription")
            }
        }
    }

    fun submitComment(
        post: FeedPost,
        text: String,
        gifKey: String = "",
        gifLabel: String = ""
    ) {
        val profile = (uiState.value as? FeedUiState.Ready)?.profile
        val handle = profile?.username ?: "pixgram_user"
        viewModelScope.launch {
            val res = repository.addComment(
                postId = post.id,
                isCommunityPost = post.isCommunityPost,
                currentCommentsCount = post.commentsCount,
                authorHandle = handle,
                text = text,
                gifKey = gifKey,
                gifLabel = gifLabel
            )
            if (res.isFailure) {
                recordWriteFailure(res.exceptionOrNull(), "Failed to post comment")
            }
        }
    }

    fun createPost(
        caption: String,
        location: String,
        mediaType: String,
        imageKey: String,
        videoUrl: String = "",
        externalSource: String = "",
        externalUrl: String = "",
        externalVideoId: String = "",
        soundTitle: String = "",
        soundAuthorHandle: String = "",
        soundSource: String = "",
        soundExternalUrl: String = "",
        soundPreviewUrl: String = "",
        soundArtworkUrl: String = "",
        filterPreset: String = "",
        effectPreset: String = "",
        overlayText: String = "",
        overlayTextStyle: String = "",
        overlaySticker: String = "",
        remixSourcePostId: String = "",
        remixAuthorHandle: String = "",
        mediaItems: List<PostMediaItem> = emptyList(),
        onComplete: (Boolean) -> Unit
    ) {
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username ?: "creator"
        val name = profile?.displayName ?: "Pixgram Creator"
        val avatar = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val postVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        val cappedItems = mediaItems.take(PostItem.MAX_CAROUSEL_ITEMS)
        viewModelScope.launch {
            val res = repository.createPost(
                authorHandle = handle,
                authorName = name,
                authorAvatarKey = avatar,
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
                visibility = postVisibility,
                mediaItems = cappedItems
            )
            if (res.isSuccess) {
                val createdPostId = res.getOrThrow()
                if (cappedItems.size > 1) {
                    _postMediaCache.value = _postMediaCache.value + (
                        createdPostId to cappedItems.mapIndexed { idx, item ->
                            item.copy(postId = createdPostId, authorId = currentUserId, orderIndex = idx)
                        }
                    )
                }
                _statusMessage.value = when {
                    cappedItems.size > 1 -> "Published post with ${cappedItems.size} items"
                    mediaType == PostItem.MEDIA_SHORT && remixAuthorHandle.isNotBlank() ->
                        "Remix Short published"
                    mediaType == PostItem.MEDIA_SHORT -> "Short published"
                    mediaType == PostItem.MEDIA_VIDEO -> "Video shared"
                    else -> "Post shared"
                }
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to share post")
                onComplete(false)
            }
        }
    }

    fun repostPost(
        post: FeedPost,
        extraCaption: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username ?: "creator"
        val name = profile?.displayName ?: "Pixgram Creator"
        val avatar = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val postVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        val origAuthor = post.repostOfAuthorHandle.ifBlank { post.authorHandle }
        val targetKind = post.resolveTargetRepostKind()
        val finalCaption = extraCaption.trim().ifBlank { post.caption }.take(500)
        viewModelScope.launch {
            val res = repository.repostMedia(
                targetId = post.id,
                targetKind = targetKind,
                originalAuthorHandle = origAuthor,
                reposterHandle = handle,
                reposterName = name,
                reposterAvatarKey = avatar,
                caption = finalCaption,
                location = post.location,
                mediaType = post.mediaType,
                imageKey = post.imageKey,
                videoUrl = post.videoUrl,
                externalSource = post.externalSource,
                externalUrl = post.externalUrl,
                externalVideoId = post.externalVideoId,
                soundTitle = post.soundTitle,
                soundAuthorHandle = post.soundAuthorHandle,
                soundSource = post.soundSource,
                soundExternalUrl = post.soundExternalUrl,
                soundPreviewUrl = post.soundPreviewUrl,
                soundArtworkUrl = post.soundArtworkUrl,
                filterPreset = post.filterPreset,
                effectPreset = post.effectPreset,
                overlayText = post.overlayText,
                overlayTextStyle = post.overlayTextStyle,
                overlaySticker = post.overlaySticker,
                visibility = postVisibility,
                mediaItems = post.mediaItems.take(PostItem.MAX_CAROUSEL_ITEMS),
                isRemoteCommunityPost = post.isCommunityPost
            )
            if (res.isSuccess) {
                val createdPostId = res.getOrThrow()
                if (post.mediaItems.size > 1) {
                    _postMediaCache.value = _postMediaCache.value + (
                        createdPostId to post.mediaItems.mapIndexed { idx, item ->
                            item.copy(postId = createdPostId, authorId = currentUserId, orderIndex = idx)
                        }
                    )
                }
                _statusMessage.value = "Reposted ${post.resolveRepostKindLabel()} from @$origAuthor"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to repost")
                onComplete(false)
            }
        }
    }

    fun repostStorySlide(
        slide: StorySlide,
        authorHandle: String,
        extraCaption: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username ?: "creator"
        val name = profile?.displayName ?: "Pixgram Creator"
        val avatar = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val postVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        val mediaType = if (slide.isVideo) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO
        val finalCaption = extraCaption.trim().ifBlank { slide.caption }.take(500)
        viewModelScope.launch {
            val res = repository.repostMedia(
                targetId = slide.id,
                targetKind = PostItem.REPOST_KIND_STORY,
                originalAuthorHandle = authorHandle.removePrefix("@"),
                reposterHandle = handle,
                reposterName = name,
                reposterAvatarKey = avatar,
                caption = finalCaption,
                location = slide.locationSticker,
                mediaType = mediaType,
                imageKey = slide.imageKey,
                videoUrl = slide.videoUrl,
                externalSource = slide.externalSource,
                externalUrl = slide.externalUrl,
                visibility = postVisibility,
                isRemoteCommunityPost = false
            )
            if (res.isSuccess) {
                _statusMessage.value = "Reposted Story from @${authorHandle.removePrefix("@")}"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to repost story")
                onComplete(false)
            }
        }
    }

    fun importYouTubeInput(input: String, autoSaveSingle: Boolean = true) {
        viewModelScope.launch {
            _isYouTubeLoading.value = true
            val res = youtubeRepository.resolveYouTubeInput(input)
            _isYouTubeLoading.value = false
            if (res.isFailure) {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not import YouTube video")
                return@launch
            }
            val items = res.getOrDefault(emptyList())
            _youtubeResults.value = items
            if (autoSaveSingle && items.size == 1) {
                saveYouTubeVideoToLibrary(items.first())
            } else if (items.isNotEmpty()) {
                _statusMessage.value = "Loaded ${items.size} YouTube videos"
            }
        }
    }

    fun searchYouTube(query: String) {
        viewModelScope.launch {
            _isYouTubeLoading.value = true
            val res = youtubeRepository.searchYouTube(query)
            _isYouTubeLoading.value = false
            if (res.isSuccess) {
                _youtubeResults.value = res.getOrDefault(emptyList())
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "YouTube search failed")
            }
        }
    }

    fun saveYouTubeVideoToLibrary(item: YouTubeVideoItem, onSaved: (ImportedVideoItem) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveImportedVideo(
                videoId = item.videoId,
                title = item.title,
                channelName = item.channelName,
                source = PostItem.SOURCE_YOUTUBE,
                watchUrl = item.watchUrl,
                thumbnailUrl = item.thumbnailUrl,
                isShort = item.isShort
            )
            if (res.isSuccess) {
                val id = res.getOrThrow()
                _statusMessage.value = "Imported \"${item.title}\" from YouTube"
                onSaved(
                    ImportedVideoItem(
                        id = id,
                        videoId = id,
                        title = item.title,
                        channelName = item.channelName,
                        source = PostItem.SOURCE_YOUTUBE,
                        watchUrl = item.watchUrl,
                        thumbnailUrl = item.thumbnailUrl,
                        isShort = item.isShort
                    )
                )
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to save YouTube video")
            }
        }
    }

    fun deleteImportedVideo(videoId: String) {
        viewModelScope.launch {
            val res = repository.deleteImportedVideo(videoId)
            if (res.isSuccess) {
                _statusMessage.value = "Removed imported video"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Could not remove video")
            }
        }
    }

    fun openYouTubeApp() {
        if (!youtubeRepository.openYouTubeApp()) {
            _statusMessage.value = "Could not open YouTube"
        }
    }

    fun openVideoInYouTube(watchUrl: String, videoId: String = "") {
        if (!youtubeRepository.openVideoInYouTube(watchUrl, videoId)) {
            _statusMessage.value = "Could not open YouTube link"
        }
    }

    fun importSocialInput(input: String, platform: SocialImportPlatform) {
        viewModelScope.launch {
            _isSocialImportLoading.value = true
            val res = socialImportRepository.resolveSocialInput(input, platform)
            _isSocialImportLoading.value = false
            if (res.isFailure) {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not import link")
                return@launch
            }
            val item = res.getOrThrow()
            _socialResolvedItem.value = item
            val saveRes = repository.saveImportedVideo(
                videoId = item.mediaId,
                title = item.title,
                channelName = item.creatorName,
                source = item.platform.sourceKey,
                watchUrl = item.canonicalUrl,
                thumbnailUrl = item.thumbnailUrl,
                isShort = item.isShortForm
            )
            if (saveRes.isSuccess) {
                _statusMessage.value = "Imported from ${item.platform.displayName}"
            } else {
                _statusMessage.value = formatWriteActionError(saveRes.exceptionOrNull(), "Saved preview ready to share")
            }
        }
    }

    fun clearSocialResolvedItem() {
        _socialResolvedItem.value = null
    }

    fun openSocialApp(platform: SocialImportPlatform) {
        if (!socialImportRepository.openPlatformApp(platform)) {
            _statusMessage.value = "Could not open ${platform.displayName}"
        }
    }

    fun startSpotifyOAuthIntent(): Result<Intent> {
        val res = spotifyRepository.startOAuthPkceIntent()
        if (res.isFailure) {
            _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not start Spotify sign-in")
        }
        return res
    }

    fun handleSpotifyCallback(uri: Uri) {
        viewModelScope.launch {
            _isSpotifyLoading.value = true
            val res = spotifyRepository.handleOAuthRedirect(uri)
            _isSpotifyLoading.value = false
            if (res.isSuccess) {
                _statusMessage.value = "Connected Spotify (${res.getOrNull()})"
                loadSpotifySavedTracks()
                loadSpotifyPlaylists()
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Spotify sign-in failed")
            }
        }
    }

    fun disconnectSpotify() {
        spotifyRepository.disconnectSpotify()
        _spotifyTracks.value = emptyList()
        _spotifyPlaylists.value = emptyList()
        _statusMessage.value = "Disconnected Spotify"
    }

    fun loadSpotifySavedTracks() {
        viewModelScope.launch {
            _isSpotifyLoading.value = true
            val res = spotifyRepository.fetchSavedTracks()
            _isSpotifyLoading.value = false
            if (res.isSuccess) {
                _spotifyTracks.value = res.getOrDefault(emptyList())
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not load Spotify tracks")
            }
        }
    }

    fun loadSpotifyPlaylists() {
        viewModelScope.launch {
            val res = spotifyRepository.fetchUserPlaylists()
            if (res.isSuccess) {
                _spotifyPlaylists.value = res.getOrDefault(emptyList())
            }
        }
    }

    fun loadSpotifyPlaylistTracks(playlistId: String) {
        viewModelScope.launch {
            _isSpotifyLoading.value = true
            val res = spotifyRepository.fetchPlaylistTracks(playlistId)
            _isSpotifyLoading.value = false
            if (res.isSuccess) {
                _spotifyTracks.value = res.getOrDefault(emptyList())
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not load playlist")
            }
        }
    }

    fun searchSpotifyTracks(query: String) {
        viewModelScope.launch {
            _isSpotifyLoading.value = true
            val res = spotifyRepository.searchSpotifyCatalog(query)
            _isSpotifyLoading.value = false
            if (res.isSuccess) {
                _spotifyTracks.value = res.getOrDefault(emptyList())
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Spotify search failed")
            }
        }
    }

    fun importSpotifyLink(url: String, onImported: (ImportedSoundItem) -> Unit = {}) {
        viewModelScope.launch {
            _isSpotifyLoading.value = true
            val resolved = spotifyRepository.resolveSpotifyLink(url)
            _isSpotifyLoading.value = false
            if (resolved.isFailure) {
                _statusMessage.value = formatWriteActionError(resolved.exceptionOrNull(), "Could not import Spotify link")
                return@launch
            }
            val track = resolved.getOrThrow()
            saveSpotifyTrackToLibrary(track, onImported)
        }
    }

    fun saveSpotifyTrackToLibrary(track: SpotifyTrackItem, onSaved: (ImportedSoundItem) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.saveImportedSound(
                soundId = track.id,
                title = track.title,
                artistName = track.artistName,
                source = PostItem.SOUND_SPOTIFY,
                externalUrl = track.spotifyUrl,
                previewUrl = track.previewUrl,
                artworkKey = track.artworkUrl.ifBlank { StarterShowcase.ASSET_NEON },
                durationMs = track.durationMs
            )
            if (res.isSuccess) {
                val id = res.getOrThrow()
                _statusMessage.value = "Imported \"${track.title}\" from Spotify"
                onSaved(
                    ImportedSoundItem(
                        id = id,
                        soundId = id,
                        title = track.title,
                        artistName = track.artistName,
                        source = PostItem.SOUND_SPOTIFY,
                        externalUrl = track.spotifyUrl,
                        previewUrl = track.previewUrl,
                        artworkKey = track.artworkUrl.ifBlank { StarterShowcase.ASSET_NEON },
                        durationMs = track.durationMs
                    )
                )
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Failed to save Spotify track")
            }
        }
    }

    fun saveLocalAudioToLibrary(
        title: String,
        uriString: String,
        onSaved: (ImportedSoundItem) -> Unit = {}
    ) {
        viewModelScope.launch {
            val profile = (uiState.value as? FeedUiState.Ready)?.profile
            val artist = profile?.username ?: "creator"
            val soundId = "aud_${System.currentTimeMillis()}"
            val res = repository.saveImportedSound(
                soundId = soundId,
                title = title.ifBlank { "Original Audio Clip" },
                artistName = artist,
                source = PostItem.SOUND_AUDIO,
                externalUrl = "",
                previewUrl = uriString.take(300),
                artworkKey = profile?.avatarKey?.ifBlank { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE,
                durationMs = 0L
            )
            if (res.isSuccess) {
                val id = res.getOrThrow()
                _statusMessage.value = "Saved audio to Original Sound library"
                onSaved(
                    ImportedSoundItem(
                        id = id,
                        soundId = id,
                        title = title.ifBlank { "Original Audio Clip" },
                        artistName = artist,
                        source = PostItem.SOUND_AUDIO,
                        externalUrl = "",
                        previewUrl = uriString.take(300),
                        artworkKey = profile?.avatarKey?.ifBlank { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE,
                        durationMs = 0L
                    )
                )
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Failed to save audio clip")
            }
        }
    }

    fun deleteImportedSound(soundId: String) {
        viewModelScope.launch {
            val res = repository.deleteImportedSound(soundId)
            if (res.isSuccess) {
                _statusMessage.value = "Removed sound from library"
            } else {
                _statusMessage.value = formatWriteActionError(res.exceptionOrNull(), "Could not remove sound")
            }
        }
    }

    fun createStory(
        imageKey: String,
        caption: String,
        mediaKind: String = PostItem.MEDIA_PHOTO,
        videoUrl: String = "",
        externalSource: String = "",
        externalUrl: String = "",
        stickers: StoryStickersDraft = StoryStickersDraft(),
        onComplete: (Boolean) -> Unit
    ) {
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username ?: "creator"
        val avatar = profile?.avatarKey?.ifEmpty { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val storyVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        viewModelScope.launch {
            val res = repository.createStory(
                authorHandle = handle,
                authorAvatarKey = avatar,
                imageKey = imageKey,
                caption = caption,
                visibility = storyVisibility,
                mediaKind = mediaKind,
                videoUrl = videoUrl,
                externalSource = externalSource,
                externalUrl = externalUrl,
                stickers = stickers
            )
            if (res.isSuccess) {
                _statusMessage.value = if (mediaKind == PostItem.MEDIA_VIDEO) {
                    "Added video to your story"
                } else {
                    "Added to your story"
                }
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to add story")
                onComplete(false)
            }
        }
    }

    fun loadStoryDetails(slide: StorySlide) {
        if (PixgramDateUtils.isLocalOnlyStorySlideId(slide.id)) {
            return
        }
        viewModelScope.launch {
            if (slide.hasPollSticker && !_userPollVotes.value.containsKey(slide.id)) {
                val existingVote = repository.fetchMyStoryPollVote(slide.id)
                if (existingVote != null) {
                    _userPollVotes.value = _userPollVotes.value + (slide.id to existingVote)
                }
            }
            if (slide.hasQuestionSticker) {
                val answers = repository.fetchStoryQuestionAnswers(slide.id, slide.authorId)
                _storyQuestionAnswers.value = _storyQuestionAnswers.value + (slide.id to answers)
            }
        }
    }

    fun voteOnStoryPoll(slide: StorySlide, option: String) {
        if (!slide.hasPollSticker || _userPollVotes.value.containsKey(slide.id)) return
        val cleanOption = if (option == "B") "B" else "A"
        val isLocalOnlySlide = PixgramDateUtils.isLocalOnlyStorySlideId(slide.id)
        _userPollVotes.value = _userPollVotes.value + (slide.id to cleanOption)
        if (isLocalOnlySlide) {
            val currentAdj = _localPollCountAdjustments.value[slide.id] ?: (0L to 0L)
            val nextAdj = if (cleanOption == "A") {
                (currentAdj.first + 1L) to currentAdj.second
            } else {
                currentAdj.first to (currentAdj.second + 1L)
            }
            _localPollCountAdjustments.value = _localPollCountAdjustments.value + (slide.id to nextAdj)
            return
        }
        viewModelScope.launch {
            val res = repository.voteOnStoryPoll(slide.id, cleanOption)
            if (res.isSuccess) {
                val recorded = res.getOrDefault(cleanOption)
                _userPollVotes.value = _userPollVotes.value + (slide.id to recorded)
            } else {
                _userPollVotes.value = _userPollVotes.value - slide.id
                recordWriteFailure(res.exceptionOrNull(), "Couldn't submit vote")
            }
        }
    }

    fun submitStoryQuestionAnswer(
        slide: StorySlide,
        answerText: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanText = answerText.trim().take(200)
        if (!slide.hasQuestionSticker || cleanText.isEmpty()) {
            onComplete(false)
            return
        }
        val profile = (uiState.value as? FeedUiState.Ready)?.profile
        val responderHandle = profile?.username ?: "pixgram_user"
        val isLocalOnlySlide = PixgramDateUtils.isLocalOnlyStorySlideId(slide.id)
        if (isLocalOnlySlide) {
            val localItem = StoryQuestionAnswerItem(
                id = "local_${System.currentTimeMillis()}",
                storyId = slide.id,
                storyAuthorId = slide.authorId,
                responderId = currentUserId,
                responderHandle = responderHandle,
                answerText = cleanText
            )
            val existing = _storyQuestionAnswers.value[slide.id].orEmpty()
            _storyQuestionAnswers.value = _storyQuestionAnswers.value + (slide.id to (listOf(localItem) + existing))
            _statusMessage.value = "Reply sent"
            onComplete(true)
            return
        }
        viewModelScope.launch {
            val res = repository.submitStoryQuestionAnswer(
                storyId = slide.id,
                storyAuthorId = slide.authorId,
                responderHandle = responderHandle,
                answerText = cleanText
            )
            if (res.isSuccess) {
                val created = res.getOrThrow()
                val existing = _storyQuestionAnswers.value[slide.id].orEmpty()
                _storyQuestionAnswers.value = _storyQuestionAnswers.value + (slide.id to (listOf(created) + existing))
                _statusMessage.value = "Reply sent"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't send reply")
                onComplete(false)
            }
        }
    }

    fun saveStoryToHighlight(
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slide: StorySlide,
        onComplete: (Boolean) -> Unit = {}
    ) = saveStoriesToHighlight(
        highlightId = highlightId,
        title = title,
        coverImageKey = coverImageKey,
        slides = listOf(slide),
        onComplete = onComplete
    )

    fun saveStoriesToHighlight(
        highlightId: String?,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cappedSlides = slides.take(50)
        if (cappedSlides.isEmpty()) {
            onComplete(false)
            return
        }
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username ?: "creator"
        val highlightVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        viewModelScope.launch {
            if (highlightId.isNullOrBlank()) {
                val res = repository.createStoryHighlightWithSlides(
                    authorHandle = handle,
                    title = title,
                    coverImageKey = coverImageKey,
                    slides = cappedSlides,
                    visibility = highlightVisibility
                )
                if (res.isSuccess) {
                    val createdId = res.getOrThrow()
                    _highlightSlidesCache.value = _highlightSlidesCache.value + (createdId to cappedSlides)
                    _statusMessage.value = if (cappedSlides.size > 1) {
                        "Saved ${cappedSlides.size} stories to \"${title.trim().ifBlank { "Highlights" }}\""
                    } else {
                        "Saved highlight \"${title.trim().ifBlank { "Highlights" }}\""
                    }
                    onComplete(true)
                } else {
                    recordWriteFailure(res.exceptionOrNull(), "Couldn't save highlight")
                    onComplete(false)
                }
            } else {
                val currentCount = maxOf(
                    _highlightSlidesCache.value[highlightId].orEmpty().size,
                    readyState?.storyHighlights?.firstOrNull { it.id == highlightId }?.slides?.size ?: 0
                )
                val res = repository.addSlidesToStoryHighlight(
                    highlightId = highlightId,
                    currentSlidesCount = currentCount,
                    slides = cappedSlides,
                    newCoverImageKey = coverImageKey.takeIf { it.isNotBlank() },
                    visibility = highlightVisibility
                )
                if (res.isSuccess) {
                    val current = _highlightSlidesCache.value[highlightId].orEmpty()
                    _highlightSlidesCache.value = _highlightSlidesCache.value + (highlightId to (current + cappedSlides))
                    _statusMessage.value = if (cappedSlides.size > 1) {
                        "Added ${cappedSlides.size} stories to highlight"
                    } else {
                        "Added story to highlight"
                    }
                    onComplete(true)
                } else {
                    recordWriteFailure(res.exceptionOrNull(), "Couldn't add to highlight")
                    onComplete(false)
                }
            }
        }
    }

    fun updateHighlightCover(
        highlightId: String,
        newCoverImageKey: String,
        newTitle: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.updateStoryHighlightCover(
                highlightId = highlightId,
                newCoverImageKey = newCoverImageKey,
                newTitle = newTitle
            )
            if (res.isSuccess) {
                _statusMessage.value = "Highlight cover updated"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't update cover")
                onComplete(false)
            }
        }
    }

    fun deleteHighlight(highlightId: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteStoryHighlight(highlightId)
            if (res.isSuccess) {
                _highlightSlidesCache.value = _highlightSlidesCache.value - highlightId
                _statusMessage.value = "Highlight removed"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't remove highlight")
                onComplete(false)
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = repository.deletePost(postId)
            if (res.isSuccess) {
                _statusMessage.value = "Post deleted"
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't delete post")
            }
        }
    }

    fun saveNote(
        draft: NoteDraft,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val clean = sanitizeNoteDraft(draft)
        if (!clean.hasContent) {
            _statusMessage.value = "Add text, emoji, music, GIF, photo, or video to share a Note"
            onComplete(false)
            return
        }
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        val handle = profile?.username?.ifBlank { "creator" } ?: "creator"
        val displayName = profile?.displayName?.ifBlank { handle } ?: "Pixgram Creator"
        val avatarKey = profile?.avatarKey?.ifBlank { StarterShowcase.ASSET_COFFEE } ?: StarterShowcase.ASSET_COFFEE
        val noteVisibility = if (readyState?.isPrivateAccount == true) {
            PostItem.VISIBILITY_PRIVATE
        } else {
            PostItem.VISIBILITY_PUBLIC
        }
        viewModelScope.launch {
            val res = repository.upsertNote(
                authorHandle = handle,
                authorName = displayName,
                authorAvatarKey = avatarKey,
                draft = clean,
                visibility = noteVisibility
            )
            if (res.isSuccess) {
                _statusMessage.value = "Note shared"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't share Note")
                onComplete(false)
            }
        }
    }

    fun deleteOwnNote(onComplete: (Boolean) -> Unit = {}) {
        val ownNoteId = (uiState.value as? FeedUiState.Ready)?.ownNote?.id
        viewModelScope.launch {
            val res = repository.deleteNote(ownNoteId)
            if (res.isSuccess) {
                _statusMessage.value = "Note deleted"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Couldn't delete Note")
                onComplete(false)
            }
        }
    }

    fun applyMar10ProfileBanner(onComplete: (Boolean) -> Unit = {}) {
        val readyState = uiState.value as? FeedUiState.Ready
        val profile = readyState?.profile
        updateProfile(
            username = profile?.username?.ifBlank { "creator" } ?: "creator",
            displayName = profile?.displayName?.ifBlank { "Pixgram Creator" } ?: "Pixgram Creator",
            bio = profile?.bio ?: "Visual storyteller on Pixgram",
            bannerImageKey = StarterShowcase.ASSET_MAR10_BANNER,
            onComplete = { ok ->
                if (ok) {
                    _statusMessage.value = "MAR10 Day profile banner applied!"
                }
                onComplete(ok)
            }
        )
    }

    fun updateProfile(
        username: String,
        displayName: String,
        bio: String,
        avatarKey: String? = null,
        avatarCaption: String? = null,
        bannerImageKey: String? = null,
        clearBannerImage: Boolean = false,
        email: String? = null,
        profileLinks: List<ProfileLinkItem>? = null,
        profileMusicTitle: String? = null,
        profileMusicArtist: String? = null,
        profileMusicSource: String? = null,
        profileMusicExternalUrl: String? = null,
        profileMusicPreviewUrl: String? = null,
        profileMusicArtworkKey: String? = null,
        clearProfileMusic: Boolean = false,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.updateUserProfile(
                username = username,
                displayName = displayName,
                bio = bio,
                avatarKey = avatarKey,
                avatarCaption = avatarCaption,
                bannerImageKey = bannerImageKey,
                clearBannerImage = clearBannerImage,
                email = email,
                profileLinks = profileLinks,
                profileMusicTitle = profileMusicTitle,
                profileMusicArtist = profileMusicArtist,
                profileMusicSource = profileMusicSource,
                profileMusicExternalUrl = profileMusicExternalUrl,
                profileMusicPreviewUrl = profileMusicPreviewUrl,
                profileMusicArtworkKey = profileMusicArtworkKey,
                clearProfileMusic = clearProfileMusic
            )
            if (res.isSuccess) {
                _statusMessage.value = "Profile updated"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to update profile")
                onComplete(false)
            }
        }
    }

    fun applySignUpProfile(
        fullName: String,
        username: String,
        dateOfBirth: String,
        email: String,
        onComplete: (Boolean) -> Unit
    ) {
        prefsStore.saveDateOfBirthForAccount(email, dateOfBirth)
        prefsStore.saveDateOfBirthForAccount(username, dateOfBirth)
        val existingBio = (uiState.value as? FeedUiState.Ready)?.profile?.bio ?: "Visual storyteller on Pixgram"
        updateProfile(
            username = username,
            displayName = fullName,
            bio = existingBio,
            email = email,
            onComplete = { ok ->
                if (ok) {
                    _statusMessage.value = "Account @$username created"
                }
                onComplete(ok)
            }
        )
    }

    fun clearSessionExpiredMessage() {
        _sessionExpiredMessage.value = null
    }

    private fun recordWriteFailure(error: Throwable?, fallback: String) {
        if (AuthManager.isSessionExpiredError(error)) {
            _sessionExpiredMessage.value = AuthManager.SESSION_EXPIRED_MESSAGE
        }
        _statusMessage.value = formatWriteActionError(error, fallback)
    }

    fun updatePostCaption(postId: String, caption: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.updatePostCaption(postId, caption)
            if (res.isSuccess) {
                _statusMessage.value = "Image caption updated"
                onComplete(true)
            } else {
                recordWriteFailure(res.exceptionOrNull(), "Failed to update caption")
                onComplete(false)
            }
        }
    }

    private fun formatRelativeTime(timestamp: Timestamp?): String {
        if (timestamp == null) return "Just now"
        val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
        val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val days = TimeUnit.MILLISECONDS.toDays(diffMs)
        return when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m"
            hours < 24 -> "${hours}h"
            else -> "${days}d"
        }
    }

    private companion object {
        const val TAG = "PixgramVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
