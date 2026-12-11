package com.example.data.social

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.Html
import com.example.BuildConfig
import com.example.data.StarterShowcase
import com.example.data.model.PostItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

enum class SocialImportPlatform(
    val sourceKey: String,
    val displayName: String,
    val webUrl: String,
    val packageIds: List<String>,
    val fallbackAsset: String
) {
    INSTAGRAM(
        sourceKey = PostItem.SOURCE_INSTAGRAM,
        displayName = "Instagram",
        webUrl = "https://www.instagram.com/",
        packageIds = listOf("com.instagram.android"),
        fallbackAsset = StarterShowcase.ASSET_COAST
    ),
    TIKTOK(
        sourceKey = PostItem.SOURCE_TIKTOK,
        displayName = "TikTok",
        webUrl = "https://www.tiktok.com/",
        packageIds = listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
        fallbackAsset = StarterShowcase.ASSET_NEON
    ),
    FACEBOOK(
        sourceKey = PostItem.SOURCE_FACEBOOK,
        displayName = "Facebook",
        webUrl = "https://www.facebook.com/",
        packageIds = listOf("com.facebook.katana", "com.facebook.lite"),
        fallbackAsset = StarterShowcase.ASSET_ARCHITECTURE
    );

    companion object {
        fun fromSourceKey(source: String): SocialImportPlatform? = entries.find {
            it.sourceKey.equals(source, ignoreCase = true)
        }
    }
}

data class SocialImportedMediaItem(
    val platform: SocialImportPlatform,
    val mediaId: String,
    val title: String,
    val creatorName: String,
    val canonicalUrl: String,
    val thumbnailUrl: String,
    val isShortForm: Boolean,
    val isVideo: Boolean
)

class SocialImportRepository(private val context: Context) {

    private val okHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val api: SocialImportApiService = Retrofit.Builder()
        .baseUrl("https://www.tiktok.com/")
        .client(okHttpClient)
        .build()
        .create(SocialImportApiService::class.java)

    private fun metaAppToken(): String = runCatching { BuildConfig.META_APP_TOKEN }.getOrDefault("").trim()

    fun isMetaTokenConfigured(): Boolean {
        val token = metaAppToken()
        return token.isNotEmpty() && token != "MY_META_APP_TOKEN"
    }

    fun detectPlatform(input: String): SocialImportPlatform? {
        val lower = input.lowercase()
        return when {
            lower.contains("instagram.com") || lower.contains("instagr.am") -> SocialImportPlatform.INSTAGRAM
            lower.contains("tiktok.com") -> SocialImportPlatform.TIKTOK
            lower.contains("facebook.com") || lower.contains("fb.watch") || lower.contains("fb.com") -> SocialImportPlatform.FACEBOOK
            else -> null
        }
    }

    fun extractFirstSocialUrl(text: String): String? {
        val matcher = URL_PATTERN.matcher(text)
        while (matcher.find()) {
            val url = matcher.group(0).orEmpty().trimEnd('.', ',', ')', ']')
            if (detectPlatform(url) != null) {
                return url
            }
        }
        return null
    }

