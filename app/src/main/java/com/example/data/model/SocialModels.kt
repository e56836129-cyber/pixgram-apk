package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val MAX_PROFILE_LINKS = 31

enum class SocialLinkPlatform(
    val key: String,
    val displayName: String,
    val domainHint: String
) {
    INSTAGRAM("instagram", "Instagram", "instagram.com/username"),
    YOUTUBE("youtube", "YouTube", "youtube.com/@channel"),
    TIKTOK("tiktok", "TikTok", "tiktok.com/@username"),
    FACEBOOK("facebook", "Facebook", "facebook.com/page"),
    X("x", "X", "x.com/handle"),
    SPOTIFY("spotify", "Spotify", "open.spotify.com/artist/..."),
    THREADS("threads", "Threads", "threads.net/@username"),
    SNAPCHAT("snapchat", "Snapchat", "snapchat.com/add/user"),
    LINKEDIN("linkedin", "LinkedIn", "linkedin.com/in/name"),
    GITHUB("github", "GitHub", "github.com/username"),
    PINTEREST("pinterest", "Pinterest", "pinterest.com/username"),
    TWITCH("twitch", "Twitch", "twitch.tv/channel"),
    DISCORD("discord", "Discord", "discord.gg/invite"),
    WEBSITE("website", "Website", "yourdomain.com"),
    CUSTOM("custom", "Social Link", "link.example.com");

    companion object {
        fun fromKey(key: String): SocialLinkPlatform =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: WEBSITE
    }
}

fun normalizeProfileLinkUrl(raw: String): String = normalizeStoryLinkUrl(raw)

fun isValidProfileLinkUrl(raw: String): Boolean = isValidStoryLinkUrl(raw)

fun detectSocialLinkPlatform(rawUrl: String): SocialLinkPlatform {
    val host = normalizeProfileLinkUrl(rawUrl)
        .lowercase()
        .removePrefix("https://")
        .substringBefore('/')
        .substringBefore('?')
        .removePrefix("www.")
    return when {
        host == "instagram.com" || host.endsWith(".instagram.com") || host == "instagr.am" -> SocialLinkPlatform.INSTAGRAM
        host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" -> SocialLinkPlatform.YOUTUBE
        host == "tiktok.com" || host.endsWith(".tiktok.com") -> SocialLinkPlatform.TIKTOK
        host == "facebook.com" || host.endsWith(".facebook.com") || host == "fb.com" -> SocialLinkPlatform.FACEBOOK
        host == "x.com" || host == "twitter.com" || host.endsWith(".twitter.com") -> SocialLinkPlatform.X
        host == "spotify.com" || host.endsWith(".spotify.com") -> SocialLinkPlatform.SPOTIFY
        host == "threads.net" || host.endsWith(".threads.net") -> SocialLinkPlatform.THREADS
        host == "snapchat.com" || host.endsWith(".snapchat.com") -> SocialLinkPlatform.SNAPCHAT
        host == "linkedin.com" || host.endsWith(".linkedin.com") -> SocialLinkPlatform.LINKEDIN
        host == "github.com" || host.endsWith(".github.com") -> SocialLinkPlatform.GITHUB
        host == "pinterest.com" || host.endsWith(".pinterest.com") || host == "pin.it" -> SocialLinkPlatform.PINTEREST
        host == "twitch.tv" || host.endsWith(".twitch.tv") -> SocialLinkPlatform.TWITCH
        host == "discord.gg" || host == "discord.com" || host.endsWith(".discord.com") -> SocialLinkPlatform.DISCORD
        else -> SocialLinkPlatform.WEBSITE
    }
}

@IgnoreExtraProperties
data class ProfileLinkItem(
    val id: String = "",
    val platform: String = SocialLinkPlatform.WEBSITE.key,
    val label: String = "",
    val url: String = ""
)

