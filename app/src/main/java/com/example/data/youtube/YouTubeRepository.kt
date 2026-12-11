package com.example.data.youtube

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONObject
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class YouTubeVideoItem(
    val videoId: String,
    val title: String,
    val channelName: String,
    val watchUrl: String,
    val thumbnailUrl: String,
    val isShort: Boolean = false
)

class YouTubeRepository(private val context: Context) {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val publicApi: YouTubePublicApi = Retrofit.Builder()
        .baseUrl("https://www.youtube.com/")
        .client(okHttpClient)
        .build()
        .create(YouTubePublicApi::class.java)

    private val dataApi: YouTubeDataApi = Retrofit.Builder()
        .baseUrl("https://www.googleapis.com/youtube/v3/")
        .client(okHttpClient)
        .build()
        .create(YouTubeDataApi::class.java)

    fun isApiKeyConfigured(): Boolean {
        val key = runCatching { BuildConfig.YOUTUBE_API_KEY }.getOrDefault("").trim()
        return key.isNotEmpty() && key != "MY_YOUTUBE_API_KEY"
    }

    private fun apiKey(): String = runCatching { BuildConfig.YOUTUBE_API_KEY }.getOrDefault("").trim()

    fun extractFirstYouTubeUrl(text: String): String? {
        val matcher = URL_PATTERN.matcher(text)
        while (matcher.find()) {
            val url = matcher.group(0).orEmpty()
            if (url.contains("youtube.com", ignoreCase = true) || url.contains("youtu.be", ignoreCase = true)) {
                return url.trimEnd('.', ',', ')', ']')
            }
        }
        return null
    }

    fun isYouTubeUrl(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("youtube.com/") || lower.contains("youtu.be/") || extractVideoId(text) != null
    }

