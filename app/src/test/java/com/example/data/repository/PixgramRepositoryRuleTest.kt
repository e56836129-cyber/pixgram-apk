package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.StarterShowcase
import com.example.data.model.PostItem
import com.example.data.model.PostMediaItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class PixgramRepositoryRuleTest : FirestoreEmulatorTestBase() {

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? {
        var current: Throwable? = this
        while (current != null) {
            if (current is FirebaseFirestoreException) return current
            current = current.cause
        }
        return null
    }

    @Test
    fun ensureUserProfile_authenticatedUser_createsAndObservesProfile() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repo = PixgramRepository(firestore, auth)

        val res = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile("Alice Lens", ALICE_EMAIL, null)
        }
        assertTrue(res.isSuccess)

        val profile = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserProfile(uid).first { it != null }
        }
        assertNotNull(profile)
        assertEquals(uid, profile?.userId)
    }

    @Test
    fun createPost_andObservePublicPosts_emitsNewPost() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val repo = PixgramRepository(firestore, auth)
        val uniqueCaption = "Sunset study ${UUID.randomUUID()}"

        val createResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice",
                authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                caption = uniqueCaption,
                location = "Kyoto",
                mediaType = PostItem.MEDIA_PHOTO,
                imageKey = StarterShowcase.ASSET_COAST
            )
        }
        assertTrue("Expected post creation success, got ${createResult.exceptionOrNull()}", createResult.isSuccess)
        val postId = createResult.getOrThrow()

        val posts = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observePublicPosts().first { list -> list.any { it.id == postId } }
        }
        val created = posts.first { it.id == postId }
        assertEquals(uniqueCaption, created.caption)
    }

    @Test
    fun addComment_andToggleLike_updatesCommunityPost() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)
        val postId = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice",
                authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                caption = "Architectural lines",
                location = "Berlin",
                mediaType = PostItem.MEDIA_PHOTO,
                imageKey = StarterShowcase.ASSET_ARCHITECTURE
            ).getOrThrow()
        }

        // Bob likes and comments on Alice's public post
        signInTestUser(BOB_EMAIL)
        val bobRepo = PixgramRepository(firestore, auth)
        val likeRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.toggleLike(
                postId = postId,
                currentlyLiked = false,
                isCommunityPost = true,
                currentLikesCount = 0L
            )
        }
        assertTrue(likeRes.isSuccess)
        assertTrue(likeRes.getOrThrow())

        val commentRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            bobRepo.addComment(
                postId = postId,
                isCommunityPost = true,
                currentCommentsCount = 0L,
                authorHandle = "bob_frames",
                text = "Clean composition!"
            )
        }
        assertTrue("Comment failed: ${commentRes.exceptionOrNull()}", commentRes.isSuccess)

        val comments = withTimeout(FLOW_TIMEOUT_MS) {
            bobRepo.observePostComments(postId).first { it.isNotEmpty() }
        }
        assertTrue(comments.any { it.text == "Clean composition!" })
        assertFalse(aliceUid.isEmpty())
    }

    @Test
    fun observeUserProfile_crossUserAccess_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.ensureUserProfile("Alice", ALICE_EMAIL, null)
        }

        signInTestUser(BOB_EMAIL)
        val bobRepo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeUserProfile(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's private profile")
        } catch (e: Exception) {
            val fsException = checkNotNull(e.unwrapFirestoreException()) {
                "Expected FirebaseFirestoreException, got $e"
            }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException.code)
        }
    }

    @Test
    fun observePublicPosts_unauthenticatedCaller_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observePublicPosts().first()
            }
            fail("Expected failure when unauthenticated")
        } catch (e: Exception) {
            // requireUserId throws IllegalStateException or Firestore returns PERMISSION_DENIED
            assertTrue(e is IllegalStateException || e.unwrapFirestoreException()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
        }
    }

    @Test
    fun observeBookmarks_unauthenticatedFirestoreRead_failsWithPermissionDenied() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        auth.signOut()
        val repo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repo.observeBookmarks(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED for unauthenticated bookmark stream")
        } catch (e: Exception) {
            val fsException = checkNotNull(e.unwrapFirestoreException()) {
                "Expected FirebaseFirestoreException, got $e"
            }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException.code)
        }
    }

    @Test
    fun libraryCollections_authenticatedOwnerCrudAndCrossUserIsolation() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)
        val samplePost = StarterShowcase.starterPosts.first()

        val watchLaterRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.toggleWatchLater(samplePost)
        }
        assertTrue("Watch later failed: ${watchLaterRes.exceptionOrNull()}", watchLaterRes.isSuccess)
        assertTrue(watchLaterRes.getOrThrow())

        val downloadRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.toggleDownloadOffline(samplePost)
        }
        assertTrue("Download failed: ${downloadRes.exceptionOrNull()}", downloadRes.isSuccess)
        assertTrue(downloadRes.getOrThrow())

        val historyRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.recordWatchHistory(samplePost)
        }
        assertTrue("Watch history failed: ${historyRes.exceptionOrNull()}", historyRes.isSuccess)

        val searchRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.addSearchHistory("amalfi reels", StarterShowcase.ASSET_COAST)
        }
        assertTrue("Search history failed: ${searchRes.exceptionOrNull()}", searchRes.isSuccess)

        val watchLaterItems = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeWatchLater(aliceUid).first { it.isNotEmpty() }
        }
        assertTrue(watchLaterItems.any { it.postId == samplePost.id })

        val downloadItems = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeDownloads(aliceUid).first { it.isNotEmpty() }
        }
        assertTrue(downloadItems.any { it.postId == samplePost.id })

        val searchItems = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeSearchHistory(aliceUid).first { it.isNotEmpty() }
        }
        assertTrue(searchItems.any { it.queryText == "amalfi reels" })

        // Cross-user access must fail
        signInTestUser(BOB_EMAIL)
        val bobRepo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeWatchLater(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's watch_later")
        } catch (e: Exception) {
            val fsException = checkNotNull(e.unwrapFirestoreException()) {
                "Expected FirebaseFirestoreException, got $e"
            }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException.code)
        }
    }

    @Test
    fun editProfilePictureAndCaption_andCreateShortWithSound_succeedsForOwner() = runBlocking {
        val uid = signInTestUser(ALICE_EMAIL)
        val repo = PixgramRepository(firestore, auth)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.ensureUserProfile("Alice Lens", ALICE_EMAIL, null)
        }
        val updateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.updateUserProfile(
                username = "alice_lens",
                displayName = "Alice Studio",
                bio = "35mm portraits",
                avatarKey = "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
                avatarCaption = "Shot at Brera courtyard"
            )
        }
        assertTrue("Profile update failed: ${updateRes.exceptionOrNull()}", updateRes.isSuccess)

        val updatedProfile = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observeUserProfile(uid).first { it?.avatarCaption == "Shot at Brera courtyard" }
        }
        assertEquals("data:image/jpeg;base64,/9j/4AAQSkZJRg==", updatedProfile?.avatarKey)

        val shortRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice Studio",
                authorAvatarKey = updatedProfile?.avatarKey ?: StarterShowcase.ASSET_COFFEE,
                caption = "Using coastal original sound",
                location = "Amalfi",
                mediaType = PostItem.MEDIA_SHORT,
                imageKey = StarterShowcase.ASSET_COAST,
                soundTitle = "Original sound - coastal_lens",
                soundAuthorHandle = "coastal_lens"
            )
        }
        assertTrue("Short creation failed: ${shortRes.exceptionOrNull()}", shortRes.isSuccess)
        val shortId = shortRes.getOrThrow()

        val captionUpdateRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            repo.updatePostCaption(shortId, "Updated Short image caption")
        }
        assertTrue("Post caption update failed: ${captionUpdateRes.exceptionOrNull()}", captionUpdateRes.isSuccess)

        val observedShort = withTimeout(FLOW_TIMEOUT_MS) {
            repo.observePublicPosts().first { list ->
                list.any { it.id == shortId && it.caption == "Updated Short image caption" }
            }.first { it.id == shortId }
        }
        assertEquals("Original sound - coastal_lens", observedShort.soundTitle)
        assertEquals("coastal_lens", observedShort.soundAuthorHandle)
    }

    @Test
    fun importedSounds_andSpotifyShort_ownerCrudAndCrossUserIsolation() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)

        val saveRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveImportedSound(
                soundId = "sp_night_drive",
                title = "Midnight City",
                artistName = "M83",
                source = PostItem.SOUND_SPOTIFY,
                externalUrl = "https://open.spotify.com/track/1eyzqe2QqGZUmfcPZtrIyt",
                previewUrl = "https://p.scdn.co/mp3-preview/sample123",
                artworkKey = "https://i.scdn.co/image/ab67616d0000b273sample",
                durationMs = 243000L
            )
        }
        assertTrue("Save imported sound failed: ${saveRes.exceptionOrNull()}", saveRes.isSuccess)
        val soundId = saveRes.getOrThrow()

        val sounds = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeImportedSounds(aliceUid).first { list -> list.any { it.id == soundId } }
        }
        val saved = sounds.first { it.id == soundId }
        assertEquals("Midnight City", saved.title)
        assertEquals(PostItem.SOUND_SPOTIFY, saved.source)

        val spotifyShortRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice Studio",
                authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                caption = "Night lights with Spotify track",
                location = "Tokyo",
                mediaType = PostItem.MEDIA_SHORT,
                imageKey = StarterShowcase.ASSET_NEON,
                soundTitle = "Midnight City",
                soundAuthorHandle = "M83",
                soundSource = PostItem.SOUND_SPOTIFY,
                soundExternalUrl = "https://open.spotify.com/track/1eyzqe2QqGZUmfcPZtrIyt",
                soundPreviewUrl = "https://p.scdn.co/mp3-preview/sample123",
                soundArtworkUrl = "https://i.scdn.co/image/ab67616d0000b273sample"
            )
        }
        assertTrue("Spotify Short creation failed: ${spotifyShortRes.exceptionOrNull()}", spotifyShortRes.isSuccess)
        val shortId = spotifyShortRes.getOrThrow()

        val observedShort = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observePublicPosts().first { list -> list.any { it.id == shortId } }
                .first { it.id == shortId }
        }
        assertEquals(PostItem.SOUND_SPOTIFY, observedShort.soundSource)
        assertEquals("Midnight City", observedShort.soundTitle)

        // Cross-user read of Alice's imported_sounds must fail
        signInTestUser(BOB_EMAIL)
        val bobRepo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeImportedSounds(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's imported_sounds")
        } catch (e: Exception) {
            val fsException = checkNotNull(e.unwrapFirestoreException()) {
                "Expected FirebaseFirestoreException, got $e"
            }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException.code)
        }

        // Alice can delete her own imported sound
        signInTestUser(ALICE_EMAIL)
        val deleteRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.deleteImportedSound(soundId)
        }
        assertTrue("Delete imported sound failed: ${deleteRes.exceptionOrNull()}", deleteRes.isSuccess)
    }

    @Test
    fun importedVideos_andVideoPost_ownerCrudAndCrossUserIsolation() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)

        val saveRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.saveImportedVideo(
                videoId = "dQw4w9WgXcQ",
                title = "Kyoto Dawn Walk 4K",
                channelName = "Tokyo Drift Films",
                source = PostItem.SOURCE_YOUTUBE,
                watchUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                thumbnailUrl = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                isShort = false
            )
        }
        assertTrue("Save imported video failed: ${saveRes.exceptionOrNull()}", saveRes.isSuccess)
        val videoDocId = saveRes.getOrThrow()

        val imported = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeImportedVideos(aliceUid).first { list -> list.any { it.id == videoDocId } }
        }
        val savedVideo = imported.first { it.id == videoDocId }
        assertEquals("Kyoto Dawn Walk 4K", savedVideo.title)
        assertEquals(PostItem.SOURCE_YOUTUBE, savedVideo.source)

        val videoPostRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice Studio",
                authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                caption = "Imported from YouTube App",
                location = "Kyoto",
                mediaType = PostItem.MEDIA_VIDEO,
                imageKey = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
                videoUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                externalSource = PostItem.SOURCE_YOUTUBE,
                externalUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                externalVideoId = "dQw4w9WgXcQ"
            )
        }
        assertTrue("Video post creation failed: ${videoPostRes.exceptionOrNull()}", videoPostRes.isSuccess)
        val postId = videoPostRes.getOrThrow()

        val observedPost = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observePublicPosts().first { list -> list.any { it.id == postId } }
                .first { it.id == postId }
        }
        assertEquals(PostItem.MEDIA_VIDEO, observedPost.mediaType)
        assertEquals(PostItem.SOURCE_YOUTUBE, observedPost.externalSource)
        assertEquals("dQw4w9WgXcQ", observedPost.externalVideoId)

        // Cross-user read of Alice's imported_videos must fail
        signInTestUser(BOB_EMAIL)
        val bobRepo = PixgramRepository(firestore, auth)
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                bobRepo.observeImportedVideos(aliceUid).first()
            }
            fail("Expected PERMISSION_DENIED when Bob reads Alice's imported_videos")
        } catch (e: Exception) {
            val fsException = checkNotNull(e.unwrapFirestoreException()) {
                "Expected FirebaseFirestoreException, got $e"
            }
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, fsException.code)
        }

        // Alice can delete her own imported video
        signInTestUser(ALICE_EMAIL)
        val deleteRes = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.deleteImportedVideo(videoDocId)
        }
        assertTrue("Delete imported video failed: ${deleteRes.exceptionOrNull()}", deleteRes.isSuccess)
    }

    @Test
    fun socialImports_instagramTiktokFacebook_ownerCrudAndPublicPost() = runBlocking {
        val aliceUid = signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)

        val entries = listOf(
            Triple(PostItem.SOURCE_INSTAGRAM, "ig_C8TestReel", "https://www.instagram.com/reel/C8TestReel/"),
            Triple(PostItem.SOURCE_TIKTOK, "tt_7359123456", "https://www.tiktok.com/@creator/video/7359123456"),
            Triple(PostItem.SOURCE_FACEBOOK, "fb_9876543210", "https://www.facebook.com/reel/9876543210")
        )

        entries.forEach { (source, mediaId, url) ->
            val saveRes = withTimeout(DEFAULT_TIMEOUT_MS) {
                aliceRepo.saveImportedVideo(
                    videoId = mediaId,
                    title = "Imported $source clip",
                    channelName = "creator_$source",
                    source = source,
                    watchUrl = url,
                    thumbnailUrl = StarterShowcase.ASSET_COAST,
                    isShort = source != PostItem.SOURCE_FACEBOOK
                )
            }
            assertTrue("Save $source failed: ${saveRes.exceptionOrNull()}", saveRes.isSuccess)

            val postRes = withTimeout(DEFAULT_TIMEOUT_MS) {
                aliceRepo.createPost(
                    authorHandle = "alice_lens",
                    authorName = "Alice Studio",
                    authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                    caption = "Shared from $source app",
                    location = "Milan",
                    mediaType = if (source == PostItem.SOURCE_FACEBOOK) PostItem.MEDIA_VIDEO else PostItem.MEDIA_SHORT,
                    imageKey = StarterShowcase.ASSET_COAST,
                    videoUrl = url,
                    externalSource = source,
                    externalUrl = url,
                    externalVideoId = mediaId
                )
            }
            assertTrue("Post $source failed: ${postRes.exceptionOrNull()}", postRes.isSuccess)
        }

        val imported = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observeImportedVideos(aliceUid).first { list ->
                list.any { it.source == PostItem.SOURCE_INSTAGRAM } &&
                    list.any { it.source == PostItem.SOURCE_TIKTOK } &&
                    list.any { it.source == PostItem.SOURCE_FACEBOOK }
            }
        }
        assertTrue(imported.size >= 3)
    }

    @Test
    fun createPost_multiSelect100Items_persistsMediaSlidesAndFetchesOrdered() = runBlocking {
        signInTestUser(ALICE_EMAIL)
        val aliceRepo = PixgramRepository(firestore, auth)

        val slides100 = (0 until PostItem.MAX_CAROUSEL_ITEMS).map { idx ->
            val assetKey = when (idx % 4) {
                0 -> StarterShowcase.ASSET_COFFEE
                1 -> StarterShowcase.ASSET_COAST
                2 -> StarterShowcase.ASSET_ARCHITECTURE
                else -> StarterShowcase.ASSET_NEON
            }
            PostMediaItem(
                orderIndex = idx,
                mediaKind = if (idx % 10 == 0) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO,
                mediaKey = assetKey,
                videoUrl = if (idx % 10 == 0) "content://media/external/video/$idx" else "",
                durationLabel = if (idx % 10 == 0) "0:15" else ""
            )
        }

        val createRes = withTimeout(DEFAULT_TIMEOUT_MS * 2) {
            aliceRepo.createPost(
                authorHandle = "alice_lens",
                authorName = "Alice Studio",
                authorAvatarKey = StarterShowcase.ASSET_COFFEE,
                caption = "100-item batch gallery post",
                location = "Milan",
                mediaType = PostItem.MEDIA_PHOTO,
                imageKey = StarterShowcase.ASSET_COFFEE,
                mediaItems = slides100
            )
        }
        assertTrue("100-item createPost failed: ${createRes.exceptionOrNull()}", createRes.isSuccess)
        val postId = createRes.getOrThrow()

        val createdPost = withTimeout(FLOW_TIMEOUT_MS) {
            aliceRepo.observePublicPosts().first { list -> list.any { it.id == postId } }
                .first { it.id == postId }
        }
        assertEquals(100, createdPost.mediaCount)

        val orderedSlides = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.fetchPostMedia(postId)
        }
        assertEquals(100, orderedSlides.size)
        assertEquals(0, orderedSlides.first().orderIndex)
        assertEquals(99, orderedSlides.last().orderIndex)
        assertEquals(PostItem.MEDIA_VIDEO, orderedSlides[0].mediaKind)
        assertEquals(PostItem.MEDIA_PHOTO, orderedSlides[1].mediaKind)

        val deleteRes = withTimeout(DEFAULT_TIMEOUT_MS * 2) {
            aliceRepo.deletePost(postId)
        }
        assertTrue("deletePost failed: ${deleteRes.exceptionOrNull()}", deleteRes.isSuccess)
        val afterDelete = withTimeout(DEFAULT_TIMEOUT_MS) {
            aliceRepo.fetchPostMedia(postId)
        }
        assertTrue("Expected child media slides to be removed on delete", afterDelete.isEmpty())
    }

    private companion object {
        const val ALICE_EMAIL = "alice@pixgram.test"
        const val BOB_EMAIL = "bob@pixgram.test"
        const val DEFAULT_TIMEOUT_MS = 5000L
        const val FLOW_TIMEOUT_MS = 3000L
    }
}