fun sanitizeProfileLinks(links: List<ProfileLinkItem>): List<ProfileLinkItem> {
    return links
        .asSequence()
        .mapIndexedNotNull { index, item ->
            val normalizedUrl = normalizeProfileLinkUrl(item.url).take(400)
            if (!isValidProfileLinkUrl(normalizedUrl)) {
                null
            } else {
                val detected = detectSocialLinkPlatform(normalizedUrl)
                val platformObj = if (item.platform.isBlank() || item.platform == SocialLinkPlatform.WEBSITE.key) {
                    detected
                } else {
                    SocialLinkPlatform.fromKey(item.platform)
                }
                val cleanLabel = item.label.trim().take(60).ifEmpty { platformObj.displayName }
                val cleanId = item.id.trim().take(48).ifEmpty { "lnk_${index + 1}" }
                ProfileLinkItem(
                    id = cleanId,
                    platform = platformObj.key,
                    label = cleanLabel,
                    url = normalizedUrl
                )
            }
        }
        .take(MAX_PROFILE_LINKS)
        .toList()
}

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarKey: String = "",
    val avatarCaption: String = "",
    val bannerImageKey: String = "",
    val email: String = "",
    val accountPrivacy: String = PostItem.VISIBILITY_PUBLIC,
    val profileLinks: List<ProfileLinkItem> = emptyList(),
    val profileMusicTitle: String = "",
    val profileMusicArtist: String = "",
    val profileMusicSource: String = "",
    val profileMusicExternalUrl: String = "",
    val profileMusicPreviewUrl: String = "",
    val profileMusicArtworkKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun isPrivateProfile(): Boolean = accountPrivacy == PostItem.VISIBILITY_PRIVATE

    @get:Exclude
    val hasProfileMusic: Boolean
        get() = profileMusicTitle.isNotBlank()
}

@IgnoreExtraProperties
data class PostItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val authorAvatarKey: String = "",
    val caption: String = "",
    val location: String = "",
    val mediaType: String = MEDIA_PHOTO,
    val imageKey: String = "",
    val videoUrl: String = "",
    val externalSource: String = "",
    val externalUrl: String = "",
    val externalVideoId: String = "",
    val soundTitle: String = "",
    val soundAuthorHandle: String = "",
    val soundSource: String = "",
    val soundExternalUrl: String = "",
    val soundPreviewUrl: String = "",
    val soundArtworkUrl: String = "",
    val filterPreset: String = "",
    val effectPreset: String = "",
    val overlayText: String = "",
    val overlayTextStyle: String = "",
    val overlaySticker: String = "",
    val remixSourcePostId: String = "",
    val remixAuthorHandle: String = "",
    val visibility: String = VISIBILITY_PUBLIC,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val repostsCount: Long = 0L,
    val repostOfId: String = "",
    val repostOfAuthorHandle: String = "",
    val repostOfKind: String = "",
    val mediaCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val MAX_CAROUSEL_ITEMS = 100
        const val MEDIA_PHOTO = "photo"
        const val MEDIA_VIDEO = "video"
        const val MEDIA_SHORT = "short"
        const val REPOST_KIND_PHOTO = "photo"
        const val REPOST_KIND_VIDEO = "video"
        const val REPOST_KIND_POST = "post"
        const val REPOST_KIND_SHORT = "short"
        const val REPOST_KIND_STORY = "story"
        const val VISIBILITY_PUBLIC = "public"
        const val VISIBILITY_PRIVATE = "private"
        const val SOUND_ORIGINAL = "original"
        const val SOUND_SPOTIFY = "spotify"
        const val SOUND_AUDIO = "audio"
        const val SOURCE_YOUTUBE = "youtube"
        const val SOURCE_INSTAGRAM = "instagram"
        const val SOURCE_TIKTOK = "tiktok"
        const val SOURCE_FACEBOOK = "facebook"
        const val SOURCE_GALLERY = "gallery"
    }
}

