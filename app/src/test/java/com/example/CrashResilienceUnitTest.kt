package com.example

import com.example.auth.AuthManager
import com.example.data.StarterShowcase
import com.example.data.local.AccountPreferencesStore
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.data.repository.PixgramRepository
import com.example.ui.FeedRefreshFailureKind
import com.example.ui.FeedUiState
import com.example.ui.PixgramTab
import com.example.ui.classifyFeedRefreshError
import com.example.ui.components.PhotoSourceKind
import com.example.ui.components.VideoSourceKind
import com.example.ui.components.buildCandidateLocalVideoPaths
import com.example.ui.components.classifyPhotoSource
import com.example.ui.components.classifyVideoSource
import com.example.ui.components.formatCount
import com.example.ui.components.isDirectPlayableVideoUri
import com.example.ui.components.isExternalSocialPageUrl
import com.example.ui.components.liquidGlassBottomClearanceDp
import com.example.ui.components.liquidGlassTabIndex
import com.example.ui.formatFeedRefreshError
import com.example.ui.screens.GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL
import com.example.ui.screens.GOOGLE_ACCOUNT_YOUTUBE_HELP_URL
import com.example.ui.screens.GOOGLE_DISABLED_ACCOUNT_HELP_URL
import com.example.ui.screens.SearchDetectedPlatform
import com.example.ui.screens.SearchFilterEngine
import com.example.ui.screens.isAllowedSupportWebUrl
import androidx.credentials.exceptions.NoCredentialException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class CrashResilienceUnitTest {

    @Test
    fun sanitizeHandle_handlesEmptySpecialCharsAndLongInputs() {
        assertEquals("creator_01", PixgramRepository.sanitizeHandle(""))
        assertEquals("creator_01", PixgramRepository.sanitizeHandle("!!!"))
        assertEquals("alex_studio", PixgramRepository.sanitizeHandle("Alex Studio!!"))
        assertEquals(30, PixgramRepository.sanitizeHandle("a".repeat(60)).length)
    }

    @Test
    fun starterShowcase_collectionsHaveUniqueLazyKeys() {
        val postIds = StarterShowcase.starterPosts.map { it.id }
        assertEquals(postIds.size, postIds.toSet().size)

        val creatorHandles = StarterShowcase.creators.map { it.handle }
        assertEquals(creatorHandles.size, creatorHandles.toSet().size)

        val soundTitles = StarterShowcase.featuredSounds.map { it.title }
        assertEquals(soundTitles.size, soundTitles.toSet().size)

        val storyIds = StarterShowcase.starterStories.map { it.id }
        assertEquals(storyIds.size, storyIds.toSet().size)

        val archivedStoryIds = StarterShowcase.monthlyArchivedStoriesFor("test_user", "").map { it.id }
        assertEquals(archivedStoryIds.size, archivedStoryIds.toSet().size)
    }

    @Test
    fun formatCount_usesLocaleSafeAbbreviations() {
        assertEquals("42", formatCount(42))
        assertEquals("1.5K", formatCount(1_500))
        assertEquals("2.5M", formatCount(2_500_000))
    }

    @Test
    fun postItem_maxCarouselLimitIs100() {
        assertEquals(100, PostItem.MAX_CAROUSEL_ITEMS)
        assertTrue(StarterShowcase.ASSET_COFFEE.isNotBlank())
    }

    @Test
    fun supportWebUrl_onlyAllowsHttpsUrls() {
        assertEquals("https://support.google.com/accounts/answer/40039?hl=en&p=youtube", GOOGLE_ACCOUNT_YOUTUBE_HELP_URL)
        assertTrue(isAllowedSupportWebUrl(GOOGLE_ACCOUNT_YOUTUBE_HELP_URL))
        assertTrue(isAllowedSupportWebUrl("  HTTPS://support.google.com/youtube  "))
        assertFalse(isAllowedSupportWebUrl(""))
        assertFalse(isAllowedSupportWebUrl("javascript:alert(1)"))
        assertFalse(isAllowedSupportWebUrl("file:///etc/passwd"))
        assertFalse(isAllowedSupportWebUrl("http://example.com"))
    }

    @Test
    fun formatSignInError_providesActionableGuidance() {
        val somethingWrongMsg = AuthManager.formatSignInError(IllegalStateException("Something went wrong. Please try again."))
        assertTrue(somethingWrongMsg.contains("Google Account Help"))
        assertTrue(somethingWrongMsg.contains("try again", ignoreCase = true))

        val noCredMsg = AuthManager.formatSignInError(NoCredentialException("None found"))
        assertTrue(noCredMsg.contains("try again", ignoreCase = true))

        val networkMsg = AuthManager.formatSignInError(RuntimeException("A network error occurred"))
        assertTrue(networkMsg.contains("Network error"))
    }

    @Test
    fun feedUiState_readySupportsNonBlockingOfflineNotice() {
        val ready = FeedUiState.Ready(
            feedPosts = StarterShowcase.starterPosts,
            shortsPosts = emptyList(),
            stories = StarterShowcase.starterStories,
            profile = null,
            bookmarks = emptyList(),
            watchLater = emptyList(),
            downloads = emptyList(),
            watchHistory = emptyList(),
            searchHistory = emptyList(),
            likedPostIds = emptySet(),
            subscriptions = emptyList(),
            hasUnreadSubscriptions = false,
            userPosts = emptyList(),
            feedErrorMessage = "Cloud feed unavailable"
        )
        assertEquals("Cloud feed unavailable", ready.feedErrorMessage)
        assertEquals(StarterShowcase.starterPosts.size, ready.feedPosts.size)
        assertTrue(PixgramTab.entries.contains(PixgramTab.LIBRARY))

        val cleanReady = ready.copy(feedErrorMessage = null)
        assertNull(cleanReady.feedErrorMessage)
        assertFalse(cleanReady.isPrivateAccount)
    }

    @Test
    fun userProfile_accountPrivacyHelpersWorkForPublicAndPrivate() {
        val defaultProfile = UserProfile(userId = "u1", username = "alice", displayName = "Alice")
        assertEquals(PostItem.VISIBILITY_PUBLIC, defaultProfile.accountPrivacy)
        assertFalse(defaultProfile.isPrivateProfile())

        val privateProfile = defaultProfile.copy(accountPrivacy = PostItem.VISIBILITY_PRIVATE)
        assertTrue(privateProfile.isPrivateProfile())

        val readyPrivate = FeedUiState.Ready(
            feedPosts = emptyList(),
            shortsPosts = emptyList(),
            stories = emptyList(),
            profile = privateProfile,
            bookmarks = emptyList(),
            watchLater = emptyList(),
            downloads = emptyList(),
            watchHistory = emptyList(),
            searchHistory = emptyList(),
            likedPostIds = emptySet(),
            subscriptions = emptyList(),
            hasUnreadSubscriptions = false,
            userPosts = emptyList(),
            isPrivateAccount = privateProfile.isPrivateProfile()
        )
        assertTrue(readyPrivate.isPrivateAccount)
    }

    @Test
    fun videoSourceClassification_handlesLocalDirectAndExternalLinksSafely() {
        assertTrue(isDirectPlayableVideoUri("file:///data/user/0/com.example/files/pixgram_videos/vid_1.mp4"))
        assertTrue(isDirectPlayableVideoUri("content://media/external/video/media/42"))
        assertTrue(isDirectPlayableVideoUri("https://cdn.example.com/clips/intro.mp4"))
        assertFalse(isDirectPlayableVideoUri(""))
        assertFalse(isDirectPlayableVideoUri("   "))

        assertTrue(isExternalSocialPageUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(isExternalSocialPageUrl("https://www.instagram.com/reel/ABC123/"))
        assertTrue(isExternalSocialPageUrl("https://www.tiktok.com/@creator/video/123"))
        assertFalse(isExternalSocialPageUrl("https://cdn.example.com/reel.mp4"))
        assertFalse(isDirectPlayableVideoUri("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))

        val youtubeResolved = classifyVideoSource("https://youtu.be/abc123")
        assertEquals(VideoSourceKind.EXTERNAL_PAGE_ONLY, youtubeResolved.kind)
        assertEquals("https://youtu.be/abc123", youtubeResolved.externalUrl)

        val missingResolved = classifyVideoSource("")
        assertEquals(VideoSourceKind.UNAVAILABLE, missingResolved.kind)

        val localResolved = classifyVideoSource("file:///data/user/0/app/files/pixgram_videos/a.mp4")
        assertEquals(VideoSourceKind.DIRECT_STREAM_OR_LOCAL, localResolved.kind)
    }

    @Test
    fun photoSourceClassification_identifiesAssetsBase64UrisAndUnavailable() {
        assertEquals(PhotoSourceKind.STARTER_ASSET, classifyPhotoSource(StarterShowcase.ASSET_COFFEE))
        assertEquals(PhotoSourceKind.BASE64_DATA_URI, classifyPhotoSource("data:image/jpeg;base64,/9j/4AAQ"))
        assertEquals(PhotoSourceKind.URI_OR_PATH, classifyPhotoSource("https://example.com/photo.jpg"))
        assertEquals(PhotoSourceKind.URI_OR_PATH, classifyPhotoSource("content://media/external/images/media/1"))
        assertEquals(PhotoSourceKind.URI_OR_PATH, classifyPhotoSource("file:///data/user/0/com.example/files/a.jpg"))
        assertEquals(PhotoSourceKind.URI_OR_PATH, classifyPhotoSource("/data/user/0/com.example/files/a.jpg"))
        assertEquals(PhotoSourceKind.UNAVAILABLE, classifyPhotoSource(""))
        assertEquals(PhotoSourceKind.UNAVAILABLE, classifyPhotoSource("   "))
        assertEquals(PhotoSourceKind.UNAVAILABLE, classifyPhotoSource("invalid-asset-key"))
    }

    @Test
    fun disabledAccountDetection_classifiesFirebaseAndTermsViolations() {
        val codeError = RuntimeException("ERROR_USER_DISABLED: User account disabled")
        val termsError = IllegalStateException("Your account has been disabled for violating our terms.")
        val wrappedCause = IllegalStateException("Auth failed", RuntimeException("USER_DISABLED"))

        assertTrue(AuthManager.isAccountDisabledError(codeError))
        assertTrue(AuthManager.isAccountDisabledError(termsError))
        assertTrue(AuthManager.isAccountDisabledError(wrappedCause))

        val classified = AuthManager.classifySignInError(termsError)
        assertTrue(classified.isAccountDisabled)
        assertTrue(classified.message.contains("violating our terms", ignoreCase = true))
        assertTrue(classified.message.contains("restore your account", ignoreCase = true))

        val unrelatedError = IllegalStateException("ERROR_USER_NOT_FOUND: No user record")
        assertFalse(AuthManager.isAccountDisabledError(unrelatedError))
        assertFalse(AuthManager.classifySignInError(NoCredentialException("None")).isAccountDisabled)
        assertTrue(isAllowedSupportWebUrl(GOOGLE_DISABLED_ACCOUNT_HELP_URL))
    }

    @Test
    fun accountAppealValidation_checksIdentifierDetailsAndTicketFormat() {
        assertNotNull(AccountPreferencesStore.validateAppealSubmission("", "Flagged by mistake"))
        assertNotNull(AccountPreferencesStore.validateAppealSubmission("alex@example.com", "short"))
        assertNull(
            AccountPreferencesStore.validateAppealSubmission(
                "alex@example.com",
                "My account was flagged by mistake after switching devices."
            )
        )
        val ticket = AccountPreferencesStore.generateAppealTicketId(1_765_432_198L)
        assertTrue(ticket.startsWith("PG-RST-"))
        assertEquals(13, ticket.length)
    }

    @Test
    fun suspensionCountdownAndFormatting_computesThirtyDayWindowAccurately() {
        val suspendedAt = 1_700_000_000_000L
        assertEquals(30, AccountPreferencesStore.computeRemainingAppealDays(suspendedAt, suspendedAt))
        assertEquals(
            20,
            AccountPreferencesStore.computeRemainingAppealDays(
                suspendedAt,
                suspendedAt + 10L * 86_400_000L
            )
        )
        assertEquals(
            0,
            AccountPreferencesStore.computeRemainingAppealDays(
                suspendedAt,
                suspendedAt + 45L * 86_400_000L
            )
        )
        assertTrue(AccountPreferencesStore.formatSuspensionDate(suspendedAt).isNotBlank())
        assertTrue(
            AuthManager.isAccountDisabledError(
                IllegalStateException("We suspended your account because it doesn't follow our Community Guidelines.")
            )
        )
    }

    @Test
    fun liquidGlassNavigationBar_mapsAllTabsAndClearanceCleanly() {
        assertEquals(5, PixgramTab.entries.size)
        assertEquals(0, liquidGlassTabIndex(PixgramTab.HOME))
        assertEquals(1, liquidGlassTabIndex(PixgramTab.SHORTS))
        assertEquals(2, liquidGlassTabIndex(PixgramTab.SUBSCRIPTIONS))
        assertEquals(3, liquidGlassTabIndex(PixgramTab.NOTIFICATIONS))
        assertEquals(4, liquidGlassTabIndex(PixgramTab.LIBRARY))
        assertEquals(96, liquidGlassBottomClearanceDp(true))
        assertEquals(0, liquidGlassBottomClearanceDp(false))
    }

    @Test
    fun sessionExpired_classificationAndTimestampHelpers() {
        val tokenExpired = IllegalStateException("ERROR_USER_TOKEN_EXPIRED: Token is no longer valid")
        val promptExpired = RuntimeException("Session Expired: Please log in again.")
        val wrappedExpired = IllegalStateException("Auth error", RuntimeException("ERROR_INVALID_USER_TOKEN"))

        assertTrue(AuthManager.isSessionExpiredError(tokenExpired))
        assertTrue(AuthManager.isSessionExpiredError(promptExpired))
        assertTrue(AuthManager.isSessionExpiredError(wrappedExpired))

        val classified = AuthManager.classifySignInError(tokenExpired)
        assertTrue(classified.isSessionExpired)
        assertFalse(classified.isAccountDisabled)
        assertEquals("Please log in again.", classified.message)

        // Disabled account errors remain classified as disabled, not session expired
        val disabled = IllegalStateException("Your account has been disabled for violating our terms.")
        assertFalse(AuthManager.isSessionExpiredError(disabled))
        assertTrue(AuthManager.classifySignInError(disabled).isAccountDisabled)

        val baseTime = 1_700_000_000_000L
        assertFalse(AccountPreferencesStore.isSessionTimestampExpired(baseTime, baseTime + 60_000L))
        assertTrue(
            AccountPreferencesStore.isSessionTimestampExpired(
                baseTime,
                baseTime + AccountPreferencesStore.SESSION_MAX_AGE_MS
            )
        )
    }

    @Test
    fun loginDeviceFormatting_formatsDeviceModelsAndActivity() {
        assertEquals("Google Pixel 8", AccountPreferencesStore.formatAndroidDeviceModel("google", "Pixel 8"))
        assertEquals("Samsung SM-S928U", AccountPreferencesStore.formatAndroidDeviceModel("samsung", "Samsung SM-S928U"))
        assertEquals("Android Device", AccountPreferencesStore.formatAndroidDeviceModel("", ""))
        val now = 1_700_000_000_000L
        assertEquals("Active recently", AccountPreferencesStore.formatRelativeDeviceActivity(now - 30_000L, now))
        assertEquals("15m ago", AccountPreferencesStore.formatRelativeDeviceActivity(now - 15 * 60_000L, now))
        assertEquals("3h ago", AccountPreferencesStore.formatRelativeDeviceActivity(now - 3 * 3_600_000L, now))
        assertEquals("2d ago", AccountPreferencesStore.formatRelativeDeviceActivity(now - 2 * 86_400_000L, now))
    }

    @Test
    fun localVideoCandidatePaths_resolvesEncodedAndMigratedAppPaths() {
        val candidates = buildCandidateLocalVideoPaths(
            rawUriOrPath = "file:///data/user/0/old.pkg/files/pixgram_videos/clip%20one.mp4",
            filesDirPath = "/data/user/10/com.aistudio.pixgram.kxmzqr/files",
            cacheDirPath = "/data/user/10/com.aistudio.pixgram.kxmzqr/cache"
        )
        assertTrue(candidates.contains("/data/user/0/old.pkg/files/pixgram_videos/clip%20one.mp4"))
        assertTrue(candidates.contains("/data/user/0/old.pkg/files/pixgram_videos/clip one.mp4"))
        assertTrue(
            candidates.contains("/data/user/10/com.aistudio.pixgram.kxmzqr/files/pixgram_videos/clip one.mp4")
        )
        assertTrue(
            candidates.contains("/data/user/10/com.aistudio.pixgram.kxmzqr/cache/pixgram_videos/clip one.mp4")
        )
        assertTrue(buildCandidateLocalVideoPaths("   ", "/files", "/cache").isEmpty())
    }

    @Test
    fun feedRefreshError_classifiesOfflineTimeoutPermissionAndGenericErrors() {
        val offlineHost = UnknownHostException("Unable to resolve host")
        val offlineConnect = ConnectException("Failed to connect to firestore.googleapis.com")
        val backendUnavailable = IllegalStateException("Auth/Sync", RuntimeException("UNAVAILABLE: Backend unavailable"))
        val timeoutErr = SocketTimeoutException("Read timed out")
        val deadlineExceeded = RuntimeException("DEADLINE_EXCEEDED: deadline exceeded after 10s")
        val permissionErr = RuntimeException("PERMISSION_DENIED: Missing or insufficient permissions.")
        val genericErr = IllegalStateException("Unexpected gRPC stream state")

        assertEquals(FeedRefreshFailureKind.OFFLINE, classifyFeedRefreshError(offlineHost))
        assertEquals(FeedRefreshFailureKind.OFFLINE, classifyFeedRefreshError(offlineConnect))
        assertEquals(FeedRefreshFailureKind.OFFLINE, classifyFeedRefreshError(backendUnavailable))
        assertEquals(FeedRefreshFailureKind.TIMEOUT, classifyFeedRefreshError(timeoutErr))
        assertEquals(FeedRefreshFailureKind.TIMEOUT, classifyFeedRefreshError(deadlineExceeded))
        assertEquals(FeedRefreshFailureKind.PERMISSION, classifyFeedRefreshError(permissionErr))
        assertEquals(FeedRefreshFailureKind.GENERIC, classifyFeedRefreshError(genericErr))

        assertTrue(formatFeedRefreshError(offlineHost).contains("internet", ignoreCase = true))
        assertTrue(formatFeedRefreshError(timeoutErr).contains("timed out", ignoreCase = true))
        assertTrue(formatFeedRefreshError(permissionErr).contains("Retry", ignoreCase = true))
        assertFalse(formatFeedRefreshError(genericErr).contains("gRPC"))
    }

    @Test
    fun storySlidesAndHighlights_supportVideoStoriesAndCustomCovers() {
        val photoSlide = com.example.data.model.StorySlide(
            id = "s_photo",
            imageKey = StarterShowcase.ASSET_COFFEE,
            caption = "Morning espresso",
            timeLabel = "2h"
        )
        assertFalse(photoSlide.isVideo)

        val videoSlide = com.example.data.model.StorySlide(
            id = "s_video",
            imageKey = StarterShowcase.ASSET_NEON,
            caption = "Night street walk",
            timeLabel = "1h",
            mediaKind = PostItem.MEDIA_VIDEO,
            videoUrl = "https://cdn.example.com/stories/walk.mp4"
        )
        assertTrue(videoSlide.isVideo)

        val highlight = com.example.data.model.StoryHighlight(
            id = "hl_1",
            authorHandle = "alex_studio",
            title = "Tokyo Nights",
            coverImageKey = "data:image/jpeg;base64,/9j/customcover",
            slides = listOf(photoSlide, videoSlide),
            isOwnHighlight = true
        )
        val circle = highlight.toStoryCircle()
        assertEquals("highlight_hl_1", circle.id)
        assertEquals("Tokyo Nights", circle.authorHandle)
        assertEquals("data:image/jpeg;base64,/9j/customcover", circle.authorAvatarKey)
        assertEquals(2, circle.slides.size)
        assertTrue(circle.isOwnStory)

        val emptyHighlightCircle = highlight.copy(slides = emptyList()).toStoryCircle()
        assertEquals(1, emptyHighlightCircle.slides.size)
        assertEquals(highlight.coverImageKey, emptyHighlightCircle.slides.first().imageKey)

        val starterHighlights = StarterShowcase.starterHighlightsFor("coastal_lens")
        assertTrue(starterHighlights.isNotEmpty())
        assertEquals(starterHighlights.size, starterHighlights.map { it.id }.toSet().size)
    }

    @Test
    fun storyMusicAndStickers_flagsPollPercentagesAndHttpsLinksWork() {
        val stickerSlide = com.example.data.model.StorySlide(
            id = "s_music_poll",
            imageKey = StarterShowcase.ASSET_COAST,
            caption = "Sunset beats",
            timeLabel = "1h",
            musicTitle = "Golden Hour Loop",
            musicArtist = "Pixgram Audio",
            musicSource = PostItem.SOUND_SPOTIFY,
            pollQuestion = "Ocean or city?",
            pollOptionA = "Ocean",
            pollOptionB = "City",
            pollVotesA = 3L,
            pollVotesB = 1L,
            questionPrompt = "Where should we film next?",
            gifStickerKey = "gif_sparkles",
            gifStickerLabel = "SPARKLES",
            linkUrl = "https://pixgram.app/live",
            linkLabel = "Open Set",
            locationSticker = "Kyoto",
            mentionSticker = "coastal_lens",
            moodSticker = "Chill"
        )
        assertTrue(stickerSlide.hasMusicSticker)
        assertTrue(stickerSlide.hasPollSticker)
        assertTrue(stickerSlide.hasQuestionSticker)
        assertTrue(stickerSlide.hasGifSticker)
        assertTrue(stickerSlide.hasLinkSticker)
        assertTrue(stickerSlide.hasAnyExtraSticker)

        assertEquals(50 to 50, com.example.data.model.computePollPercentages(0L, 0L))
        assertEquals(75 to 25, com.example.data.model.computePollPercentages(3L, 1L))

        assertTrue(com.example.data.model.isValidStoryLinkUrl("https://pixgram.app/live"))
        assertFalse(com.example.data.model.isValidStoryLinkUrl("http://insecure.example.com"))
        assertFalse(com.example.data.model.isValidStoryLinkUrl("javascript:alert(1)"))
        assertEquals("https://pixgram.app/story", com.example.data.model.normalizeStoryLinkUrl("pixgram.app/story"))
        assertEquals("https://pixgram.app/story", com.example.data.model.normalizeStoryLinkUrl("http://pixgram.app/story"))
        assertEquals("", com.example.data.model.normalizeStoryLinkUrl("javascript:alert(1)"))

        val gifIds = StarterShowcase.gifStickerPresets.map { it.key }
        assertEquals(gifIds.size, gifIds.toSet().size)
        assertTrue(StarterShowcase.moodStickerPresets.isNotEmpty())
        assertTrue(StarterShowcase.starterStories.flatMap { it.slides }.any { it.hasMusicSticker })
        assertTrue(StarterShowcase.starterStories.flatMap { it.slides }.any { it.hasPollSticker })

        val preservedHighlight = com.example.data.model.StoryHighlight(
            id = "hl_stickers",
            authorHandle = "alex_studio",
            title = "Live Tour",
            coverImageKey = StarterShowcase.ASSET_COAST,
            slides = listOf(stickerSlide),
            isOwnHighlight = true
        )
        val roundTripped = preservedHighlight.toStoryCircle().slides.first()
        assertEquals("Golden Hour Loop", roundTripped.musicTitle)
        assertEquals("Ocean or city?", roundTripped.pollQuestion)
        assertEquals("https://pixgram.app/live", roundTripped.linkUrl)
    }

    @Test
    fun gifComments_flagsAndStarterCommentsContainGifAttachments() {
        val textOnly = com.example.data.model.CommentItem(id = "c1", text = "Great shot")
        assertFalse(textOnly.hasGif)

        val gifOnly = com.example.data.model.CommentItem(
            id = "c2",
            text = "",
            gifKey = "gif_fire",
            gifLabel = "FIRE"
        )
        assertTrue(gifOnly.hasGif)

        val starterComments = StarterShowcase.starterComments["starter_post_coffee"].orEmpty()
        assertTrue(starterComments.any { it.hasGif })
    }

    @Test
    fun appUpdateDialog_snoozeHelperRespectsVersionChanges() {
        assertTrue(
            AccountPreferencesStore.shouldShowAppUpdateDialog(
                availableVersion = "2.5.0",
                snoozedVersion = ""
            )
        )
        assertFalse(
            AccountPreferencesStore.shouldShowAppUpdateDialog(
                availableVersion = "2.5.0",
                snoozedVersion = "2.5.0"
            )
        )
        assertTrue(
            AccountPreferencesStore.shouldShowAppUpdateDialog(
                availableVersion = "2.6.0",
                snoozedVersion = "2.5.0"
            )
        )
        assertTrue(AccountPreferencesStore.formatAppUpdateSummary("2.5.0").contains("2.5.0"))
    }

    @Test
    fun searchLinkDetection_identifiesYouTubeInstagramTikTokAndFacebookLinks() {
        val ytFull = SearchFilterEngine.detectMediaLink("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertNotNull(ytFull)
        assertEquals(SearchDetectedPlatform.YOUTUBE, ytFull?.platform)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", ytFull?.normalizedUrl)

        val ytBare = SearchFilterEngine.detectMediaLink("youtu.be/abc123")
        assertNotNull(ytBare)
        assertEquals(SearchDetectedPlatform.YOUTUBE, ytBare?.platform)
        assertEquals("https://youtu.be/abc123", ytBare?.normalizedUrl)

        val igReel = SearchFilterEngine.detectMediaLink("http://instagram.com/reel/C8xYz9/")
        assertNotNull(igReel)
        assertEquals(SearchDetectedPlatform.INSTAGRAM, igReel?.platform)
        assertEquals("https://instagram.com/reel/C8xYz9/", igReel?.normalizedUrl)

        val igShort = SearchFilterEngine.detectMediaLink("instagr.am/p/XYZ123")
        assertNotNull(igShort)
        assertEquals(SearchDetectedPlatform.INSTAGRAM, igShort?.platform)

        val tiktok = SearchFilterEngine.detectMediaLink("https://vm.tiktok.com/ZMr123/")
        assertNotNull(tiktok)
        assertEquals(SearchDetectedPlatform.TIKTOK, tiktok?.platform)

        val fb = SearchFilterEngine.detectMediaLink("https://fb.watch/abc123/")
        assertNotNull(fb)
        assertEquals(SearchDetectedPlatform.FACEBOOK, fb?.platform)

        assertNull(SearchFilterEngine.detectMediaLink("/u/coastal_lens"))
        assertNull(SearchFilterEngine.detectMediaLink("sunset coffee"))
        assertNull(SearchFilterEngine.detectMediaLink("javascript:alert(1)"))
        assertNull(SearchFilterEngine.detectMediaLink("https://example.com/random"))
    }

    @Test
    fun shortsCreativeAndAnalytics_computesFilterEffectsSpeedAndMetrics() {
        assertEquals(0.75f, com.example.ui.components.resolvePlaybackSpeed("SLOW_MO"), 0.001f)
        assertEquals(1.5f, com.example.ui.components.resolvePlaybackSpeed("FAST_2X"), 0.001f)
        assertEquals(1.0f, com.example.ui.components.resolvePlaybackSpeed("UNKNOWN"), 0.001f)
        assertNull(com.example.ui.components.resolveFilterColorFilter("ORIGINAL"))
        assertNotNull(com.example.ui.components.resolveFilterColorFilter("NOIR_BW"))
        assertNotNull(com.example.ui.components.resolveFilterColorFilter("WARM_SUNSET"))

        val draft = com.example.data.model.ShortCreativeDraft(
            filterPreset = "NEON_POP",
            effectPreset = "GLOW",
            overlayText = "Midnight Walk",
            remixSourcePostId = "starter_short_coast",
            remixAuthorHandle = "coastal_lens"
        )
        assertTrue(draft.isRemix)
        assertFalse(com.example.data.model.ShortCreativeDraft().isRemix)

        val starterShorts = StarterShowcase.starterPosts.filter { it.mediaType == PostItem.MEDIA_SHORT }
        assertTrue(starterShorts.size >= 3)
        assertTrue(starterShorts.any { it.isRemixShort })

        val summaryAll = com.example.ui.screens.ShortsAnalyticsEngine.computeAnalytics(
            shorts = starterShorts,
            localViewCounts = mapOf("starter_short_coast" to 45L),
            watchedPostIds = setOf("starter_short_neon"),
            currentUserId = "starter_coastal_lens",
            scopeAll = true
        )
        assertEquals(starterShorts.size, summaryAll.totalShorts)
        assertTrue(summaryAll.totalViews > summaryAll.totalLikes)
        assertEquals(1, summaryAll.totalRemixes)
        assertTrue(summaryAll.topFilters.isNotEmpty())
        assertTrue(summaryAll.topSounds.isNotEmpty())

        val summaryYours = com.example.ui.screens.ShortsAnalyticsEngine.computeAnalytics(
            shorts = starterShorts,
            localViewCounts = emptyMap(),
            watchedPostIds = emptySet(),
            currentUserId = "starter_coastal_lens",
            scopeAll = false
        )
        assertEquals(1, summaryYours.totalShorts)
        assertEquals(1, summaryYours.perShortMetrics.first().remixCount)
    }

    @Test
    fun noAccountsFound_classificationAndHighlightDateBadges() {
        val noCred = NoCredentialException("No credentials available")
        val classifiedNoCred = AuthManager.classifySignInError(noCred)
        assertTrue(classifiedNoCred.isNoAccountsFound)
        assertFalse(classifiedNoCred.isAccountDisabled)
        assertFalse(classifiedNoCred.isSessionExpired)
        assertTrue(classifiedNoCred.message.contains("No accounts found", ignoreCase = true))
        assertTrue(classifiedNoCred.message.contains("try again", ignoreCase = true))

        val wrappedNoAccounts = IllegalStateException("Credential flow failed", RuntimeException("No accounts found on device"))
        val classifiedWrapped = AuthManager.classifySignInError(wrappedNoAccounts)
        assertTrue(classifiedWrapped.isNoAccountsFound)

        assertEquals("21" to "Feb", com.example.ui.components.formatHighlightArchiveDateBadge("21 Feb", 0))
        assertEquals("9" to "Apr", com.example.ui.components.formatHighlightArchiveDateBadge("9 apr", 1))

        val fixedNow = 1_765_152_000_000L // Dec 2025
        val todayBadge = com.example.ui.components.formatHighlightArchiveDateBadge("Just now", 0, fixedNow)
        assertTrue(todayBadge.first.toIntOrNull() in 1..31)
        assertEquals(3, todayBadge.second.length)

        val monthAgoBadge = com.example.ui.components.formatHighlightArchiveDateBadge("2 months ago", 1, fixedNow)
        assertTrue(monthAgoBadge.first.toIntOrNull() in 1..31)
        assertEquals(3, monthAgoBadge.second.length)
        assertFalse(monthAgoBadge.second == todayBadge.second)
    }

    @Test
    fun permissionErrorFormatting_neverLeaksRawPermissionDeniedOrGrpcText() {
        val rawPerm = RuntimeException("PERMISSION_DENIED: Missing or insufficient permissions.")
        val wrappedUnauth = IllegalStateException("Sync", RuntimeException("UNAUTHENTICATED: Auth required"))
        val notFoundErr = IllegalStateException("NOT_FOUND: No document to update")
        val formattedPerm = com.example.ui.formatWriteActionError(rawPerm, "Couldn't save")
        val formattedUnauth = com.example.ui.formatWriteActionError(wrappedUnauth, "Couldn't save")
        val formattedNotFound = com.example.ui.formatWriteActionError(notFoundErr, "Couldn't save")

        assertFalse(formattedPerm.contains("PERMISSION_DENIED"))
        assertFalse(formattedPerm.contains("insufficient permissions", ignoreCase = true))
        assertTrue(formattedPerm.contains("retry", ignoreCase = true))
        assertFalse(formattedUnauth.contains("UNAUTHENTICATED"))
        assertEquals("This item is no longer available.", formattedNotFound)

        assertTrue(com.example.data.model.PixgramDateUtils.isLocalOnlyStorySlideId("starter_slide_1"))
        assertTrue(com.example.data.model.PixgramDateUtils.isLocalOnlyStorySlideId("archive_2026_1"))
        assertTrue(com.example.data.model.PixgramDateUtils.isLocalOnlyStorySlideId("hl_cover_1"))
        assertFalse(com.example.data.model.PixgramDateUtils.isLocalOnlyStorySlideId("story_real_abc123"))

        assertTrue(PixgramRepository.isValidFirestoreId("post_123"))
        assertFalse(PixgramRepository.isValidFirestoreId(""))
        assertFalse(PixgramRepository.isValidFirestoreId("a/b"))
        assertFalse(PixgramRepository.isValidFirestoreId("."))
        assertFalse(PixgramRepository.isValidFirestoreId(".."))
    }

    @Test
    fun mediaDateFormatting_generatesExplicitDateAcrossPostsVideosAndStories() {
        val fixedNow = 1_765_152_000_000L
        val formatted = com.example.data.model.PixgramDateUtils.formatExplicitDate(
            timestamp = null,
            relativeFallback = "2d",
            nowMillis = fixedNow
        )
        assertTrue(formatted.startsWith("Date: "))
        assertTrue(formatted.length > "Date: ".length)

        val starterPhoto = StarterShowcase.starterPosts.first { !it.isVideoPost }
        val starterShort = StarterShowcase.starterPosts.first { it.mediaType == PostItem.MEDIA_SHORT }
        val starterSlide = StarterShowcase.starterStories.first().slides.first()

        assertTrue(starterPhoto.resolvedDateLabel(fixedNow).startsWith("Date: "))
        assertTrue(starterShort.resolvedDateLabel(fixedNow).startsWith("Date: "))
        assertTrue(starterSlide.resolvedDateLabel(fixedNow).startsWith("Date: "))
        assertTrue(starterPhoto.resolvedShortDateBadge(fixedNow).isNotBlank())
        assertTrue(starterSlide.resolvedShortDateBadge(fixedNow).isNotBlank())
    }

    @Test
    fun signInPageValidation_checksEmailUsernameAndPassword() {
        val invalid = com.example.ui.screens.validateSignInCredentials(
            email = "not-an-email",
            username = "!",
            password = "123"
        )
        assertFalse(invalid.isValid)
        assertNotNull(invalid.emailError)
        assertNotNull(invalid.usernameError)
        assertNotNull(invalid.passwordError)

        val valid = com.example.ui.screens.validateSignInCredentials(
            email = "  alex@pixgram.app ",
            username = "@Alex_Studio ",
            password = "secret_password"
        )
        assertTrue(valid.isValid)
        assertEquals("alex_studio", valid.normalizedUsername)
        assertNull(valid.emailError)
        assertNull(valid.usernameError)
        assertNull(valid.passwordError)
    }

    @Test
    fun signInDraftAndChangePasswordSupport_validateSafely() {
        val draft = com.example.data.local.SignInDraft(
            email = "creator@pixgram.app",
            username = "studio_alex",
            savedAtMillis = 1_765_152_000_000L
        )
        assertEquals("creator@pixgram.app", draft.email)
        assertEquals("studio_alex", draft.username)
        assertEquals("Saved locally", AccountPreferencesStore.formatSignInDraftTimestamp(0L))
        assertTrue(AccountPreferencesStore.formatSignInDraftTimestamp(draft.savedAtMillis).contains(","))
        val fieldNames = com.example.data.local.SignInDraft::class.java.declaredFields.map { it.name.lowercase() }
        assertFalse(fieldNames.any { it.contains("password") })

        assertTrue(isAllowedSupportWebUrl(GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL))
        assertTrue(GOOGLE_ACCOUNT_CHANGE_PASSWORD_URL.startsWith("https://myaccount.google.com/"))
        assertFalse(isAllowedSupportWebUrl("http://insecure.example.com"))
    }

    @Test
    fun profileLinksAndMusic_sanitizeEnforces31LimitAndNormalizesUrls() {
        val rawLinks = (1..35).map { idx ->
            com.example.data.model.ProfileLinkItem(
                id = "id_$idx",
                platform = "",
                label = if (idx == 1) "My IG" else "",
                url = if (idx % 2 == 0) "http://youtube.com/@creator$idx" else "instagram.com/user$idx"
            )
        } + listOf(
            com.example.data.model.ProfileLinkItem(id = "bad1", url = "javascript:alert(1)"),
            com.example.data.model.ProfileLinkItem(id = "bad2", url = "   ")
        )

        val sanitized = com.example.data.model.sanitizeProfileLinks(rawLinks)
        assertEquals(com.example.data.model.MAX_PROFILE_LINKS, sanitized.size)
        assertEquals(31, sanitized.size)
        assertEquals("https://instagram.com/user1", sanitized.first().url)
        assertEquals("My IG", sanitized.first().label)
        assertEquals(com.example.data.model.SocialLinkPlatform.INSTAGRAM.key, sanitized.first().platform)
        assertEquals("https://youtube.com/@creator2", sanitized[1].url)
        assertEquals(com.example.data.model.SocialLinkPlatform.YOUTUBE.key, sanitized[1].platform)

        assertEquals(com.example.data.model.SocialLinkPlatform.TIKTOK, com.example.data.model.detectSocialLinkPlatform("tiktok.com/@studio"))
        assertEquals(com.example.data.model.SocialLinkPlatform.FACEBOOK, com.example.data.model.detectSocialLinkPlatform("https://fb.com/page"))
        assertEquals(com.example.data.model.SocialLinkPlatform.X, com.example.data.model.detectSocialLinkPlatform("x.com/pixgram"))
        assertEquals(com.example.data.model.SocialLinkPlatform.SPOTIFY, com.example.data.model.detectSocialLinkPlatform("open.spotify.com/artist/123"))
        assertEquals(com.example.data.model.SocialLinkPlatform.GITHUB, com.example.data.model.detectSocialLinkPlatform("github.com/pixgram"))
        assertEquals(com.example.data.model.SocialLinkPlatform.WEBSITE, com.example.data.model.detectSocialLinkPlatform("studio.example.com"))

        val draftEmpty = com.example.ui.components.ProfileMusicDraft()
        assertFalse(draftEmpty.hasMusic)
        val draftFilled = com.example.ui.components.ProfileMusicDraft(title = "Golden Hour", artist = "Maya")
        assertTrue(draftFilled.hasMusic)

        val userWithoutMusic = UserProfile(userId = "u1", username = "maya", displayName = "Maya")
        assertFalse(userWithoutMusic.hasProfileMusic)
        val userWithMusic = userWithoutMusic.copy(profileMusicTitle = "Golden Hour", profileMusicArtist = "Maya")
        assertTrue(userWithMusic.hasProfileMusic)
    }

    @Test
    fun repostHelpers_identifyKindsAndAttributionAcrossPhotosVideosPostsShortsAndStories() {
        val basePost = com.example.data.model.FeedPost(
            id = "p1",
            authorId = "u1",
            authorHandle = "coastal_lens",
            authorName = "Coastal Lens",
            authorAvatarKey = "asset:coast",
            caption = "Ocean breeze",
            location = "Big Sur",
            mediaType = PostItem.MEDIA_PHOTO,
            imageKey = "asset:coast",
            likesCount = 10L,
            commentsCount = 2L,
            createdAt = null,
            isCommunityPost = true,
            isLiked = false,
            isBookmarked = false,
            isSubscribed = false,
            timeLabel = "1h"
        )
        assertFalse(basePost.isRepost)
        assertEquals(PostItem.REPOST_KIND_PHOTO, basePost.resolveTargetRepostKind())
        assertEquals("Photo", basePost.resolveRepostKindLabel())

        val videoPost = basePost.copy(mediaType = PostItem.MEDIA_VIDEO, videoUrl = "https://example.com/v.mp4")
        assertEquals(PostItem.REPOST_KIND_VIDEO, videoPost.resolveTargetRepostKind())
        assertEquals("Video", videoPost.resolveRepostKindLabel())

        val shortPost = basePost.copy(mediaType = PostItem.MEDIA_SHORT)
        assertEquals(PostItem.REPOST_KIND_SHORT, shortPost.resolveTargetRepostKind())
        assertEquals("Short", shortPost.resolveRepostKindLabel())

        val multiPost = basePost.copy(mediaCount = 3)
        assertEquals(PostItem.REPOST_KIND_POST, multiPost.resolveTargetRepostKind())
        assertEquals("Post", multiPost.resolveRepostKindLabel())

        val storyRepost = basePost.copy(
            repostOfId = "story_1",
            repostOfAuthorHandle = "maya_lens",
            repostOfKind = PostItem.REPOST_KIND_STORY
        )
        assertTrue(storyRepost.isRepost)
        assertEquals("Story", storyRepost.resolveRepostKindLabel())
    }

    @Test
    fun notesMar10BannerAndMessagesBackgroundHelpers_workAccurately() {
        val longText = "a".repeat(120)
        val rawDraft = com.example.data.model.NoteDraft(
            text = "  $longText  ",
            emoji = "  🎮  ",
            musicTitle = "MAR10 Retro Chiptune Beat (8-Bit)",
            musicArtist = "arcade_remix",
            musicSource = "invalid_source",
            gifKey = "gif:mar10_coin",
            gifLabel = "MAR10 Coin",
            mediaKind = PostItem.MEDIA_PHOTO,
            mediaKey = StarterShowcase.ASSET_MAR10_BANNER,
            videoUrl = "https://stale-video.example.com"
        )
        val clean = com.example.data.model.sanitizeNoteDraft(rawDraft)
        assertEquals(com.example.data.model.MAX_NOTE_TEXT_LENGTH, clean.text.length)
        assertEquals("🎮", clean.emoji)
        assertEquals(PostItem.SOUND_AUDIO, clean.musicSource)
        assertEquals("gif:mar10_coin", clean.gifKey)
        assertEquals(PostItem.MEDIA_PHOTO, clean.mediaKind)
        assertEquals("", clean.videoUrl)
        assertTrue(clean.hasContent)

        val emptyClean = com.example.data.model.sanitizeNoteDraft(
            com.example.data.model.NoteDraft(
                text = "   ",
                musicTitle = "",
                musicArtist = "Orphan Artist",
                mediaKind = PostItem.MEDIA_PHOTO,
                mediaKey = ""
            )
        )
        assertEquals("", emptyClean.musicArtist)
        assertEquals("", emptyClean.mediaKind)
        assertFalse(emptyClean.hasContent)

        val starterNoteIds = StarterShowcase.starterNotes.map { it.id }
        assertEquals(starterNoteIds.size, starterNoteIds.toSet().size)
        assertTrue(StarterShowcase.starterNotes.any { it.gifKey == "gif:mar10_coin" })

        val profileWithBanner = UserProfile(
            userId = "u_banner",
            username = "mario_fan",
            displayName = "Arcade Fan",
            bannerImageKey = StarterShowcase.ASSET_MAR10_BANNER
        )
        assertEquals(StarterShowcase.ASSET_MAR10_BANNER, profileWithBanner.bannerImageKey)
        assertEquals("", UserProfile().bannerImageKey)

        assertNotNull(com.example.ui.components.resolveStarterDrawable(StarterShowcase.ASSET_MAR10_BANNER))
        assertNotNull(com.example.ui.components.resolveStarterDrawable(StarterShowcase.ASSET_MAR10_WALLPAPER))

        assertEquals("guest", AccountPreferencesStore.normalizeBackgroundOwnerKey("   "))
        assertEquals("user_abc", AccountPreferencesStore.normalizeBackgroundOwnerKey(" User_ABC "))
        assertEquals("Default", AccountPreferencesStore.formatMessagesBackgroundLabel(""))
        assertEquals("MAR10 Night", AccountPreferencesStore.formatMessagesBackgroundLabel(StarterShowcase.ASSET_MAR10_WALLPAPER))
        assertEquals("Custom Photo", AccountPreferencesStore.formatMessagesBackgroundLabel("file:///data/user/0/bg.jpg"))
    }

    @Test
    fun feedRefreshErrorFormatting_classifiesPermissionOfflineAndTimeoutCleanly() {
        val permErr = RuntimeException("PERMISSION_DENIED: Missing or insufficient permissions.")
        val offlineErr = java.net.UnknownHostException("Unable to resolve host firestore.googleapis.com")
        val timeoutErr = java.net.SocketTimeoutException("Request timed out")

        assertEquals(com.example.ui.FeedRefreshFailureKind.PERMISSION, com.example.ui.classifyFeedRefreshError(permErr))
        assertEquals(com.example.ui.FeedRefreshFailureKind.OFFLINE, com.example.ui.classifyFeedRefreshError(offlineErr))
        assertEquals(com.example.ui.FeedRefreshFailureKind.TIMEOUT, com.example.ui.classifyFeedRefreshError(timeoutErr))

        val permMessage = com.example.ui.formatFeedRefreshError(permErr)
        assertTrue(permMessage.contains("sign in", ignoreCase = true))
        assertTrue(permMessage.contains("Retry", ignoreCase = true))
        assertFalse(permMessage.contains("PERMISSION_DENIED"))

        val writePermMessage = com.example.ui.formatWriteActionError(permErr, "Couldn't share Note")
        assertTrue(writePermMessage.contains("sign in", ignoreCase = true))
        assertTrue(writePermMessage.contains("retry", ignoreCase = true))
        assertFalse(writePermMessage.contains("PERMISSION_DENIED"))
    }

    @Test
    fun shortsErrorStates_classifyNoInternetServerErrorAndTryAgain() {
        val offlineErr = UnknownHostException("Unable to resolve host firestore.googleapis.com")
        val serverErr = RuntimeException("HTTP 503 Service Unavailable from backend")
        val internalErr = RuntimeException("INTERNAL backend failure")
        val genericErr = IllegalStateException("Transient unexpected glitch")

        // Feed/Sync Shorts reasons
        assertEquals(
            com.example.ui.ShortsErrorReason.NO_INTERNET,
            com.example.ui.resolveShortsErrorReason(
                failureKind = FeedRefreshFailureKind.OFFLINE,
                errorMessage = null,
                rawError = offlineErr
            )
        )
        assertEquals(
            com.example.ui.ShortsErrorReason.NO_INTERNET,
            com.example.ui.resolveShortsErrorReason(
                failureKind = null,
                errorMessage = "No internet connection. Check Wi-Fi or mobile data and try again.",
                rawError = null
            )
        )
        assertEquals(
            com.example.ui.ShortsErrorReason.SERVER_ERROR,
            com.example.ui.resolveShortsErrorReason(
                failureKind = FeedRefreshFailureKind.TIMEOUT,
                errorMessage = null,
                rawError = serverErr
            )
        )
        assertEquals(
            com.example.ui.ShortsErrorReason.SERVER_ERROR,
            com.example.ui.resolveShortsErrorReason(
                failureKind = FeedRefreshFailureKind.GENERIC,
                errorMessage = "Server error. Please tap Retry in a moment.",
                rawError = internalErr
            )
        )
        assertEquals(
            com.example.ui.ShortsErrorReason.TRY_AGAIN,
            com.example.ui.resolveShortsErrorReason(
                failureKind = FeedRefreshFailureKind.GENERIC,
                errorMessage = "Check your connection and pull down or tap Retry to refresh.",
                rawError = genericErr
            )
        )

        val formattedServer = formatFeedRefreshError(serverErr)
        assertTrue(formattedServer.startsWith("Server error", ignoreCase = true))

        // Video playback Shorts reasons
        assertEquals(
            com.example.ui.components.VideoPlaybackFailureKind.NO_INTERNET,
            com.example.ui.components.classifyVideoPlaybackError(
                isOnline = false,
                isRemoteStream = true,
                mediaPlayerWhat = android.media.MediaPlayer.MEDIA_ERROR_UNKNOWN,
                mediaPlayerExtra = android.media.MediaPlayer.MEDIA_ERROR_IO
            )
        )
        assertEquals(
            com.example.ui.components.VideoPlaybackFailureKind.SERVER_ERROR,
            com.example.ui.components.classifyVideoPlaybackError(
                isOnline = true,
                isRemoteStream = true,
                mediaPlayerWhat = android.media.MediaPlayer.MEDIA_ERROR_SERVER_DIED,
                mediaPlayerExtra = 0
            )
        )
        assertEquals(
            com.example.ui.components.VideoPlaybackFailureKind.SERVER_ERROR,
            com.example.ui.components.classifyVideoPlaybackError(
                isOnline = true,
                isRemoteStream = true,
                mediaPlayerWhat = android.media.MediaPlayer.MEDIA_ERROR_UNKNOWN,
                mediaPlayerExtra = android.media.MediaPlayer.MEDIA_ERROR_TIMED_OUT
            )
        )
        assertEquals(
            com.example.ui.components.VideoPlaybackFailureKind.TRY_AGAIN,
            com.example.ui.components.classifyVideoPlaybackError(
                isOnline = true,
                isRemoteStream = false,
                mediaPlayerWhat = android.media.MediaPlayer.MEDIA_ERROR_UNKNOWN,
                mediaPlayerExtra = android.media.MediaPlayer.MEDIA_ERROR_UNSUPPORTED
            )
        )
    }

    @Test
    fun pixgramPlatforms_pairingUrlsAndSafeHtmlWorkAccurately() {
        assertEquals("WEB482913", AccountPreferencesStore.normalizePairingCode(" web-482 913 "))
        assertTrue(AccountPreferencesStore.isValidPairingCode("TV-619428"))
        assertFalse(AccountPreferencesStore.isValidPairingCode("123"))

        val webCode = AccountPreferencesStore.generatePlatformPairingCode(com.example.data.local.PixgramPlatformKind.WEB)
        val iosCode = AccountPreferencesStore.generatePlatformPairingCode(com.example.data.local.PixgramPlatformKind.IOS)
        val tvCode = AccountPreferencesStore.generatePlatformPairingCode(com.example.data.local.PixgramPlatformKind.SMART_TV)
        assertTrue(webCode.startsWith("WEB-"))
        assertTrue(iosCode.startsWith("IOS-"))
        assertTrue(tvCode.startsWith("TV-"))
        assertTrue(AccountPreferencesStore.isValidPairingCode(webCode))
        assertTrue(AccountPreferencesStore.isValidPairingCode(iosCode))
        assertTrue(AccountPreferencesStore.isValidPairingCode(tvCode))

        assertEquals(
            "https://pixgram.app/u/maya_lens",
            AccountPreferencesStore.buildPixgramWebProfileUrl(" @Maya_Lens!! ")
        )
        assertEquals(
            "https://pixgram.app/ios/handoff?user=maya_lens",
            AccountPreferencesStore.buildPixgramIosHandoffUrl("@maya_lens")
        )

        assertEquals(
            com.example.data.local.PixgramPlatformKind.WEB,
            AccountPreferencesStore.detectDevicePlatformKind("Pixgram Web • Code WEB482913")
        )
        assertEquals(
            com.example.data.local.PixgramPlatformKind.IOS,
            AccountPreferencesStore.detectDevicePlatformKind("iOS App • Handoff IOS739104")
        )
        assertEquals(
            com.example.data.local.PixgramPlatformKind.SMART_TV,
            AccountPreferencesStore.detectDevicePlatformKind("Smart TV • Leanback TV619428")
        )
        assertNull(AccountPreferencesStore.detectDevicePlatformKind("Android 15 • Pixgram"))

        val escaped = com.example.ui.screens.escapeHtmlForPixgramWeb("<script>alert('xss')</script>")
        assertFalse(escaped.contains("<script>"))
        assertTrue(escaped.contains("&lt;script&gt;"))

        val unsafePost = StarterShowcase.starterPosts.first().copy(
            caption = "Hello <img src=x onerror=alert(1)> & welcome"
        )
        val html = com.example.ui.screens.buildPixgramWebPortalHtml(
            profile = UserProfile(username = "mario", displayName = "Mario <Hero>"),
            feedPosts = listOf(unsafePost),
            shortsPosts = emptyList(),
            desktopLayout = true
        )
        assertTrue(html.contains("Desktop Grid"))
        assertTrue(html.contains("Mario &lt;Hero&gt;"))
        assertFalse(html.contains("<img src=x"))
    }

    @Test
    fun localVideoRecovery_handlesFileProviderRecordedShortsAndRelocationKeys() {
        val fpRecorded = "content://com.aistudio.pixgram.fileprovider/recorded_shorts_cache/short_abc123.mp4"
        val candidates = buildCandidateLocalVideoPaths(
            rawUriOrPath = fpRecorded,
            filesDirPath = "/data/user/0/com.aistudio.pixgram/files",
            cacheDirPath = "/data/user/0/com.aistudio.pixgram/cache",
            extraDirs = listOf("/storage/emulated/0/Android/data/com.aistudio.pixgram/files")
        )
        assertTrue(candidates.contains("/data/user/0/com.aistudio.pixgram/files/pixgram_videos/short_abc123.mp4"))
        assertTrue(candidates.contains("/data/user/0/com.aistudio.pixgram/cache/recorded_shorts/short_abc123.mp4"))
        assertTrue(candidates.contains("/data/user/0/com.aistudio.pixgram/files/offline_media/short_abc123.mp4"))
        assertTrue(
            candidates.contains(
                "/storage/emulated/0/Android/data/com.aistudio.pixgram/files/pixgram_videos/short_abc123.mp4"
            )
        )
        assertFalse(candidates.any { it.startsWith("content://") })
        assertTrue(buildCandidateLocalVideoPaths("https://cdn.example.com/v.mp4", "/f", "/c").isEmpty())

        assertEquals(
            "name:vid_7788.mp4",
            com.example.ui.components.extractRelocationFilenameKey("file:///data/user/0/pkg/files/pixgram_videos/VID_7788.mp4?token=1")
        )
        assertEquals(
            "name:holiday clip.mov",
            com.example.ui.components.extractRelocationFilenameKey("content://media/picker/0/holiday%20clip.mov#frag")
        )
        assertNull(com.example.ui.components.extractRelocationFilenameKey("https://example.com/watch"))

        assertTrue(com.example.ui.components.isDeviceLocalVideoReference("file:///data/user/0/a.mp4"))
        assertTrue(com.example.ui.components.isDeviceLocalVideoReference("content://media/external/video/media/12"))
        assertTrue(com.example.ui.components.isDeviceLocalVideoReference("/sdcard/Movies/clip.mp4"))
        assertFalse(com.example.ui.components.isDeviceLocalVideoReference("https://cdn.example.com/v.mp4"))
        assertFalse(com.example.ui.components.isDeviceLocalVideoReference("   "))
    }
}

