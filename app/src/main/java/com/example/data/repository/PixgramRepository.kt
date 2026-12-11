package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.StarterShowcase
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.local.AccountPreferencesStore
import com.example.data.model.BookmarkItem
import com.example.data.model.CommentItem
import com.example.data.model.FeedPost
import com.example.data.model.ImportedSoundItem
import com.example.data.model.ImportedVideoItem
import com.example.data.model.LikeRecord
import com.example.data.model.NoteDraft
import com.example.data.model.NoteItem
import com.example.data.model.PixgramDateUtils
import com.example.data.model.PostItem
import com.example.data.model.PostMediaItem
import com.example.data.model.ProfileLinkItem
import com.example.data.model.RepostRecord
import com.example.data.model.SearchHistoryItem
import com.example.data.model.StoryHighlightItem
import com.example.data.model.StoryHighlightSlideItem
import com.example.data.model.StoryItem
import com.example.data.model.StoryPollVoteItem
import com.example.data.model.StoryQuestionAnswerItem
import com.example.data.model.StorySlide
import com.example.data.model.StoryStickersDraft
import com.example.data.model.SubscriptionItem
import com.example.data.model.UserProfile
import com.example.data.model.normalizeStoryLinkUrl
import com.example.data.model.sanitizeNoteDraft
import com.example.data.model.sanitizeProfileLinks
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID

class PixgramRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    private suspend fun requireUserId(forceTokenRefresh: Boolean = false): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        runCatching { user.getIdToken(forceTokenRefresh).await() }
        return user.uid
    }

    private fun isPermissionOrUnauthenticated(error: Throwable): Boolean {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull() ?: return false
        return firestoreError.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            firestoreError.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
    }

    private suspend fun <T> runWithFreshAuthRetry(block: suspend (uid: String) -> T): T {
        val uid = requireUserId(forceTokenRefresh = false)
        return try {
            block(uid)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            if (auth.currentUser != null && isPermissionOrUnauthenticated(e)) {
                val refreshedUid = requireUserId(forceTokenRefresh = true)
                block(refreshedUid)
            } else {
                throw e
            }
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(null)
            return@flow
        }
        val docRef = db.collection("users").document(userId)
        docRef.snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.GET, docRef.path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observePublicPosts(): Flow<List<PostItem>> = flow {
        val uid = requireUserId()
        val path = "posts"
        db.collection(path)
            .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeUserPosts(userId: String): Flow<List<PostItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "posts"
        db.collection(path)
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PostItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun refreshFeedFromServer(userId: String): Result<Unit> {
        val activeUid = auth.currentUser?.uid
        if (activeUid.isNullOrBlank() || activeUid != userId) {
            return Result.failure(IllegalStateException("Session unavailable. Please log in again."))
        }
        var activePath = "posts"
        return try {
            runWithFreshAuthRetry { uid ->
                withTimeout(10_000L) {
                    db.collection("posts")
                        .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
                        .get(Source.SERVER)
                        .await()
                    db.collection("posts")
                        .whereEqualTo("authorId", uid)
                        .get(Source.SERVER)
                        .await()
                    activePath = "stories"
                    db.collection("stories")
                        .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
                        .get(Source.SERVER)
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.LIST, activePath)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, activePath)
            Result.failure(e)
        }
    }

    fun observeStories(): Flow<List<StoryItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "stories"
        db.collection(path)
            .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeUserStories(userId: String): Flow<List<StoryItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "stories"
        db.collection(path)
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observePublicNotes(): Flow<List<NoteItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "notes"
        db.collection(path)
            .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NoteItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeUserNotes(userId: String): Flow<List<NoteItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "notes"
        db.collection(path)
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    NoteItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observePublicStoryHighlights(): Flow<List<StoryHighlightItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "story_highlights"
        db.collection(path)
            .whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StoryHighlightItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeUserStoryHighlights(userId: String): Flow<List<StoryHighlightItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "story_highlights"
        db.collection(path)
            .whereEqualTo("authorId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StoryHighlightItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun fetchStoryHighlightSlides(
        highlightId: String,
        authorId: String
    ): List<StoryHighlightSlideItem> {
        if (!isValidFirestoreId(highlightId) || highlightId.startsWith("starter_")) {
            return emptyList()
        }
        val path = "story_highlights/$highlightId/slides"
        return try {
            val uid = requireUserId()
            val baseQuery = db.collection("story_highlights")
                .document(highlightId)
                .collection("slides")
                .whereEqualTo("highlightId", highlightId)
            val scopedQuery = if (authorId == uid) {
                baseQuery.whereEqualTo("authorId", uid)
            } else {
                baseQuery.whereEqualTo("visibility", PostItem.VISIBILITY_PUBLIC)
            }
            val snapshot = scopedQuery.get().await()
            snapshot.toObjects(
                StoryHighlightSlideItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.orderIndex }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/bookmarks"
        db.collection("users").document(userId).collection("bookmarks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BookmarkItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeWatchLater(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/watch_later"
        db.collection("users").document(userId).collection("watch_later")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BookmarkItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeDownloads(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/downloads"
        db.collection("users").document(userId).collection("downloads")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BookmarkItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeWatchHistory(userId: String): Flow<List<BookmarkItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/watch_history"
        db.collection("users").document(userId).collection("watch_history")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    BookmarkItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/search_history"
        db.collection("users").document(userId).collection("search_history")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SearchHistoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$userId/likes"
        db.collection("users").document(userId).collection("likes")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LikeRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.postId }.toSet()
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeRepostedTargetIds(userId: String): Flow<Set<String>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$userId/reposts"
        db.collection("users").document(userId).collection("reposts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RepostRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).map { it.targetId }.toSet()
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeSubscriptions(userId: String): Flow<List<SubscriptionItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/subscriptions"
        db.collection("users").document(userId).collection("subscriptions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SubscriptionItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observePostComments(postId: String): Flow<List<CommentItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "posts/$postId/comments"
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postId", postId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommentItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun fetchPostMedia(postId: String): List<PostMediaItem> {
        if (!isValidFirestoreId(postId) || postId.startsWith("starter_")) {
            return emptyList()
        }
        val path = "posts/$postId/media"
        return try {
            requireUserId()
            val parentSnap = try {
                db.collection("posts").document(postId).get().await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    e.code == FirebaseFirestoreException.Code.NOT_FOUND
                ) {
                    return emptyList()
                }
                throw e
            }
            if (!parentSnap.exists()) {
                return emptyList()
            }
            val snapshot = db.collection("posts")
                .document(postId)
                .collection("media")
                .get()
                .await()
            snapshot.toObjects(
                PostMediaItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.orderIndex }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    fun observeEditorialComments(userId: String): Flow<List<CommentItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/editorial_comments"
        db.collection("users").document(userId).collection("editorial_comments")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CommentItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeImportedSounds(userId: String): Flow<List<ImportedSoundItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/imported_sounds"
        db.collection("users").document(userId).collection("imported_sounds")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ImportedSoundItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    fun observeImportedVideos(userId: String): Flow<List<ImportedVideoItem>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/imported_videos"
        db.collection("users").document(userId).collection("imported_videos")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ImportedVideoItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun ensureUserProfile(
        displayName: String?,
        email: String?,
        avatarUrl: String?,
        preferredUsername: String? = null,
        applyIfExisting: Boolean = false
    ): Result<Unit> {
        var path = "users"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("users").document(uid)
                path = docRef.path
                val existingSnap = docRef.get().await()
                val sanitizedHandle = sanitizeHandle(
                    preferredUsername?.takeIf { it.isNotBlank() }
                        ?: displayName
                        ?: email?.substringBefore("@")
                        ?: "creator"
                )
                val safeDisplay = displayName?.takeIf { it.isNotBlank() }?.take(60) ?: "Pixgram Creator"
                if (!existingSnap.exists()) {
                    val payload = buildMap<String, Any> {
                        put("userId", uid)
                        put("username", sanitizedHandle)
                        put("displayName", safeDisplay)
                        put("bio", "Visual storyteller on Pixgram")
                        put("avatarCaption", "Studio profile portrait")
                        if (!avatarUrl.isNullOrBlank()) put("avatarKey", avatarUrl.take(200000))
                        if (!email.isNullOrBlank()) put("email", email.take(120))
                        put("accountPrivacy", PostItem.VISIBILITY_PUBLIC)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(payload).await()
                    runCatching { seedInitialSubscriptionsIfEmpty(uid) }
                } else if (applyIfExisting || !existingSnap.contains("userId") || existingSnap.getTimestamp("createdAt") == null) {
                    val updates = buildMap<String, Any> {
                        if (!existingSnap.contains("userId")) {
                            put("userId", uid)
                        }
                        if (existingSnap.getTimestamp("createdAt") == null) {
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        if (!preferredUsername.isNullOrBlank()) {
                            put("username", sanitizedHandle)
                        } else if (existingSnap.getString("username").orEmpty().length < 2) {
                            put("username", sanitizedHandle)
                        }
                        if (!displayName.isNullOrBlank()) {
                            put("displayName", displayName.trim().take(60))
                        } else if (existingSnap.getString("displayName").isNullOrBlank()) {
                            put("displayName", safeDisplay)
                        }
                        if (!email.isNullOrBlank()) {
                            put("email", email.trim().take(120))
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialSubscriptionsIfEmpty(uid: String) {
        val subsRef = db.collection("users").document(uid).collection("subscriptions")
        val existing = subsRef.limit(1).get().await()
        if (existing.isEmpty) {
            val initialCreators = StarterShowcase.creators.take(2)
            initialCreators.forEachIndexed { index, creator ->
                val payload = mapOf(
                    "creatorHandle" to creator.handle,
                    "creatorName" to creator.displayName,
                    "avatarKey" to creator.avatarKey,
                    "hasUnread" to (index == 0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                subsRef.document(creator.handle).set(payload).await()
            }
        }
    }

    suspend fun updateUserProfile(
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
        clearProfileMusic: Boolean = false
    ): Result<Unit> {
        var path = "users"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("users").document(uid)
                path = docRef.path
                val cleanHandle = sanitizeHandle(username)
                val cleanDisplay = displayName.trim().ifEmpty { "Pixgram Creator" }.take(60)
                val cleanBio = bio.trim().take(200)
                val sanitizedLinksMaps = profileLinks?.let { links ->
                    sanitizeProfileLinks(links).map { link ->
                        mapOf(
                            "id" to link.id,
                            "platform" to link.platform,
                            "label" to link.label,
                            "url" to link.url
                        )
                    }
                }
                val resolvedMusicSource = when (profileMusicSource?.trim()) {
                    PostItem.SOUND_ORIGINAL -> PostItem.SOUND_ORIGINAL
                    PostItem.SOUND_SPOTIFY -> PostItem.SOUND_SPOTIFY
                    PostItem.SOUND_AUDIO -> PostItem.SOUND_AUDIO
                    else -> if (!profileMusicTitle.isNullOrBlank()) PostItem.SOUND_AUDIO else ""
                }
                val existingSnap = docRef.get().await()
                if (!existingSnap.exists()) {
                    val createPayload = buildMap<String, Any> {
                        put("userId", uid)
                        put("username", cleanHandle)
                        put("displayName", cleanDisplay)
                        put("bio", cleanBio)
                        put("avatarCaption", avatarCaption?.trim()?.take(200) ?: "Studio profile portrait")
                        if (avatarKey != null) {
                            put("avatarKey", avatarKey.take(200000))
                        }
                        if (clearBannerImage) {
                            put("bannerImageKey", "")
                        } else if (bannerImageKey != null) {
                            put("bannerImageKey", bannerImageKey.take(200000))
                        }
                        if (!email.isNullOrBlank()) {
                            put("email", email.trim().take(120))
                        }
                        if (sanitizedLinksMaps != null) {
                            put("profileLinks", sanitizedLinksMaps)
                        }
                        if (clearProfileMusic) {
                            put("profileMusicTitle", "")
                            put("profileMusicArtist", "")
                            put("profileMusicSource", "")
                            put("profileMusicExternalUrl", "")
                            put("profileMusicPreviewUrl", "")
                            put("profileMusicArtworkKey", "")
                        } else if (profileMusicTitle != null) {
                            val cleanTitle = profileMusicTitle.trim().take(120)
                            put("profileMusicTitle", cleanTitle)
                            put("profileMusicArtist", profileMusicArtist.orEmpty().trim().take(80))
                            put("profileMusicSource", if (cleanTitle.isBlank()) "" else resolvedMusicSource)
                            put("profileMusicExternalUrl", profileMusicExternalUrl.orEmpty().trim().take(300))
                            put("profileMusicPreviewUrl", profileMusicPreviewUrl.orEmpty().trim().take(300))
                            put("profileMusicArtworkKey", profileMusicArtworkKey.orEmpty().trim().take(400))
                        }
                        put("accountPrivacy", PostItem.VISIBILITY_PUBLIC)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(createPayload).await()
                } else {
                    val updates = buildMap<String, Any> {
                        if (!existingSnap.contains("userId")) {
                            put("userId", uid)
                        }
                        if (existingSnap.getTimestamp("createdAt") == null) {
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        put("username", cleanHandle)
                        put("displayName", cleanDisplay)
                        put("bio", cleanBio)
                        if (avatarKey != null) {
                            put("avatarKey", avatarKey.take(200000))
                        }
                        if (avatarCaption != null) {
                            put("avatarCaption", avatarCaption.trim().take(200))
                        }
                        if (clearBannerImage) {
                            put("bannerImageKey", "")
                        } else if (bannerImageKey != null) {
                            put("bannerImageKey", bannerImageKey.take(200000))
                        }
                        if (!email.isNullOrBlank()) {
                            put("email", email.trim().take(120))
                        }
                        if (sanitizedLinksMaps != null) {
                            put("profileLinks", sanitizedLinksMaps)
                        }
                        if (clearProfileMusic) {
                            put("profileMusicTitle", "")
                            put("profileMusicArtist", "")
                            put("profileMusicSource", "")
                            put("profileMusicExternalUrl", "")
                            put("profileMusicPreviewUrl", "")
                            put("profileMusicArtworkKey", "")
                        } else if (profileMusicTitle != null) {
                            val cleanTitle = profileMusicTitle.trim().take(120)
                            put("profileMusicTitle", cleanTitle)
                            put("profileMusicArtist", profileMusicArtist.orEmpty().trim().take(80))
                            put("profileMusicSource", if (cleanTitle.isBlank()) "" else resolvedMusicSource)
                            put("profileMusicExternalUrl", profileMusicExternalUrl.orEmpty().trim().take(300))
                            put("profileMusicPreviewUrl", profileMusicPreviewUrl.orEmpty().trim().take(300))
                            put("profileMusicArtworkKey", profileMusicArtworkKey.orEmpty().trim().take(400))
                        }
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountPrivacy(isPrivate: Boolean): Result<Unit> {
        var path = "users"
        return try {
            runWithFreshAuthRetry { uid ->
                val privacyValue = if (isPrivate) PostItem.VISIBILITY_PRIVATE else PostItem.VISIBILITY_PUBLIC
                val docRef = db.collection("users").document(uid)
                path = docRef.path
                val existingSnap = docRef.get().await()
                if (!existingSnap.exists()) {
                    val bootstrapUser = auth.currentUser
                    ensureUserProfile(
                        displayName = bootstrapUser?.displayName,
                        email = bootstrapUser?.email,
                        avatarUrl = bootstrapUser?.photoUrl?.toString()
                    ).getOrThrow()
                }
                val privacyUpdates = buildMap<String, Any> {
                    if (existingSnap.exists()) {
                        if (!existingSnap.contains("userId")) put("userId", uid)
                        if (existingSnap.getTimestamp("createdAt") == null) {
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        if (existingSnap.getString("username").orEmpty().length < 2) {
                            put("username", sanitizeHandle(auth.currentUser?.displayName ?: "creator"))
                        }
                        if (existingSnap.getString("displayName").isNullOrBlank()) {
                            put("displayName", auth.currentUser?.displayName?.take(60) ?: "Pixgram Creator")
                        }
                    }
                    put("accountPrivacy", privacyValue)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(privacyUpdates).await()

                // Sync existing posts authored by this user so Private/Public matches account privacy
                val postsSnap = db.collection("posts")
                    .whereEqualTo("authorId", uid)
                    .get()
                    .await()
                val docsToUpdate = postsSnap.documents.filter { it.getString("visibility") != privacyValue }
                docsToUpdate.forEach { doc ->
                    try {
                        doc.reference.update(
                            mapOf(
                                "visibility" to privacyValue,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (postSyncError: Exception) {
                        Log.w(TAG, "Skipped post visibility sync for ${doc.id}", postSyncError)
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostCaption(
        postId: String,
        caption: String
    ): Result<Unit> {
        if (!isValidFirestoreId(postId) || postId.startsWith("starter_")) {
            return Result.failure(IllegalStateException("Only your own posts can be edited."))
        }
        val docRef = db.collection("posts").document(postId)
        return try {
            val failure: IllegalStateException? = runWithFreshAuthRetry { uid ->
                val snap = docRef.get().await()
                if (!snap.exists() || snap.getString("authorId") != uid) {
                    IllegalStateException("Only the post author can edit its caption.")
                } else {
                    docRef.update(
                        mapOf(
                            "caption" to caption.trim().take(500),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    null
                }
            }
            if (failure != null) Result.failure(failure) else Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        authorHandle: String,
        authorName: String,
        authorAvatarKey: String,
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
        repostOfId: String = "",
        repostOfAuthorHandle: String = "",
        repostOfKind: String = "",
        visibility: String = PostItem.VISIBILITY_PUBLIC,
        mediaItems: List<PostMediaItem> = emptyList()
    ): Result<String> {
        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection("posts").document(postId)
        return try {
            runWithFreshAuthRetry { uid ->
                val safeHandle = sanitizeHandle(authorHandle)
                val resolvedMediaType = when (mediaType) {
                    PostItem.MEDIA_SHORT -> PostItem.MEDIA_SHORT
                    PostItem.MEDIA_VIDEO -> PostItem.MEDIA_VIDEO
                    else -> PostItem.MEDIA_PHOTO
                }
                val cappedSlides = mediaItems.take(PostItem.MAX_CAROUSEL_ITEMS)
                val effectiveMediaCount = if (cappedSlides.isNotEmpty()) cappedSlides.size else 1
                val coverImageKey = (cappedSlides.firstOrNull()?.mediaKey?.ifBlank { imageKey } ?: imageKey)
                    .ifBlank { StarterShowcase.ASSET_COFFEE }
                val coverVideoUrl = cappedSlides.firstOrNull()?.videoUrl?.ifBlank { videoUrl } ?: videoUrl

            val isShort = resolvedMediaType == PostItem.MEDIA_SHORT
            val resolvedSoundTitle = if (isShort) {
                soundTitle.trim().ifEmpty { "Original sound - $safeHandle" }.take(120)
            } else {
                ""
            }
            val resolvedSoundAuthor = if (isShort) {
                soundAuthorHandle.trim().ifEmpty { safeHandle }.take(80)
            } else {
                ""
            }
            val resolvedSoundSource = if (isShort) {
                soundSource.trim().ifEmpty { PostItem.SOUND_ORIGINAL }
            } else {
                ""
            }
            val resolvedExtSource = when (externalSource.trim()) {
                PostItem.SOURCE_YOUTUBE -> PostItem.SOURCE_YOUTUBE
                PostItem.SOURCE_INSTAGRAM -> PostItem.SOURCE_INSTAGRAM
                PostItem.SOURCE_TIKTOK -> PostItem.SOURCE_TIKTOK
                PostItem.SOURCE_FACEBOOK -> PostItem.SOURCE_FACEBOOK
                PostItem.SOURCE_GALLERY -> PostItem.SOURCE_GALLERY
                else -> ""
            }
            val allowedFilters = setOf("ORIGINAL", "WARM_SUNSET", "NOIR_BW", "NEON_POP", "VIVID_FILM", "COOL_FADE")
            val resolvedFilter = filterPreset.trim().uppercase().takeIf { it in allowedFilters } ?: ""
            val allowedEffects = setOf("NONE", "VIGNETTE", "CINEMA_BARS", "GLOW", "SLOW_MO", "FAST_2X")
            val resolvedEffect = effectPreset.trim().uppercase().takeIf { it in allowedEffects } ?: ""
            val allowedTextStyles = setOf("WHITE_PILL", "DARK_PILL", "ACCENT_BANNER", "CLEAN")
            val resolvedTextStyle = overlayTextStyle.trim().uppercase().takeIf { it in allowedTextStyles } ?: ""
            val cleanOverlayText = overlayText.trim().take(120)
            val cleanOverlaySticker = overlaySticker.trim().take(60)
            val cleanRemixPostId = remixSourcePostId.trim().take(128)
            val cleanRemixAuthor = remixAuthorHandle.trim().removePrefix("@").take(40)
            val cleanRepostOfId = repostOfId.trim().take(128)
            val cleanRepostOfAuthor = repostOfAuthorHandle.trim().removePrefix("@").take(40)
            val allowedRepostKinds = setOf(
                PostItem.REPOST_KIND_PHOTO,
                PostItem.REPOST_KIND_VIDEO,
                PostItem.REPOST_KIND_POST,
                PostItem.REPOST_KIND_SHORT,
                PostItem.REPOST_KIND_STORY
            )
            val cleanRepostOfKind = repostOfKind.trim().lowercase().takeIf { it in allowedRepostKinds } ?: ""

            val payload = buildMap<String, Any> {
                put("authorId", uid)
                put("authorHandle", safeHandle)
                put("authorName", authorName.trim().ifEmpty { "Creator" }.take(60))
                put("authorAvatarKey", authorAvatarKey.take(200000))
                put("caption", caption.trim().take(500))
                put("location", location.trim().take(80))
                put("mediaType", resolvedMediaType)
                put("imageKey", coverImageKey.take(500000))
                if (coverVideoUrl.isNotBlank()) put("videoUrl", coverVideoUrl.trim().take(1500))
                if (resolvedExtSource.isNotEmpty()) put("externalSource", resolvedExtSource)
                if (externalUrl.isNotBlank()) put("externalUrl", externalUrl.trim().take(400))
                if (externalVideoId.isNotBlank()) put("externalVideoId", externalVideoId.trim().take(64))
                if (resolvedSoundTitle.isNotEmpty()) put("soundTitle", resolvedSoundTitle)
                if (resolvedSoundAuthor.isNotEmpty()) put("soundAuthorHandle", resolvedSoundAuthor)
                if (resolvedSoundSource.isNotEmpty()) put("soundSource", resolvedSoundSource)
                if (isShort && soundExternalUrl.isNotBlank()) put("soundExternalUrl", soundExternalUrl.trim().take(300))
                if (isShort && soundPreviewUrl.isNotBlank()) put("soundPreviewUrl", soundPreviewUrl.trim().take(300))
                if (isShort && soundArtworkUrl.isNotBlank()) put("soundArtworkUrl", soundArtworkUrl.trim().take(400))
                if (isShort && resolvedFilter.isNotEmpty()) put("filterPreset", resolvedFilter)
                if (isShort && resolvedEffect.isNotEmpty()) put("effectPreset", resolvedEffect)
                if (isShort && cleanOverlayText.isNotEmpty()) put("overlayText", cleanOverlayText)
                if (isShort && resolvedTextStyle.isNotEmpty()) put("overlayTextStyle", resolvedTextStyle)
                if (isShort && cleanOverlaySticker.isNotEmpty()) put("overlaySticker", cleanOverlaySticker)
                if (isShort && cleanRemixPostId.isNotEmpty()) put("remixSourcePostId", cleanRemixPostId)
                if (isShort && cleanRemixAuthor.isNotEmpty()) put("remixAuthorHandle", cleanRemixAuthor)
                if (cleanRepostOfId.isNotEmpty()) put("repostOfId", cleanRepostOfId)
                if (cleanRepostOfAuthor.isNotEmpty()) put("repostOfAuthorHandle", cleanRepostOfAuthor)
                if (cleanRepostOfKind.isNotEmpty()) put("repostOfKind", cleanRepostOfKind)
                val resolvedVisibility = if (visibility == PostItem.VISIBILITY_PRIVATE) {
                    PostItem.VISIBILITY_PRIVATE
                } else {
                    PostItem.VISIBILITY_PUBLIC
                }
                put("visibility", resolvedVisibility)
                put("likesCount", 0L)
                put("commentsCount", 0L)
                put("repostsCount", 0L)
                put("mediaCount", effectiveMediaCount)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()

            if (cappedSlides.size > 1) {
                val mediaCollection = docRef.collection("media")
                cappedSlides.chunked(40).forEachIndexed { batchIdx, chunk ->
                    val batch = db.batch()
                    chunk.forEachIndexed { localIdx, slide ->
                        val orderIdx = batchIdx * 40 + localIdx
                        val slideDocId = String.format(java.util.Locale.US, "slide_%03d", orderIdx)
                        val slidePayload = buildMap<String, Any> {
                            put("postId", postId)
                            put("authorId", uid)
                            put("orderIndex", orderIdx)
                            put(
                                "mediaKind",
                                if (slide.mediaKind == PostItem.MEDIA_VIDEO) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO
                            )
                            put("mediaKey", slide.mediaKey.ifBlank { StarterShowcase.ASSET_COFFEE }.take(500000))
                            if (slide.videoUrl.isNotBlank()) put("videoUrl", slide.videoUrl.trim().take(1500))
                            if (slide.durationLabel.isNotBlank()) put("durationLabel", slide.durationLabel.trim().take(24))
                            put("createdAt", FieldValue.serverTimestamp())
                        }
                        batch.set(mediaCollection.document(slideDocId), slidePayload)
                    }
                    batch.commit().await()
                }
            }

                Result.success(postId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun repostMedia(
        targetId: String,
        targetKind: String,
        originalAuthorHandle: String,
        reposterHandle: String,
        reposterName: String,
        reposterAvatarKey: String,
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
        visibility: String = PostItem.VISIBILITY_PUBLIC,
        mediaItems: List<PostMediaItem> = emptyList(),
        isRemoteCommunityPost: Boolean = false
    ): Result<String> {
        val safeTargetId = toSafeDocId(targetId)
        if (!isValidFirestoreId(safeTargetId)) {
            return Result.failure(IllegalArgumentException("Invalid repost target identifier."))
        }
        val allowedKinds = setOf(
            PostItem.REPOST_KIND_PHOTO,
            PostItem.REPOST_KIND_VIDEO,
            PostItem.REPOST_KIND_POST,
            PostItem.REPOST_KIND_SHORT,
            PostItem.REPOST_KIND_STORY
        )
        val resolvedKind = targetKind.trim().lowercase().takeIf { it in allowedKinds } ?: PostItem.REPOST_KIND_POST
        val createRes = createPost(
            authorHandle = reposterHandle,
            authorName = reposterName,
            authorAvatarKey = reposterAvatarKey,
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
            repostOfId = safeTargetId,
            repostOfAuthorHandle = originalAuthorHandle,
            repostOfKind = resolvedKind,
            visibility = visibility,
            mediaItems = mediaItems
        )
        if (createRes.isFailure) {
            return createRes
        }
        val repostPostId = createRes.getOrThrow()
        var opPath = "users/reposts/$safeTargetId"
        return try {
            runWithFreshAuthRetry { uid ->
                val repostRef = db.collection("users").document(uid).collection("reposts").document(safeTargetId)
                opPath = repostRef.path
                repostRef.set(
                    mapOf(
                        "targetId" to safeTargetId,
                        "targetKind" to resolvedKind,
                        "repostPostId" to repostPostId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (isRemoteCommunityPost && !safeTargetId.startsWith("starter_")) {
                    try {
                        val targetPostRef = db.collection("posts").document(safeTargetId)
                        val snap = targetPostRef.get().await()
                        if (snap.exists()) {
                            val currentCount = snap.getLong("repostsCount") ?: 0L
                            targetPostRef.update(
                                mapOf(
                                    "repostsCount" to (currentCount + 1L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (counterErr: Exception) {
                        Log.w(TAG, "Non-fatal repostsCount increment skipped for $safeTargetId", counterErr)
                    }
                }
            }
            Result.success(repostPostId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun saveImportedSound(
        soundId: String,
        title: String,
        artistName: String,
        source: String,
        externalUrl: String,
        previewUrl: String,
        artworkKey: String,
        durationMs: Long
    ): Result<String> {
        var opPath = "users/imported_sounds"
        return try {
            val savedId = runWithFreshAuthRetry { uid ->
                val cleanId = soundId
                    .lowercase()
                    .replace(Regex("[^a-z0-9_\\-]"), "_")
                    .trim('_')
                    .take(64)
                    .ifEmpty { "snd_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
                val docRef = db.collection("users").document(uid).collection("imported_sounds").document(cleanId)
                opPath = docRef.path
                val resolvedSource = if (source in setOf(PostItem.SOUND_ORIGINAL, PostItem.SOUND_SPOTIFY, PostItem.SOUND_AUDIO)) {
                    source
                } else {
                    PostItem.SOUND_SPOTIFY
                }
                val payload = mapOf(
                    "soundId" to cleanId,
                    "title" to title.trim().ifEmpty { "Imported Audio" }.take(120),
                    "artistName" to artistName.trim().ifEmpty { "Spotify" }.take(80),
                    "source" to resolvedSource,
                    "externalUrl" to externalUrl.trim().take(300),
                    "previewUrl" to previewUrl.trim().take(300),
                    "artworkKey" to artworkKey.trim().take(400),
                    "durationMs" to durationMs.coerceIn(0L, 3_600_000L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                cleanId
            }
            Result.success(savedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteImportedSound(soundId: String): Result<Unit> {
        val cleanId = toSafeDocId(soundId)
        if (!isValidFirestoreId(cleanId)) {
            return Result.success(Unit)
        }
        var opPath = "users/imported_sounds/$cleanId"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("users").document(uid).collection("imported_sounds").document(cleanId)
                opPath = docRef.path
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun saveImportedVideo(
        videoId: String,
        title: String,
        channelName: String,
        source: String,
        watchUrl: String,
        thumbnailUrl: String,
        isShort: Boolean
    ): Result<String> {
        var opPath = "users/imported_videos"
        return try {
            val savedId = runWithFreshAuthRetry { uid ->
                val cleanId = videoId
                    .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    .trim('_')
                    .take(64)
                    .ifEmpty { "yt_${UUID.randomUUID().toString().replace("-", "").take(11)}" }
                val docRef = db.collection("users").document(uid).collection("imported_videos").document(cleanId)
                opPath = docRef.path
                val resolvedSource = when (source.trim().lowercase()) {
                    PostItem.SOURCE_YOUTUBE -> PostItem.SOURCE_YOUTUBE
                    PostItem.SOURCE_INSTAGRAM -> PostItem.SOURCE_INSTAGRAM
                    PostItem.SOURCE_TIKTOK -> PostItem.SOURCE_TIKTOK
                    PostItem.SOURCE_FACEBOOK -> PostItem.SOURCE_FACEBOOK
                    "device" -> "device"
                    else -> PostItem.SOURCE_YOUTUBE
                }
                val payload = mapOf(
                    "videoId" to cleanId,
                    "title" to title.trim().ifEmpty { "Imported Media" }.take(140),
                    "channelName" to channelName.trim().ifEmpty { resolvedSource }.take(80),
                    "source" to resolvedSource,
                    "watchUrl" to watchUrl.trim().take(400),
                    "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                    "isShort" to isShort,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                cleanId
            }
            Result.success(savedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteImportedVideo(videoId: String): Result<Unit> {
        val cleanId = toSafeDocId(videoId)
        if (!isValidFirestoreId(cleanId)) {
            return Result.success(Unit)
        }
        var opPath = "users/imported_videos/$cleanId"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("users").document(uid).collection("imported_videos").document(cleanId)
                opPath = docRef.path
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        if (!isValidFirestoreId(postId) || postId.startsWith("starter_")) {
            return Result.success(Unit)
        }
        var opPath = "posts/$postId"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("posts").document(postId)
                opPath = docRef.path
                val snap = docRef.get().await()
                if (snap.exists() && snap.getString("authorId") == uid) {
                    val mediaSnap = docRef.collection("media").get().await()
                    mediaSnap.documents.chunked(100).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                    docRef.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        postId: String,
        currentlyLiked: Boolean,
        isCommunityPost: Boolean,
        currentLikesCount: Long
    ): Result<Boolean> {
        val safePostId = toSafeDocId(postId)
        if (!isValidFirestoreId(safePostId)) {
            return Result.failure(IllegalArgumentException("Invalid post identifier."))
        }
        var opPath = "users/likes/$safePostId"
        return try {
            val nextState = runWithFreshAuthRetry { uid ->
                val likeRef = db.collection("users").document(uid).collection("likes").document(safePostId)
                opPath = likeRef.path
                val isRemotePost = isCommunityPost && !safePostId.startsWith("starter_")
                if (currentlyLiked) {
                    likeRef.delete().await()
                    if (isRemotePost) {
                        try {
                            val postRef = db.collection("posts").document(safePostId)
                            val postSnap = postRef.get().await()
                            if (postSnap.exists()) {
                                val existingCount = postSnap.getLong("likesCount") ?: currentLikesCount
                                val newCount = (existingCount - 1L).coerceAtLeast(0L)
                                postRef.update(
                                    mapOf(
                                        "likesCount" to newCount,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (counterErr: Exception) {
                            Log.w(TAG, "Non-fatal likesCount decrement skipped for $safePostId", counterErr)
                        }
                    }
                    false
                } else {
                    likeRef.set(
                        mapOf(
                            "postId" to safePostId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (isRemotePost) {
                        try {
                            val postRef = db.collection("posts").document(safePostId)
                            val postSnap = postRef.get().await()
                            if (postSnap.exists()) {
                                val existingCount = postSnap.getLong("likesCount") ?: currentLikesCount
                                postRef.update(
                                    mapOf(
                                        "likesCount" to (existingCount + 1L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (counterErr: Exception) {
                            Log.w(TAG, "Non-fatal likesCount increment skipped for $safePostId", counterErr)
                        }
                    }
                    true
                }
            }
            Result.success(nextState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(post: FeedPost): Result<Boolean> {
        val safePostId = toSafeDocId(post.id)
        if (!isValidFirestoreId(safePostId)) {
            return Result.failure(IllegalArgumentException("Invalid post identifier."))
        }
        var opPath = "users/bookmarks/$safePostId"
        return try {
            val saved = runWithFreshAuthRetry { uid ->
                val bookmarkRef = db.collection("users").document(uid).collection("bookmarks").document(safePostId)
                opPath = bookmarkRef.path
                if (post.isBookmarked) {
                    bookmarkRef.delete().await()
                    false
                } else {
                    bookmarkRef.set(post.copy(id = safePostId).toBookmarkPayload()).await()
                    true
                }
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun toggleWatchLater(post: FeedPost): Result<Boolean> {
        val safePostId = toSafeDocId(post.id)
        if (!isValidFirestoreId(safePostId)) {
            return Result.failure(IllegalArgumentException("Invalid post identifier."))
        }
        var opPath = "users/watch_later/$safePostId"
        return try {
            val saved = runWithFreshAuthRetry { uid ->
                val watchLaterRef = db.collection("users").document(uid).collection("watch_later").document(safePostId)
                opPath = watchLaterRef.path
                if (post.isWatchLater) {
                    watchLaterRef.delete().await()
                    false
                } else {
                    watchLaterRef.set(post.copy(id = safePostId).toBookmarkPayload()).await()
                    true
                }
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDownloadOffline(
        post: FeedPost,
        prefsStore: AccountPreferencesStore? = null
    ): Result<Boolean> {
        val safePostId = toSafeDocId(post.id)
        if (!isValidFirestoreId(safePostId)) {
            return Result.failure(IllegalArgumentException("Invalid post identifier."))
        }
        var opPath = "users/downloads/$safePostId"
        return try {
            val saved = runWithFreshAuthRetry { uid ->
                val downloadRef = db.collection("users").document(uid).collection("downloads").document(safePostId)
                opPath = downloadRef.path
                if (post.isDownloaded) {
                    downloadRef.delete().await()
                    prefsStore?.removeOfflinePostBundle(safePostId)
                    false
                } else {
                    downloadRef.set(post.copy(id = safePostId).toBookmarkPayload()).await()
                    prefsStore?.saveOfflinePostBundle(
                        BookmarkItem(
                            id = safePostId,
                            postId = safePostId,
                            authorHandle = post.authorHandle.take(40),
                            authorName = post.authorName.take(60),
                            caption = post.caption.take(500),
                            imageKey = post.imageKey.take(500000),
                            videoUrl = post.videoUrl.take(1500),
                            mediaType = post.mediaType
                        )
                    )
                    true
                }
            }
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun recordWatchHistory(post: FeedPost): Result<Unit> {
        val safePostId = toSafeDocId(post.id)
        if (!isValidFirestoreId(safePostId)) {
            return Result.success(Unit)
        }
        var opPath = "users/watch_history/$safePostId"
        return try {
            runWithFreshAuthRetry { uid ->
                val historyRef = db.collection("users").document(uid).collection("watch_history").document(safePostId)
                opPath = historyRef.path
                historyRef.set(post.copy(id = safePostId).toBookmarkPayload()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun clearWatchHistory(): Result<Unit> {
        var opPath = "users/watch_history"
        return try {
            runWithFreshAuthRetry { uid ->
                val colRef = db.collection("users").document(uid).collection("watch_history")
                opPath = colRef.path
                val snap = colRef.get().await()
                snap.documents.forEach { it.reference.delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun addSearchHistory(queryText: String, thumbnailKey: String = ""): Result<String> {
        var opPath = "users/search_history"
        val trimmed = queryText.trim().take(120)
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Empty search query"))
        return try {
            val savedEntryId = runWithFreshAuthRetry { uid ->
                val entryId = "q_${trimmed.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(64).ifEmpty { UUID.randomUUID().toString().take(12) }}"
                val docRef = db.collection("users").document(uid).collection("search_history").document(entryId)
                opPath = docRef.path
                val payload = mapOf(
                    "queryText" to trimmed,
                    "thumbnailKey" to thumbnailKey.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                entryId
            }
            Result.success(savedEntryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistoryEntry(entryId: String): Result<Unit> {
        if (!isValidFirestoreId(entryId)) return Result.success(Unit)
        var opPath = "users/search_history/$entryId"
        return try {
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("users").document(uid).collection("search_history").document(entryId)
                opPath = docRef.path
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun clearSearchHistory(): Result<Unit> {
        var opPath = "users/search_history"
        return try {
            runWithFreshAuthRetry { uid ->
                val colRef = db.collection("users").document(uid).collection("search_history")
                opPath = colRef.path
                val snap = colRef.get().await()
                snap.documents.forEach { it.reference.delete().await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    private fun FeedPost.toBookmarkPayload(): Map<String, Any> = mapOf(
        "postId" to id,
        "authorHandle" to authorHandle.ifBlank { "creator" }.take(40),
        "authorName" to authorName.ifBlank { "Creator" }.take(60),
        "caption" to caption.take(500),
        "imageKey" to imageKey.ifBlank { StarterShowcase.ASSET_COFFEE }.take(500000),
        "mediaType" to when (mediaType) {
            PostItem.MEDIA_SHORT -> PostItem.MEDIA_SHORT
            PostItem.MEDIA_VIDEO -> PostItem.MEDIA_VIDEO
            else -> PostItem.MEDIA_PHOTO
        },
        "createdAt" to FieldValue.serverTimestamp()
    )

    suspend fun toggleSubscription(
        creatorHandle: String,
        creatorName: String,
        avatarKey: String,
        currentlySubscribed: Boolean
    ): Result<Boolean> {
        var opPath = "users/subscriptions"
        return try {
            val nextState = runWithFreshAuthRetry { uid ->
                val safeHandle = sanitizeHandle(creatorHandle)
                val subRef = db.collection("users").document(uid).collection("subscriptions").document(safeHandle)
                opPath = subRef.path
                if (currentlySubscribed) {
                    subRef.delete().await()
                    false
                } else {
                    val payload = mapOf(
                        "creatorHandle" to safeHandle,
                        "creatorName" to creatorName.ifBlank { safeHandle }.take(60),
                        "avatarKey" to avatarKey.take(500),
                        "hasUnread" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    subRef.set(payload).await()
                    true
                }
            }
            Result.success(nextState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun markSubscriptionsRead(subscriptions: List<SubscriptionItem>): Result<Unit> {
        var opPath = "users/subscriptions"
        val unread = subscriptions.filter { it.hasUnread }
        if (unread.isEmpty()) return Result.success(Unit)
        return try {
            runWithFreshAuthRetry { uid ->
                opPath = "users/$uid/subscriptions"
                unread.forEach { sub ->
                    val safeHandle = sanitizeHandle(sub.creatorHandle)
                    if (!isValidFirestoreId(safeHandle)) return@forEach
                    val ref = db.collection("users").document(uid)
                        .collection("subscriptions").document(safeHandle)
                    if (ref.get().await().exists()) {
                        ref.update(
                            mapOf(
                                "hasUnread" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        isCommunityPost: Boolean,
        currentCommentsCount: Long,
        authorHandle: String,
        text: String,
        gifKey: String = "",
        gifLabel: String = ""
    ): Result<String> {
        val safePostId = toSafeDocId(postId)
        if (!isValidFirestoreId(safePostId)) {
            return Result.failure(IllegalArgumentException("Invalid post identifier."))
        }
        var opPath = "posts/$safePostId/comments"
        return try {
            val trimmed = text.trim().take(300)
            val cleanGifKey = gifKey.trim().take(500000)
            val cleanGifLabel = gifLabel.trim().take(60)
            if (trimmed.isEmpty() && cleanGifKey.isEmpty()) {
                return Result.failure(IllegalArgumentException("Comment cannot be empty"))
            }
            val commentId = runWithFreshAuthRetry { uid ->
                val isRemotePost = isCommunityPost && !safePostId.startsWith("starter_")
                if (isRemotePost) {
                    val postSnap = try {
                        db.collection("posts").document(safePostId).get().await()
                    } catch (e: FirebaseFirestoreException) {
                        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            throw IllegalStateException("This post is private or no longer available.")
                        }
                        throw e
                    }
                    if (!postSnap.exists()) {
                        throw IllegalStateException("This post is no longer available.")
                    }
                }
                val newCommentId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val docRef = if (isRemotePost) {
                    db.collection("posts").document(safePostId).collection("comments").document(newCommentId)
                } else {
                    db.collection("users").document(uid).collection("editorial_comments").document(newCommentId)
                }
                opPath = docRef.path
                val payload = buildMap<String, Any> {
                    put("postId", safePostId)
                    put("authorId", uid)
                    put("authorHandle", sanitizeHandle(authorHandle))
                    put("text", trimmed)
                    if (cleanGifKey.isNotEmpty()) {
                        put("gifKey", cleanGifKey)
                        if (cleanGifLabel.isNotEmpty()) {
                            put("gifLabel", cleanGifLabel)
                        }
                    }
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                if (isRemotePost) {
                    try {
                        val postRef = db.collection("posts").document(safePostId)
                        val postSnap = postRef.get().await()
                        if (postSnap.exists()) {
                            val existingCount = postSnap.getLong("commentsCount") ?: currentCommentsCount
                            postRef.update(
                                mapOf(
                                    "commentsCount" to (existingCount + 1L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (counterErr: Exception) {
                        Log.w(TAG, "Non-fatal commentsCount increment skipped for $safePostId", counterErr)
                    }
                }
                newCommentId
            }
            Result.success(commentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        authorHandle: String,
        authorAvatarKey: String,
        imageKey: String,
        caption: String,
        visibility: String = PostItem.VISIBILITY_PUBLIC,
        mediaKind: String = PostItem.MEDIA_PHOTO,
        videoUrl: String = "",
        externalSource: String = "",
        externalUrl: String = "",
        stickers: StoryStickersDraft = StoryStickersDraft()
    ): Result<String> {
        var opPath = "stories"
        return try {
            val storyId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            runWithFreshAuthRetry { uid ->
                val docRef = db.collection("stories").document(storyId)
                opPath = docRef.path
                val resolvedVisibility = if (visibility == PostItem.VISIBILITY_PRIVATE) {
                    PostItem.VISIBILITY_PRIVATE
                } else {
                    PostItem.VISIBILITY_PUBLIC
                }
                val cleanVideoUrl = videoUrl.trim().take(1500)
                val cleanExternalUrl = externalUrl.trim().take(400)
                val resolvedMediaKind = if (mediaKind == PostItem.MEDIA_VIDEO || cleanVideoUrl.isNotBlank()) {
                    PostItem.MEDIA_VIDEO
                } else {
                    PostItem.MEDIA_PHOTO
                }
                val allowedSources = setOf(
                    PostItem.SOURCE_YOUTUBE,
                    PostItem.SOURCE_INSTAGRAM,
                    PostItem.SOURCE_TIKTOK,
                    PostItem.SOURCE_FACEBOOK,
                    PostItem.SOURCE_GALLERY
                )
                val cleanExternalSource = externalSource.trim().takeIf { it in allowedSources }.orEmpty()
                val safeImageKey = imageKey.ifBlank { StarterShowcase.ASSET_COFFEE }.take(500000)

                val allowedMusicSources = setOf(
                    PostItem.SOUND_ORIGINAL,
                    PostItem.SOUND_SPOTIFY,
                    PostItem.SOUND_AUDIO
                )
                val cleanMusicTitle = stickers.musicTitle.trim().take(120)
                val cleanMusicArtist = stickers.musicArtist.trim().take(80)
                val cleanMusicSource = stickers.musicSource.trim().takeIf { it in allowedMusicSources }.orEmpty()
                val cleanMusicExternalUrl = stickers.musicExternalUrl.trim().take(300)
                val cleanMusicPreviewUrl = stickers.musicPreviewUrl.trim().take(300)
                val cleanMusicArtworkKey = stickers.musicArtworkKey.trim().take(400)
                val cleanPollQuestion = stickers.pollQuestion.trim().take(140)
                val cleanPollA = stickers.pollOptionA.trim().take(60)
                val cleanPollB = stickers.pollOptionB.trim().take(60)
                val hasPoll = cleanPollQuestion.isNotEmpty() && cleanPollA.isNotEmpty() && cleanPollB.isNotEmpty()
                val cleanQuestionPrompt = stickers.questionPrompt.trim().take(140)
                val cleanGifKey = stickers.gifStickerKey.trim().take(500000)
                val cleanGifLabel = stickers.gifStickerLabel.trim().take(60)
                val cleanLinkUrl = normalizeStoryLinkUrl(stickers.linkUrl).take(400)
                val cleanLinkLabel = stickers.linkLabel.trim().take(60)
                val cleanLocation = stickers.locationSticker.trim().take(80)
                val cleanMention = stickers.mentionSticker.trim().let {
                    if (it.isEmpty()) "" else if (it.startsWith("@")) it else "@$it"
                }.take(40)
                val cleanMood = stickers.moodSticker.trim().take(40)

                val payload = buildMap<String, Any> {
                    put("authorId", uid)
                    put("authorHandle", sanitizeHandle(authorHandle))
                    put("authorAvatarKey", authorAvatarKey.take(200000))
                    put("imageKey", safeImageKey)
                    put("mediaKind", resolvedMediaKind)
                    put("videoUrl", cleanVideoUrl)
                    put("externalSource", cleanExternalSource)
                    put("externalUrl", cleanExternalUrl)
                    put("caption", caption.trim().take(160))
                    put("visibility", resolvedVisibility)
                    if (cleanMusicTitle.isNotEmpty()) {
                        put("musicTitle", cleanMusicTitle)
                        if (cleanMusicArtist.isNotEmpty()) put("musicArtist", cleanMusicArtist)
                        if (cleanMusicSource.isNotEmpty()) put("musicSource", cleanMusicSource)
                        if (cleanMusicExternalUrl.isNotEmpty()) put("musicExternalUrl", cleanMusicExternalUrl)
                        if (cleanMusicPreviewUrl.isNotEmpty()) put("musicPreviewUrl", cleanMusicPreviewUrl)
                        if (cleanMusicArtworkKey.isNotEmpty()) put("musicArtworkKey", cleanMusicArtworkKey)
                    }
                    if (hasPoll) {
                        put("pollQuestion", cleanPollQuestion)
                        put("pollOptionA", cleanPollA)
                        put("pollOptionB", cleanPollB)
                        put("pollVotesA", 0L)
                        put("pollVotesB", 0L)
                    }
                    if (cleanQuestionPrompt.isNotEmpty()) put("questionPrompt", cleanQuestionPrompt)
                    if (cleanGifKey.isNotEmpty()) {
                        put("gifStickerKey", cleanGifKey)
                        if (cleanGifLabel.isNotEmpty()) put("gifStickerLabel", cleanGifLabel)
                    }
                    if (cleanLinkUrl.isNotEmpty()) {
                        put("linkUrl", cleanLinkUrl)
                        if (cleanLinkLabel.isNotEmpty()) put("linkLabel", cleanLinkLabel)
                    }
                    if (cleanLocation.isNotEmpty()) put("locationSticker", cleanLocation)
                    if (cleanMention.isNotEmpty()) put("mentionSticker", cleanMention)
                    if (cleanMood.isNotEmpty()) put("moodSticker", cleanMood)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(storyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun fetchMyStoryPollVote(storyId: String): String? {
        if (PixgramDateUtils.isLocalOnlyStorySlideId(storyId) || !isValidFirestoreId(storyId)) return null
        val uid = auth.currentUser?.uid ?: return null
        val path = "stories/$storyId/poll_votes/$uid"
        return try {
            val snap = db.collection("stories").document(storyId)
                .collection("poll_votes").document(uid)
                .get().await()
            if (snap.exists()) {
                snap.getString("option")?.takeIf { it == "A" || it == "B" }
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun voteOnStoryPoll(
        storyId: String,
        option: String
    ): Result<String> {
        if (PixgramDateUtils.isLocalOnlyStorySlideId(storyId) || !isValidFirestoreId(storyId)) {
            return Result.success(if (option == "B") "B" else "A")
        }
        var opPath = "stories/$storyId/poll_votes"
        return try {
            val chosenOption = runWithFreshAuthRetry { uid ->
                val cleanOption = if (option == "B") "B" else "A"
                val storyRef = db.collection("stories").document(storyId)
                val storySnap = try {
                    storyRef.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        throw IllegalStateException("This story is no longer available.")
                    }
                    throw e
                }
                if (!storySnap.exists()) {
                    throw IllegalStateException("This story is no longer available.")
                }
                val voteRef = storyRef.collection("poll_votes").document(uid)
                opPath = voteRef.path
                val existingVote = voteRef.get().await()
                if (existingVote.exists()) {
                    existingVote.getString("option") ?: cleanOption
                } else {
                    val voteField = if (cleanOption == "A") "pollVotesA" else "pollVotesB"
                    val batch = db.batch()
                    batch.set(
                        voteRef,
                        mapOf(
                            "storyId" to storyId,
                            "voterId" to uid,
                            "option" to cleanOption,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.update(storyRef, mapOf(voteField to FieldValue.increment(1L)))
                    batch.commit().await()
                    cleanOption
                }
            }
            Result.success(chosenOption)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun fetchStoryQuestionAnswers(
        storyId: String,
        storyAuthorId: String
    ): List<StoryQuestionAnswerItem> {
        if (PixgramDateUtils.isLocalOnlyStorySlideId(storyId) || !isValidFirestoreId(storyId)) {
            return emptyList()
        }
        val uid = auth.currentUser?.uid ?: return emptyList()
        val path = "stories/$storyId/question_answers"
        return try {
            val baseQuery = db.collection("stories").document(storyId)
                .collection("question_answers")
                .whereEqualTo("storyId", storyId)
            val scopedQuery = if (storyAuthorId == uid) {
                baseQuery.whereEqualTo("storyAuthorId", uid)
            } else {
                baseQuery.whereEqualTo("responderId", uid)
            }
            scopedQuery.get().await().toObjects(
                StoryQuestionAnswerItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.createdAt?.seconds ?: 0L }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun submitStoryQuestionAnswer(
        storyId: String,
        storyAuthorId: String,
        responderHandle: String,
        answerText: String
    ): Result<StoryQuestionAnswerItem> {
        if (PixgramDateUtils.isLocalOnlyStorySlideId(storyId) || !isValidFirestoreId(storyId)) {
            return Result.failure(IllegalStateException("Replies are unavailable on this story."))
        }
        var opPath = "stories/$storyId/question_answers"
        val cleanText = answerText.trim().take(200)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Answer cannot be empty."))
        }
        return try {
            val savedItem = runWithFreshAuthRetry { uid ->
                val resolvedStoryAuthorId = storyAuthorId.ifBlank {
                    try {
                        db.collection("stories").document(storyId).get().await().getString("authorId").orEmpty()
                    } catch (e: FirebaseFirestoreException) {
                        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            throw IllegalStateException("Story not found.")
                        }
                        throw e
                    }
                }
                if (resolvedStoryAuthorId.isBlank()) {
                    throw IllegalStateException("Story not found.")
                }
                val answerId = "qa_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val docRef = db.collection("stories").document(storyId)
                    .collection("question_answers").document(answerId)
                opPath = docRef.path
                val safeHandle = sanitizeHandle(responderHandle)
                val payload = mapOf(
                    "storyId" to storyId,
                    "storyAuthorId" to resolvedStoryAuthorId,
                    "responderId" to uid,
                    "responderHandle" to safeHandle,
                    "answerText" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                StoryQuestionAnswerItem(
                    id = answerId,
                    storyId = storyId,
                    storyAuthorId = resolvedStoryAuthorId,
                    responderId = uid,
                    responderHandle = safeHandle,
                    answerText = cleanText
                )
            }
            Result.success(savedItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, opPath)
            Result.failure(e)
        }
    }

    private fun buildHighlightSlidePayload(
        highlightId: String,
        uid: String,
        resolvedVisibility: String,
        slide: StorySlide,
        slideDocId: String,
        orderIndex: Int
    ): Map<String, Any> {
        val slideKind = if (slide.isVideo) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO
        val allowedSources = setOf(
            PostItem.SOURCE_YOUTUBE,
            PostItem.SOURCE_INSTAGRAM,
            PostItem.SOURCE_TIKTOK,
            PostItem.SOURCE_FACEBOOK,
            PostItem.SOURCE_GALLERY
        )
        val safeExtSource = slide.externalSource.trim().takeIf { it in allowedSources }.orEmpty()
        val allowedMusicSources = setOf(
            PostItem.SOUND_ORIGINAL,
            PostItem.SOUND_SPOTIFY,
            PostItem.SOUND_AUDIO
        )
        val cleanMusicSource = slide.musicSource.trim().takeIf { it in allowedMusicSources }.orEmpty()
        val cleanLinkUrl = normalizeStoryLinkUrl(slide.linkUrl).take(400)

        return buildMap {
            put("highlightId", highlightId)
            put("authorId", uid)
            put("visibility", resolvedVisibility)
            put("storySlideId", slide.id.ifBlank { slideDocId }.take(128))
            put("orderIndex", orderIndex.coerceIn(0, 49))
            put("mediaKind", slideKind)
            put("imageKey", slide.imageKey.ifBlank { StarterShowcase.ASSET_COFFEE }.take(500000))
            put("videoUrl", slide.videoUrl.trim().take(400))
            put("externalSource", safeExtSource)
            put("externalUrl", slide.externalUrl.trim().take(400))
            put("caption", slide.caption.trim().take(160))
            put("timeLabel", slide.timeLabel.ifBlank { "Highlight" }.take(40))
            if (slide.musicTitle.isNotBlank()) {
                put("musicTitle", slide.musicTitle.trim().take(120))
                if (slide.musicArtist.isNotBlank()) put("musicArtist", slide.musicArtist.trim().take(80))
                if (cleanMusicSource.isNotEmpty()) put("musicSource", cleanMusicSource)
                if (slide.musicExternalUrl.isNotBlank()) put("musicExternalUrl", slide.musicExternalUrl.trim().take(300))
                if (slide.musicPreviewUrl.isNotBlank()) put("musicPreviewUrl", slide.musicPreviewUrl.trim().take(300))
                if (slide.musicArtworkKey.isNotBlank()) put("musicArtworkKey", slide.musicArtworkKey.trim().take(400))
            }
            if (slide.hasPollSticker) {
                put("pollQuestion", slide.pollQuestion.trim().take(140))
                put("pollOptionA", slide.pollOptionA.trim().take(60))
                put("pollOptionB", slide.pollOptionB.trim().take(60))
                put("pollVotesA", slide.pollVotesA.coerceAtLeast(0L))
                put("pollVotesB", slide.pollVotesB.coerceAtLeast(0L))
            }
            if (slide.questionPrompt.isNotBlank()) put("questionPrompt", slide.questionPrompt.trim().take(140))
            if (slide.gifStickerKey.isNotBlank()) {
                put("gifStickerKey", slide.gifStickerKey.trim().take(500000))
                if (slide.gifStickerLabel.isNotBlank()) put("gifStickerLabel", slide.gifStickerLabel.trim().take(60))
            }
            if (cleanLinkUrl.isNotEmpty()) {
                put("linkUrl", cleanLinkUrl)
                if (slide.linkLabel.isNotBlank()) put("linkLabel", slide.linkLabel.trim().take(60))
            }
            if (slide.locationSticker.isNotBlank()) put("locationSticker", slide.locationSticker.trim().take(80))
            if (slide.mentionSticker.isNotBlank()) put("mentionSticker", slide.mentionSticker.trim().take(40))
            if (slide.moodSticker.isNotBlank()) put("moodSticker", slide.moodSticker.trim().take(40))
            put("createdAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun createStoryHighlight(
        authorHandle: String,
        title: String,
        coverImageKey: String,
        firstSlide: StorySlide,
        visibility: String = PostItem.VISIBILITY_PUBLIC
    ): Result<String> = createStoryHighlightWithSlides(
        authorHandle = authorHandle,
        title = title,
        coverImageKey = coverImageKey,
        slides = listOf(firstSlide),
        visibility = visibility
    )

    suspend fun createStoryHighlightWithSlides(
        authorHandle: String,
        title: String,
        coverImageKey: String,
        slides: List<StorySlide>,
        visibility: String = PostItem.VISIBILITY_PUBLIC
    ): Result<String> {
        var opPath = "story_highlights"
        val cappedSlides = slides.take(50)
        if (cappedSlides.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one story."))
        }
        return try {
            val highlightId = "hl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            runWithFreshAuthRetry { uid ->
                val highlightRef = db.collection("story_highlights").document(highlightId)
                opPath = highlightRef.path
                val resolvedVisibility = if (visibility == PostItem.VISIBILITY_PRIVATE) {
                    PostItem.VISIBILITY_PRIVATE
                } else {
                    PostItem.VISIBILITY_PUBLIC
                }
                val safeTitle = title.trim().ifBlank { "Highlights" }.take(50)
                val safeCover = coverImageKey.ifBlank {
                    cappedSlides.first().imageKey.ifBlank { StarterShowcase.ASSET_COFFEE }
                }.take(500000)

                val highlightPayload = mapOf(
                    "authorId" to uid,
                    "authorHandle" to sanitizeHandle(authorHandle),
                    "title" to safeTitle,
                    "coverImageKey" to safeCover,
                    "visibility" to resolvedVisibility,
                    "slidesCount" to cappedSlides.size,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                val batch = db.batch()
                batch.set(highlightRef, highlightPayload)
                cappedSlides.forEachIndexed { idx, slide ->
                    val slideDocId = "sl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                    val slideRef = highlightRef.collection("slides").document(slideDocId)
                    batch.set(
                        slideRef,
                        buildHighlightSlidePayload(
                            highlightId = highlightId,
                            uid = uid,
                            resolvedVisibility = resolvedVisibility,
                            slide = slide,
                            slideDocId = slideDocId,
                            orderIndex = idx
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(highlightId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun addSlideToStoryHighlight(
        highlightId: String,
        currentSlidesCount: Int,
        slide: StorySlide,
        newCoverImageKey: String? = null,
        visibility: String = PostItem.VISIBILITY_PUBLIC
    ): Result<String> = addSlidesToStoryHighlight(
        highlightId = highlightId,
        currentSlidesCount = currentSlidesCount,
        slides = listOf(slide),
        newCoverImageKey = newCoverImageKey,
        visibility = visibility
    ).map { it.firstOrNull().orEmpty() }

    suspend fun addSlidesToStoryHighlight(
        highlightId: String,
        currentSlidesCount: Int,
        slides: List<StorySlide>,
        newCoverImageKey: String? = null,
        visibility: String = PostItem.VISIBILITY_PUBLIC
    ): Result<List<String>> {
        if (!isValidFirestoreId(highlightId) || highlightId.startsWith("starter_")) {
            return Result.failure(IllegalStateException("Only your saved highlights can be updated."))
        }
        var opPath = "story_highlights/$highlightId"
        return try {
            val addedIds = runWithFreshAuthRetry { uid ->
                val remainingCapacity = (50 - currentSlidesCount).coerceAtLeast(0)
                val slidesToAdd = slides.take(remainingCapacity)
                if (slidesToAdd.isEmpty()) {
                    throw IllegalStateException("This highlight already has the maximum 50 stories.")
                }
                val highlightRef = db.collection("story_highlights").document(highlightId)
                opPath = highlightRef.path
                val highlightSnap = highlightRef.get().await()
                if (!highlightSnap.exists()) {
                    throw IllegalStateException("Highlight is no longer available.")
                }
                if (highlightSnap.getString("authorId") != uid) {
                    throw IllegalStateException("Only your own highlights can be updated.")
                }
                val resolvedVisibility = if (visibility == PostItem.VISIBILITY_PRIVATE) {
                    PostItem.VISIBILITY_PRIVATE
                } else {
                    PostItem.VISIBILITY_PUBLIC
                }
                val nextCount = (currentSlidesCount + slidesToAdd.size).coerceIn(1, 50)
                val updateMap = buildMap<String, Any> {
                    put("slidesCount", nextCount)
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (!newCoverImageKey.isNullOrBlank()) {
                        put("coverImageKey", newCoverImageKey.take(500000))
                    }
                }
                val batch = db.batch()
                val ids = mutableListOf<String>()
                slidesToAdd.forEachIndexed { offset, slide ->
                    val slideDocId = "sl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                    val slideRef = highlightRef.collection("slides").document(slideDocId)
                    ids += slideDocId
                    batch.set(
                        slideRef,
                        buildHighlightSlidePayload(
                            highlightId = highlightId,
                            uid = uid,
                            resolvedVisibility = resolvedVisibility,
                            slide = slide,
                            slideDocId = slideDocId,
                            orderIndex = (currentSlidesCount + offset).coerceIn(0, 49)
                        )
                    )
                }
                batch.update(highlightRef, updateMap)
                batch.commit().await()
                ids
            }
            Result.success(addedIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun updateStoryHighlightCover(
        highlightId: String,
        newCoverImageKey: String,
        newTitle: String? = null
    ): Result<Unit> {
        if (!isValidFirestoreId(highlightId) || highlightId.startsWith("starter_")) {
            return Result.failure(IllegalStateException("Only your saved highlights can be edited."))
        }
        val opPath = "story_highlights/$highlightId"
        return try {
            runWithFreshAuthRetry { uid ->
                val highlightRef = db.collection("story_highlights").document(highlightId)
                val snap = highlightRef.get().await()
                if (!snap.exists() || snap.getString("authorId") != uid) {
                    throw IllegalStateException("Only your own highlights can be edited.")
                }
                val updates = buildMap<String, Any> {
                    put("coverImageKey", newCoverImageKey.ifBlank { StarterShowcase.ASSET_COFFEE }.take(500000))
                    if (!newTitle.isNullOrBlank()) {
                        put("title", newTitle.trim().take(50))
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                highlightRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStoryHighlight(highlightId: String): Result<Unit> {
        if (!isValidFirestoreId(highlightId) || highlightId.startsWith("starter_")) {
            return Result.success(Unit)
        }
        val opPath = "story_highlights/$highlightId"
        return try {
            runWithFreshAuthRetry { uid ->
                val highlightRef = db.collection("story_highlights").document(highlightId)
                val snap = highlightRef.get().await()
                if (snap.exists() && snap.getString("authorId") == uid) {
                    val slidesSnap = highlightRef.collection("slides").get().await()
                    slidesSnap.documents.chunked(100).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                    highlightRef.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    suspend fun upsertNote(
        authorHandle: String,
        authorName: String,
        authorAvatarKey: String,
        draft: NoteDraft,
        visibility: String = PostItem.VISIBILITY_PUBLIC
    ): Result<String> {
        val cleanDraft = sanitizeNoteDraft(draft)
        if (!cleanDraft.hasContent) {
            return Result.failure(IllegalArgumentException("Add text, emoji, music, GIF, photo, or video to share a Note."))
        }
        var opPath = "notes"
        return try {
            val savedId = runWithFreshAuthRetry { uid ->
                val noteId = toSafeDocId("note_$uid")
                val docRef = db.collection("notes").document(noteId)
                opPath = docRef.path
                val safeHandle = sanitizeHandle(authorHandle)
                val cleanName = authorName.trim().ifEmpty { safeHandle }.take(60)
                val cleanAvatar = authorAvatarKey.take(200000)
                val resolvedVisibility = if (visibility == PostItem.VISIBILITY_PRIVATE) {
                    PostItem.VISIBILITY_PRIVATE
                } else {
                    PostItem.VISIBILITY_PUBLIC
                }
                val existingSnap = try {
                    docRef.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        null
                    } else {
                        throw e
                    }
                }
                if (existingSnap != null && existingSnap.exists() && existingSnap.getString("authorId") == uid) {
                    val updates = mapOf(
                        "authorHandle" to safeHandle,
                        "authorName" to cleanName,
                        "authorAvatarKey" to cleanAvatar,
                        "text" to cleanDraft.text,
                        "emoji" to cleanDraft.emoji,
                        "musicTitle" to cleanDraft.musicTitle,
                        "musicArtist" to cleanDraft.musicArtist,
                        "musicSource" to cleanDraft.musicSource,
                        "musicExternalUrl" to cleanDraft.musicExternalUrl,
                        "musicPreviewUrl" to cleanDraft.musicPreviewUrl,
                        "musicArtworkKey" to cleanDraft.musicArtworkKey,
                        "gifKey" to cleanDraft.gifKey,
                        "gifLabel" to cleanDraft.gifLabel,
                        "mediaKind" to cleanDraft.mediaKind,
                        "mediaKey" to cleanDraft.mediaKey,
                        "videoUrl" to cleanDraft.videoUrl,
                        "visibility" to resolvedVisibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updates).await()
                } else {
                    val createPayload = mapOf(
                        "authorId" to uid,
                        "authorHandle" to safeHandle,
                        "authorName" to cleanName,
                        "authorAvatarKey" to cleanAvatar,
                        "text" to cleanDraft.text,
                        "emoji" to cleanDraft.emoji,
                        "musicTitle" to cleanDraft.musicTitle,
                        "musicArtist" to cleanDraft.musicArtist,
                        "musicSource" to cleanDraft.musicSource,
                        "musicExternalUrl" to cleanDraft.musicExternalUrl,
                        "musicPreviewUrl" to cleanDraft.musicPreviewUrl,
                        "musicArtworkKey" to cleanDraft.musicArtworkKey,
                        "gifKey" to cleanDraft.gifKey,
                        "gifLabel" to cleanDraft.gifLabel,
                        "mediaKind" to cleanDraft.mediaKind,
                        "mediaKey" to cleanDraft.mediaKey,
                        "videoUrl" to cleanDraft.videoUrl,
                        "visibility" to resolvedVisibility,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                }
                noteId
            }
            Result.success(savedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, opPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String? = null): Result<Unit> {
        var opPath = "notes"
        return try {
            runWithFreshAuthRetry { uid ->
                val ownNoteId = toSafeDocId("note_$uid")
                val targetId = noteId?.takeIf { isValidFirestoreId(it) && !it.startsWith("starter_") }
                    ?: ownNoteId
                val docRef = db.collection("notes").document(targetId)
                opPath = docRef.path
                val snap = try {
                    docRef.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        null
                    } else {
                        throw e
                    }
                }
                if (snap != null && snap.exists() && snap.getString("authorId") == uid) {
                    docRef.delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, opPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception) ?: return
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        private const val TAG = "PixgramRepo"
        private val FIRESTORE_DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun isValidFirestoreId(id: String): Boolean =
            FIRESTORE_DOC_ID_REGEX.matches(id)

        fun toSafeDocId(raw: String): String {
            val trimmed = raw.trim()
            if (isValidFirestoreId(trimmed)) return trimmed
            return trimmed
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .trim('_')
                .take(128)
        }

        fun sanitizeHandle(raw: String): String {
            val cleaned = raw.lowercase()
                .replace(Regex("[^a-z0-9_\\-]"), "_")
                .trim('_')
                .take(30)
            return if (cleaned.length >= 2) cleaned else "creator_${cleaned.ifEmpty { "01" }}"
        }
    }
}