@IgnoreExtraProperties
data class PostMediaItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val orderIndex: Int = 0,
    val mediaKind: String = PostItem.MEDIA_PHOTO,
    val mediaKey: String = "",
    val videoUrl: String = "",
    val durationLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val gifKey: String = "",
    val gifLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val hasGif: Boolean
        get() = gifKey.isNotBlank()
}

@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val caption: String = "",
    val imageKey: String = "",
    val mediaType: String = PostItem.MEDIA_PHOTO,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @get:Exclude val videoUrl: String = ""
)

@IgnoreExtraProperties
data class LikeRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class RepostRecord(
    @DocumentId val id: String = "",
    val targetId: String = "",
    val targetKind: String = PostItem.REPOST_KIND_POST,
    val repostPostId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class SubscriptionItem(
    @DocumentId val id: String = "",
    val creatorHandle: String = "",
    val creatorName: String = "",
    val avatarKey: String = "",
    val hasUnread: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoryItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorAvatarKey: String = "",
    val imageKey: String = "",
    val mediaKind: String = PostItem.MEDIA_PHOTO,
    val videoUrl: String = "",
    val externalSource: String = "",
    val externalUrl: String = "",
    val caption: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: Long = 0L,
    val pollVotesB: Long = 0L,
    val questionPrompt: String = "",
    val gifStickerKey: String = "",
    val gifStickerLabel: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val locationSticker: String = "",
    val mentionSticker: String = "",
    val moodSticker: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoryHighlightItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val title: String = "",
    val coverImageKey: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    val slidesCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoryHighlightSlideItem(
    @DocumentId val id: String = "",
    val highlightId: String = "",
    val authorId: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    val storySlideId: String = "",
    val orderIndex: Int = 0,
    val mediaKind: String = PostItem.MEDIA_PHOTO,
    val imageKey: String = "",
    val videoUrl: String = "",
    val externalSource: String = "",
    val externalUrl: String = "",
    val caption: String = "",
    val timeLabel: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: Long = 0L,
    val pollVotesB: Long = 0L,
    val questionPrompt: String = "",
    val gifStickerKey: String = "",
    val gifStickerLabel: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val locationSticker: String = "",
    val mentionSticker: String = "",
    val moodSticker: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoryPollVoteItem(
    @DocumentId val id: String = "",
    val storyId: String = "",
    val voterId: String = "",
    val option: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StoryQuestionAnswerItem(
    @DocumentId val id: String = "",
    val storyId: String = "",
    val storyAuthorId: String = "",
    val responderId: String = "",
    val responderHandle: String = "",
    val answerText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class StoryStickersDraft(
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val questionPrompt: String = "",
    val gifStickerKey: String = "",
    val gifStickerLabel: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val locationSticker: String = "",
    val mentionSticker: String = "",
    val moodSticker: String = ""
) {
    val hasMusic: Boolean get() = musicTitle.isNotBlank()
    val hasPoll: Boolean get() = pollQuestion.isNotBlank() && pollOptionA.isNotBlank() && pollOptionB.isNotBlank()
    val hasQuestion: Boolean get() = questionPrompt.isNotBlank()
    val hasGif: Boolean get() = gifStickerKey.isNotBlank()
    val hasLink: Boolean get() = isValidStoryLinkUrl(linkUrl)
}

fun isValidStoryLinkUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > "https://".length
}

fun normalizeStoryLinkUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return when {
        trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("http://", ignoreCase = true) -> "https://${trimmed.substring(7)}"
        trimmed.contains("://") -> ""
        trimmed.contains('.') -> "https://$trimmed"
        else -> ""
    }
}

fun computePollPercentages(votesA: Long, votesB: Long): Pair<Int, Int> {
    val safeA = votesA.coerceAtLeast(0L)
    val safeB = votesB.coerceAtLeast(0L)
    val total = safeA + safeB
    if (total <= 0L) return 50 to 50
    val pctA = ((safeA * 100.0) / total).toInt().coerceIn(0, 100)
    return pctA to (100 - pctA)
}

@IgnoreExtraProperties
data class SearchHistoryItem(
    @DocumentId val id: String = "",
    val queryText: String = "",
    val thumbnailKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class RememberedAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val username: String,
    val avatarKey: String,
    val isChildAccount: Boolean = false
)

@IgnoreExtraProperties
data class ImportedSoundItem(
    @DocumentId val id: String = "",
    val soundId: String = "",
    val title: String = "",
    val artistName: String = "",
    val source: String = PostItem.SOUND_SPOTIFY,
    val externalUrl: String = "",
    val previewUrl: String = "",
    val artworkKey: String = "",
    val durationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class ImportedVideoItem(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val channelName: String = "",
    val source: String = PostItem.SOURCE_YOUTUBE,
    val watchUrl: String = "",
    val thumbnailUrl: String = "",
    val isShort: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FeedPost(
    val id: String,
    val authorId: String,
    val authorHandle: String,
    val authorName: String,
    val authorAvatarKey: String,
    val caption: String,
    val location: String,
    val mediaType: String,
    val imageKey: String,
    val likesCount: Long,
    val commentsCount: Long,
    val createdAt: Timestamp?,
    val isCommunityPost: Boolean,
    val isLiked: Boolean,
    val isBookmarked: Boolean,
    val isSubscribed: Boolean,
    val timeLabel: String,
    val isWatchLater: Boolean = false,
    val isDownloaded: Boolean = false,
    val videoUrl: String = "",
    val externalSource: String = "",
    val externalUrl: String = "",
    val externalVideoId: String = "",
    val soundTitle: String = "",
    val soundAuthorHandle: String = "",
    val soundSource: String = "",
    val soundExternalUrl: String = "",
    val soundPreviewUrl: String = "",
    val soundArtworkUrl: String = "",
    val filterPreset: String = "",
    val effectPreset: String = "",
    val overlayText: String = "",
    val overlayTextStyle: String = "",
    val overlaySticker: String = "",
    val remixSourcePostId: String = "",
    val remixAuthorHandle: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    val repostsCount: Long = 0L,
    val repostOfId: String = "",
    val repostOfAuthorHandle: String = "",
    val repostOfKind: String = "",
    val isReposted: Boolean = false,
    val mediaCount: Int = 1,
    val mediaItems: List<PostMediaItem> = emptyList(),
    val dateLabel: String = ""
) {
    val isVideoPost: Boolean
        get() = mediaType == PostItem.MEDIA_VIDEO || mediaType == PostItem.MEDIA_SHORT || videoUrl.isNotBlank()

    val isRemixShort: Boolean
        get() = mediaType == PostItem.MEDIA_SHORT && remixAuthorHandle.isNotBlank()

    val isMultiItemPost: Boolean
        get() = mediaCount > 1 || mediaItems.size > 1

    val isRepost: Boolean
        get() = repostOfAuthorHandle.isNotBlank() || repostOfId.isNotBlank()

    fun resolveRepostKindLabel(): String = when (repostOfKind.lowercase()) {
        PostItem.REPOST_KIND_STORY -> "Story"
        PostItem.REPOST_KIND_SHORT -> "Short"
        PostItem.REPOST_KIND_VIDEO -> "Video"
        PostItem.REPOST_KIND_PHOTO -> "Photo"
        PostItem.REPOST_KIND_POST -> "Post"
        else -> when {
            mediaType == PostItem.MEDIA_SHORT -> "Short"
            isVideoPost -> "Video"
            isMultiItemPost -> "Post"
            else -> "Photo"
        }
    }

    fun resolveTargetRepostKind(): String = when {
        mediaType == PostItem.MEDIA_SHORT -> PostItem.REPOST_KIND_SHORT
        mediaType == PostItem.MEDIA_VIDEO || isVideoPost -> PostItem.REPOST_KIND_VIDEO
        isMultiItemPost -> PostItem.REPOST_KIND_POST
        else -> PostItem.REPOST_KIND_PHOTO
    }

    fun resolvedDateLabel(nowMillis: Long = System.currentTimeMillis()): String {
        if (dateLabel.isNotBlank()) return dateLabel
        return PixgramDateUtils.formatExplicitDate(
            timestamp = createdAt,
            relativeFallback = timeLabel,
            nowMillis = nowMillis
        )
    }

    fun resolvedShortDateBadge(nowMillis: Long = System.currentTimeMillis()): String {
        return PixgramDateUtils.formatShortDateBadge(
            timestamp = createdAt,
            relativeFallback = timeLabel,
            nowMillis = nowMillis
        )
    }

    val effectiveMediaSlides: List<PostMediaItem>
        get() = if (mediaItems.isNotEmpty()) {
            mediaItems.sortedBy { it.orderIndex }
        } else {
            listOf(
                PostMediaItem(
                    id = "cover",
                    postId = id,
                    authorId = authorId,
                    orderIndex = 0,
                    mediaKind = if (videoUrl.isNotBlank()) PostItem.MEDIA_VIDEO else PostItem.MEDIA_PHOTO,
                    mediaKey = imageKey,
                    videoUrl = videoUrl
                )
            )
        }
}

data class StoryCircle(
    val id: String,
    val authorHandle: String,
    val authorAvatarKey: String,
    val slides: List<StorySlide>,
    val isOwnStory: Boolean = false,
    val isViewed: Boolean = false
)

data class StorySlide(
    val id: String,
    val imageKey: String,
    val caption: String,
    val timeLabel: String,
    val mediaKind: String = PostItem.MEDIA_PHOTO,
    val videoUrl: String = "",
    val externalSource: String = "",
    val externalUrl: String = "",
    val authorId: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val pollQuestion: String = "",
    val pollOptionA: String = "",
    val pollOptionB: String = "",
    val pollVotesA: Long = 0L,
    val pollVotesB: Long = 0L,
    val questionPrompt: String = "",
    val gifStickerKey: String = "",
    val gifStickerLabel: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val locationSticker: String = "",
    val mentionSticker: String = "",
    val moodSticker: String = "",
    val createdAt: Timestamp? = null,
    val dateLabel: String = ""
) {
    val isVideo: Boolean
        get() = mediaKind == PostItem.MEDIA_VIDEO || videoUrl.isNotBlank()

    val hasMusicSticker: Boolean
        get() = musicTitle.isNotBlank()

    val hasPollSticker: Boolean
        get() = pollQuestion.isNotBlank() && pollOptionA.isNotBlank() && pollOptionB.isNotBlank()

    val hasQuestionSticker: Boolean
        get() = questionPrompt.isNotBlank()

    val hasGifSticker: Boolean
        get() = gifStickerKey.isNotBlank()

    val hasLinkSticker: Boolean
        get() = isValidStoryLinkUrl(linkUrl)

    val hasAnyExtraSticker: Boolean
        get() = hasPollSticker || hasQuestionSticker || hasGifSticker || hasLinkSticker ||
            locationSticker.isNotBlank() || mentionSticker.isNotBlank() || moodSticker.isNotBlank()

    fun resolvedDateLabel(nowMillis: Long = System.currentTimeMillis()): String {
        if (dateLabel.isNotBlank()) return dateLabel
        return PixgramDateUtils.formatExplicitDate(
            timestamp = createdAt,
            relativeFallback = timeLabel,
            nowMillis = nowMillis
        )
    }

    fun resolvedShortDateBadge(nowMillis: Long = System.currentTimeMillis()): String {
        return PixgramDateUtils.formatShortDateBadge(
            timestamp = createdAt,
            relativeFallback = timeLabel,
            nowMillis = nowMillis
        )
    }
}

data class StoryHighlight(
    val id: String,
    val authorId: String = "",
    val authorHandle: String,
    val title: String,
    val coverImageKey: String,
    val slides: List<StorySlide>,
    val isOwnHighlight: Boolean = false
) {
    fun toStoryCircle(): StoryCircle = StoryCircle(
        id = "highlight_$id",
        authorHandle = title,
        authorAvatarKey = coverImageKey,
        slides = slides.ifEmpty {
            listOf(
                StorySlide(
                    id = "hl_cover_$id",
                    imageKey = coverImageKey,
                    caption = title,
                    timeLabel = "Highlight"
                )
            )
        },
        isOwnStory = isOwnHighlight,
        isViewed = false
    )
}

data class CreatorSpotlight(
    val handle: String,
    val displayName: String,
    val avatarKey: String,
    val tagline: String
)

data class ShortCreativeDraft(
    val filterPreset: String = "ORIGINAL",
    val effectPreset: String = "NONE",
    val overlayText: String = "",
    val overlayTextStyle: String = "WHITE_PILL",
    val overlaySticker: String = "",
    val remixSourcePostId: String = "",
    val remixAuthorHandle: String = ""
) {
    val isRemix: Boolean get() = remixAuthorHandle.isNotBlank()
}

const val MAX_NOTE_TEXT_LENGTH = 80
const val MAX_NOTE_MEDIA_CHARS = 500_000

@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val authorAvatarKey: String = "",
    val text: String = "",
    val emoji: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val gifKey: String = "",
    val gifLabel: String = "",
    val mediaKind: String = "",
    val mediaKey: String = "",
    val videoUrl: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val hasMusic: Boolean get() = musicTitle.isNotBlank()

    @get:Exclude
    val hasGif: Boolean get() = gifKey.isNotBlank()

    @get:Exclude
    val hasPhoto: Boolean get() = mediaKind == PostItem.MEDIA_PHOTO && mediaKey.isNotBlank()

    @get:Exclude
    val hasVideo: Boolean get() = mediaKind == PostItem.MEDIA_VIDEO && (videoUrl.isNotBlank() || mediaKey.isNotBlank())

    @get:Exclude
    val hasMedia: Boolean get() = hasPhoto || hasVideo

    @get:Exclude
    val hasContent: Boolean
        get() = text.isNotBlank() || emoji.isNotBlank() || hasMusic || hasGif || hasMedia
}

data class NoteDraft(
    val text: String = "",
    val emoji: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val gifKey: String = "",
    val gifLabel: String = "",
    val mediaKind: String = "",
    val mediaKey: String = "",
    val videoUrl: String = ""
) {
    val hasMusic: Boolean get() = musicTitle.isNotBlank()
    val hasGif: Boolean get() = gifKey.isNotBlank()
    val hasPhoto: Boolean get() = mediaKind == PostItem.MEDIA_PHOTO && mediaKey.isNotBlank()
    val hasVideo: Boolean get() = mediaKind == PostItem.MEDIA_VIDEO && (videoUrl.isNotBlank() || mediaKey.isNotBlank())
    val hasMedia: Boolean get() = hasPhoto || hasVideo
    val hasContent: Boolean
        get() = text.trim().isNotEmpty() || emoji.trim().isNotEmpty() || hasMusic || hasGif || hasMedia
}

fun sanitizeNoteDraft(draft: NoteDraft): NoteDraft {
    val cleanMediaKind = when (draft.mediaKind.trim().lowercase()) {
        PostItem.MEDIA_PHOTO -> if (draft.mediaKey.isNotBlank()) PostItem.MEDIA_PHOTO else ""
        PostItem.MEDIA_VIDEO -> if (draft.videoUrl.isNotBlank() || draft.mediaKey.isNotBlank()) PostItem.MEDIA_VIDEO else ""
        else -> ""
    }
    val cleanTitle = draft.musicTitle.trim().take(120)
    val cleanMusicSource = when (draft.musicSource.trim().lowercase()) {
        PostItem.SOUND_ORIGINAL,
        PostItem.SOUND_SPOTIFY,
        PostItem.SOUND_AUDIO -> draft.musicSource.trim().lowercase()
        else -> if (cleanTitle.isNotEmpty()) PostItem.SOUND_AUDIO else ""
    }
    return NoteDraft(
        text = draft.text.trim().take(MAX_NOTE_TEXT_LENGTH),
        emoji = draft.emoji.trim().take(16),
        musicTitle = cleanTitle,
        musicArtist = if (cleanTitle.isNotEmpty()) draft.musicArtist.trim().take(80) else "",
        musicSource = if (cleanTitle.isNotEmpty()) cleanMusicSource else "",
        musicExternalUrl = if (cleanTitle.isNotEmpty()) draft.musicExternalUrl.trim().take(300) else "",
        musicPreviewUrl = if (cleanTitle.isNotEmpty()) draft.musicPreviewUrl.trim().take(300) else "",
        musicArtworkKey = if (cleanTitle.isNotEmpty()) draft.musicArtworkKey.trim().take(400) else "",
        gifKey = draft.gifKey.trim().take(120),
        gifLabel = if (draft.gifKey.isNotBlank()) draft.gifLabel.trim().take(60) else "",
        mediaKind = cleanMediaKind,
        mediaKey = if (cleanMediaKind.isNotEmpty()) draft.mediaKey.trim().take(MAX_NOTE_MEDIA_CHARS) else "",
        videoUrl = if (cleanMediaKind == PostItem.MEDIA_VIDEO) draft.videoUrl.trim().take(400) else ""
    )
}

data class NoteBubble(
    val id: String,
    val authorId: String,
    val authorHandle: String,
    val authorName: String,
    val authorAvatarKey: String,
    val text: String,
    val emoji: String = "",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicSource: String = "",
    val musicExternalUrl: String = "",
    val musicPreviewUrl: String = "",
    val musicArtworkKey: String = "",
    val gifKey: String = "",
    val gifLabel: String = "",
    val mediaKind: String = "",
    val mediaKey: String = "",
    val videoUrl: String = "",
    val visibility: String = PostItem.VISIBILITY_PUBLIC,
    val timeLabel: String = "Now",
    val isOwnNote: Boolean = false
) {
    val hasMusic: Boolean get() = musicTitle.isNotBlank()
    val hasGif: Boolean get() = gifKey.isNotBlank()
    val hasPhoto: Boolean get() = mediaKind == PostItem.MEDIA_PHOTO && mediaKey.isNotBlank()
    val hasVideo: Boolean get() = mediaKind == PostItem.MEDIA_VIDEO && (videoUrl.isNotBlank() || mediaKey.isNotBlank())
    val hasMedia: Boolean get() = hasPhoto || hasVideo

    fun toDraft(): NoteDraft = NoteDraft(
        text = text,
        emoji = emoji,
        musicTitle = musicTitle,
        musicArtist = musicArtist,
        musicSource = musicSource,
        musicExternalUrl = musicExternalUrl,
        musicPreviewUrl = musicPreviewUrl,
        musicArtworkKey = musicArtworkKey,
        gifKey = gifKey,
        gifLabel = gifLabel,
        mediaKind = mediaKind,
        mediaKey = mediaKey,
        videoUrl = videoUrl
    )
}

val NOTE_EMOJI_PRESETS: List<Pair<String, String>> = listOf(
    "🎮" to "MAR10 Day",
    "🍄" to "Power-Up",
    "🪙" to "Coin Run",
    "⭐" to "Super Star",
    "🎧" to "Vibing",
    "☕" to "Coffee",
    "✨" to "Sparkle",
    "🔥" to "On Fire",
    "📸" to "Shooting",
    "🎬" to "Filming",
    "🌊" to "Coastal",
    "🎉" to "Party"
)