    fun extractVideoId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
            return trimmed
        }
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        if (host.contains("youtu.be")) {
            val seg = uri.pathSegments.firstOrNull()?.take(11)
            if (!seg.isNullOrBlank() && seg.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) return seg
        }
        if (host.contains("youtube.com") || host.contains("youtube-nocookie.com")) {
            val vParam = uri.getQueryParameter("v")
            if (!vParam.isNullOrBlank() && vParam.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
                return vParam
            }
            val segments = uri.pathSegments
            if (segments.size >= 2 && segments[0] in setOf("shorts", "embed", "live", "v")) {
                val id = segments[1].take(11)
                if (id.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) return id
            }
        }
        return null
    }

    suspend fun resolveYouTubeInput(input: String): Result<List<YouTubeVideoItem>> = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Paste a YouTube link or video ID."))
        }
        val extractedUrl = extractFirstYouTubeUrl(trimmed) ?: trimmed
        val uri = runCatching { Uri.parse(extractedUrl) }.getOrNull()

        // 1. Check direct video / Short URL
        val videoId = extractVideoId(extractedUrl)
        if (videoId != null) {
            val isShort = extractedUrl.contains("/shorts/", ignoreCase = true)
            val canonicalUrl = if (isShort) {
                "https://www.youtube.com/shorts/$videoId"
            } else {
                "https://www.youtube.com/watch?v=$videoId"
            }
            val resp = runCatching { publicApi.getOEmbed(canonicalUrl) }.getOrNull()
            if (resp != null && resp.isSuccessful) {
                val jsonStr = resp.body()?.string().orEmpty()
                val json = runCatching { JSONObject(jsonStr) }.getOrNull()
                if (json != null) {
                    val title = json.optString("title").ifBlank { "YouTube Video ($videoId)" }
                    val author = json.optString("author_name").ifBlank { "YouTube Creator" }
                    val thumb = json.optString("thumbnail_url")
                        .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                    return@withContext Result.success(
                        listOf(
                            YouTubeVideoItem(
                                videoId = videoId,
                                title = title,
                                channelName = author,
                                watchUrl = canonicalUrl,
                                thumbnailUrl = thumb,
                                isShort = isShort
                            )
                        )
                    )
                }
            }
            return@withContext Result.success(
                listOf(
                    YouTubeVideoItem(
                        videoId = videoId,
                        title = "YouTube Video",
                        channelName = "YouTube",
                        watchUrl = canonicalUrl,
                        thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                        isShort = isShort
                    )
                )
            )
        }

        // 2. Check playlist URL (?list=...) via public Atom feed
        val playlistId = uri?.getQueryParameter("list")?.takeIf { it.isNotBlank() }
        if (playlistId != null) {
            val feedResp = runCatching { publicApi.getPlaylistFeed(playlistId) }.getOrNull()
            val xml = feedResp?.takeIf { it.isSuccessful }?.body()?.string().orEmpty()
            val items = parseAtomFeed(xml)
            if (items.isNotEmpty()) {
                return@withContext Result.success(items)
            }
        }

        // 3. Check channel ID (/channel/UC...) via public Atom feed
        val segments = uri?.pathSegments.orEmpty()
        if (segments.size >= 2 && segments[0] == "channel" && segments[1].startsWith("UC")) {
            val feedResp = runCatching { publicApi.getChannelFeed(segments[1]) }.getOrNull()
            val xml = feedResp?.takeIf { it.isSuccessful }?.body()?.string().orEmpty()
            val items = parseAtomFeed(xml)
            if (items.isNotEmpty()) {
                return@withContext Result.success(items)
            }
        }

        Result.failure(
            IllegalArgumentException("Enter a valid YouTube watch, Shorts, playlist, or /channel/UC... link.")
        )
    }

    suspend fun searchYouTube(query: String): Result<List<YouTubeVideoItem>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "Set YOUTUBE_API_KEY in the AI Studio Secrets panel to search YouTube directly. Importing links or sharing from the YouTube app works without a key."
                )
            )
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())
        val resp = runCatching {
            dataApi.searchVideos(query = cleanQuery, apiKey = apiKey())
        }.getOrElse { return@withContext Result.failure(it) }

        if (!resp.isSuccessful) {
            return@withContext Result.failure(
                IllegalStateException("YouTube search returned HTTP ${resp.code()}")
            )
        }
        val body = resp.body()?.string().orEmpty()
        val itemsArray = runCatching { JSONObject(body).optJSONArray("items") }.getOrNull()
            ?: return@withContext Result.success(emptyList())
        val out = buildList {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val vid = obj.optJSONObject("id")?.optString("videoId").orEmpty()
                if (vid.isBlank()) continue
                val snippet = obj.optJSONObject("snippet") ?: continue
                val title = snippet.optString("title").ifBlank { "YouTube Video" }
                val channel = snippet.optString("channelTitle").ifBlank { "YouTube" }
                val thumb = snippet.optJSONObject("thumbnails")
                    ?.optJSONObject("high")?.optString("url")
                    ?.ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                    ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
                add(
                    YouTubeVideoItem(
                        videoId = vid,
                        title = title,
                        channelName = channel,
                        watchUrl = "https://www.youtube.com/watch?v=$vid",
                        thumbnailUrl = thumb,
                        isShort = title.contains("#shorts", ignoreCase = true)
                    )
                )
            }
        }
        Result.success(out)
    }

    private fun parseAtomFeed(xml: String): List<YouTubeVideoItem> {
        if (xml.isBlank()) return emptyList()
        val entryRegex = Regex("<entry>(.*?)</entry>", setOf(RegexOption.DOT_MATCHES_ALL))
        val idRegex = Regex("<yt:videoId>([^<]+)</yt:videoId>")
        val titleRegex = Regex("<title>([^<]+)</title>")
        val authorRegex = Regex("<author>.*?<name>([^<]+)</name>.*?</author>", setOf(RegexOption.DOT_MATCHES_ALL))
        return entryRegex.findAll(xml).take(15).mapNotNull { match ->
            val block = match.groupValues[1]
            val vid = idRegex.find(block)?.groupValues?.get(1)?.trim() ?: return@mapNotNull null
            val title = decodeXmlEntities(titleRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty())
                .ifBlank { "YouTube Video" }
            val author = decodeXmlEntities(authorRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty())
                .ifBlank { "YouTube" }
            YouTubeVideoItem(
                videoId = vid,
                title = title,
                channelName = author,
                watchUrl = "https://www.youtube.com/watch?v=$vid",
                thumbnailUrl = "https://i.ytimg.com/vi/$vid/hqdefault.jpg",
                isShort = false
            )
        }.toList()
    }

    private fun decodeXmlEntities(s: String): String = s
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")

    fun openYouTubeApp(): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }.isSuccess
        } else {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }.isSuccess
        }
    }

    fun openVideoInYouTube(watchUrl: String, videoId: String = ""): Boolean {
        val targetUrl = watchUrl.ifBlank {
            if (videoId.isNotBlank()) "https://www.youtube.com/watch?v=$videoId" else "https://www.youtube.com"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private companion object {
        val URL_PATTERN: Pattern = Pattern.compile("https?://\\S+")
    }
}