    suspend fun resolveSocialInput(
        input: String,
        preferredPlatform: SocialImportPlatform
    ): Result<SocialImportedMediaItem> = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Paste an Instagram, TikTok, or Facebook link or share directly from the app.")
            )
        }

        val extractedUrl = extractFirstSocialUrl(trimmed)
        val rawUrl = extractedUrl ?: buildCanonicalUrlFromSlug(trimmed, preferredPlatform)
        val detectedPlatform = detectPlatform(rawUrl) ?: preferredPlatform
        val canonicalUrl = resolveFinalUrl(rawUrl)

        val item = when (detectedPlatform) {
            SocialImportPlatform.TIKTOK -> resolveTikTok(canonicalUrl)
            SocialImportPlatform.INSTAGRAM -> resolveInstagram(canonicalUrl)
            SocialImportPlatform.FACEBOOK -> resolveFacebook(canonicalUrl)
        }
        Result.success(item)
    }

    private fun buildCanonicalUrlFromSlug(raw: String, platform: SocialImportPlatform): String {
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        val clean = raw.trim().trimStart('/')
        return when (platform) {
            SocialImportPlatform.INSTAGRAM -> {
                if (clean.startsWith("@")) {
                    "https://www.instagram.com/${clean.removePrefix("@")}/"
                } else if (clean.contains("/")) {
                    "https://www.instagram.com/$clean"
                } else {
                    "https://www.instagram.com/reel/$clean/"
                }
            }
            SocialImportPlatform.TIKTOK -> {
                if (clean.startsWith("@")) {
                    "https://www.tiktok.com/$clean"
                } else {
                    "https://www.tiktok.com/video/$clean"
                }
            }
            SocialImportPlatform.FACEBOOK -> {
                if (clean.contains("/")) {
                    "https://www.facebook.com/$clean"
                } else {
                    "https://www.facebook.com/reel/$clean"
                }
            }
        }
    }

    private fun resolveFinalUrl(url: String): String {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { resp ->
                resp.request.url.toString()
            }
        }.getOrDefault(url)
    }

    private suspend fun resolveTikTok(url: String): SocialImportedMediaItem {
        val cleanedUrl = stripTrackingQuery(url)
        val oembedJson = runCatching {
            val response = api.getTikTokOEmbed(cleanedUrl)
            if (response.isSuccessful) {
                response.body()?.string()?.let { JSONObject(it) }
            } else null
        }.getOrNull()

        val og = if (oembedJson == null) fetchOpenGraph(cleanedUrl) else OpenGraphMeta()
        val videoId = extractTikTokVideoId(cleanedUrl)
            ?: oembedJson?.optString("embed_product_id").orEmpty().ifBlank { stableShortHash("tt", cleanedUrl) }
        val creatorFromUrl = Regex("tiktok\\.com/@([^/?#]+)").find(cleanedUrl)?.groupValues?.getOrNull(1)
        val creator = oembedJson?.optString("author_unique_id").orEmpty()
            .ifBlank { oembedJson?.optString("author_name").orEmpty() }
            .ifBlank { creatorFromUrl.orEmpty() }
            .ifBlank { "tiktok_creator" }
        val title = oembedJson?.optString("title").orEmpty()
            .ifBlank { og.title }
            .ifBlank { "TikTok video by @$creator" }
        val thumb = oembedJson?.optString("thumbnail_url").orEmpty()
            .ifBlank { og.imageUrl }
            .ifBlank { SocialImportPlatform.TIKTOK.fallbackAsset }

        return SocialImportedMediaItem(
            platform = SocialImportPlatform.TIKTOK,
            mediaId = "tt_$videoId",
            title = title.take(140),
            creatorName = creator.take(80),
            canonicalUrl = cleanedUrl.take(400),
            thumbnailUrl = thumb.take(1000),
            isShortForm = true,
            isVideo = true
        )
    }

    private suspend fun resolveInstagram(url: String): SocialImportedMediaItem {
        val cleanedUrl = stripTrackingQuery(url)
        val isReel = cleanedUrl.contains("/reel/", ignoreCase = true) ||
            cleanedUrl.contains("/reels/", ignoreCase = true) ||
            cleanedUrl.contains("/tv/", ignoreCase = true)

        val metaJson = if (isMetaTokenConfigured()) {
            runCatching {
                val resp = api.getInstagramOEmbed(cleanedUrl, metaAppToken())
                if (resp.isSuccessful) resp.body()?.string()?.let { JSONObject(it) } else null
            }.getOrNull()
        } else null

        val og = if (metaJson == null) fetchOpenGraph(cleanedUrl) else OpenGraphMeta()
        val shortcode = Regex("instagram\\.com/(?:reel|reels|p|tv)/([a-zA-Z0-9_-]+)")
            .find(cleanedUrl)?.groupValues?.getOrNull(1)
            ?: stableShortHash("ig", cleanedUrl)
        val creatorFromOg = Regex("@([a-zA-Z0-9._]+)").find(og.title + " " + og.description)?.groupValues?.getOrNull(1)
        val creator = metaJson?.optString("author_name").orEmpty()
            .ifBlank { creatorFromOg.orEmpty() }
            .ifBlank { "instagram_creator" }
        val rawTitle = metaJson?.optString("title").orEmpty()
            .ifBlank { og.description }
            .ifBlank { og.title }
            .ifBlank { if (isReel) "Instagram Reel ($shortcode)" else "Instagram Post ($shortcode)" }
        val thumb = metaJson?.optString("thumbnail_url").orEmpty()
            .ifBlank { og.imageUrl }
            .ifBlank { SocialImportPlatform.INSTAGRAM.fallbackAsset }

        return SocialImportedMediaItem(
            platform = SocialImportPlatform.INSTAGRAM,
            mediaId = "ig_$shortcode",
            title = rawTitle.take(140),
            creatorName = creator.take(80),
            canonicalUrl = cleanedUrl.take(400),
            thumbnailUrl = thumb.take(1000),
            isShortForm = isReel,
            isVideo = isReel || og.type.contains("video", ignoreCase = true)
        )
    }

    private suspend fun resolveFacebook(url: String): SocialImportedMediaItem {
        val cleanedUrl = stripTrackingQuery(url)
        val isReel = cleanedUrl.contains("/reel/", ignoreCase = true) ||
            cleanedUrl.contains("/share/r/", ignoreCase = true)
        val isVideo = isReel ||
            cleanedUrl.contains("/watch", ignoreCase = true) ||
            cleanedUrl.contains("/videos/", ignoreCase = true) ||
            cleanedUrl.contains("/share/v/", ignoreCase = true) ||
            cleanedUrl.contains("fb.watch", ignoreCase = true)

        val metaJson = if (isMetaTokenConfigured()) {
            runCatching {
                val resp = if (isVideo) {
                    api.getFacebookVideoOEmbed(cleanedUrl, metaAppToken())
                } else {
                    api.getFacebookPostOEmbed(cleanedUrl, metaAppToken())
                }
                if (resp.isSuccessful) resp.body()?.string()?.let { JSONObject(it) } else null
            }.getOrNull()
        } else null

        val og = if (metaJson == null) fetchOpenGraph(cleanedUrl) else OpenGraphMeta()
        val mediaId = extractFacebookMediaId(cleanedUrl) ?: stableShortHash("fb", cleanedUrl)
        val creator = metaJson?.optString("author_name").orEmpty()
            .ifBlank { extractFacebookPageName(cleanedUrl).orEmpty() }
            .ifBlank { "Facebook Creator" }
        val rawTitle = metaJson?.optString("title").orEmpty()
            .ifBlank { og.title }
            .ifBlank { og.description }
            .ifBlank {
                when {
                    isReel -> "Facebook Reel ($mediaId)"
                    isVideo -> "Facebook Watch Video ($mediaId)"
                    else -> "Facebook Post ($mediaId)"
                }
            }
        val thumb = og.imageUrl.ifBlank { SocialImportPlatform.FACEBOOK.fallbackAsset }

        return SocialImportedMediaItem(
            platform = SocialImportPlatform.FACEBOOK,
            mediaId = "fb_$mediaId",
            title = rawTitle.take(140),
            creatorName = creator.take(80),
            canonicalUrl = cleanedUrl.take(400),
            thumbnailUrl = thumb.take(1000),
            isShortForm = isReel,
            isVideo = isVideo || og.type.contains("video", ignoreCase = true)
        )
    }

    private data class OpenGraphMeta(
        val title: String = "",
        val description: String = "",
        val imageUrl: String = "",
        val type: String = ""
    )

    private fun fetchOpenGraph(url: String): OpenGraphMeta {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_UA)
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            okHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching OpenGraphMeta()
                val html = resp.body?.string()?.take(200_000).orEmpty()
                OpenGraphMeta(
                    title = extractMetaTag(html, "og:title"),
                    description = extractMetaTag(html, "og:description"),
                    imageUrl = extractMetaTag(html, "og:image"),
                    type = extractMetaTag(html, "og:type")
                )
            }
        }.getOrDefault(OpenGraphMeta())
    }

    private fun extractMetaTag(html: String, propertyName: String): String {
        val patterns = listOf(
            Regex("""<meta[^>]+property=["']$propertyName["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']$propertyName["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+name=["']$propertyName["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        )
        for (regex in patterns) {
            val value = regex.find(html)?.groupValues?.getOrNull(1)
            if (!value.isNullOrBlank()) {
                return Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString().trim()
            }
        }
        return ""
    }

    private fun stripTrackingQuery(url: String): String {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val builder = uri.buildUpon().clearQuery()
        val preservedKeys = setOf("v", "story_fbid", "id")
        for (name in uri.queryParameterNames) {
            if (name in preservedKeys) {
                uri.getQueryParameter(name)?.let { builder.appendQueryParameter(name, it) }
            }
        }
        return builder.build().toString()
    }

    private fun extractTikTokVideoId(url: String): String? =
        Regex("/video/(\\d+)").find(url)?.groupValues?.getOrNull(1)

    private fun extractFacebookMediaId(url: String): String? =
        Regex("/(?:reel|videos|posts)/([a-zA-Z0-9._-]+)").find(url)?.groupValues?.getOrNull(1)
            ?: runCatching { Uri.parse(url).getQueryParameter("v") }.getOrNull()

    private fun extractFacebookPageName(url: String): String? {
        val candidate = Regex("facebook\\.com/([^/?#]+)").find(url)?.groupValues?.getOrNull(1)
            ?: return null
        return if (candidate.lowercase() in setOf("reel", "watch", "share", "groups", "story.php", "photo.php")) {
            null
        } else {
            candidate
        }
    }

    private fun stableShortHash(prefix: String, input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        val hex = digest.take(6).joinToString("") { "%02x".format(it) }
        return "${prefix}_$hex"
    }

    fun openPlatformApp(platform: SocialImportPlatform): Boolean {
        val pm = context.packageManager
        for (pkg in platform.packageIds) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                val launched = runCatching { context.startActivity(launchIntent) }.isSuccess
                if (launched) return true
            }
        }
        return openExternalUrl(platform.webUrl)
    }

    fun openExternalUrl(url: String): Boolean {
        val target = url.trim().ifBlank { return false }
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(viewIntent) }.isSuccess
    }

    private companion object {
        val URL_PATTERN: Pattern = Pattern.compile("https?://\\S+")
        const val DESKTOP_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
