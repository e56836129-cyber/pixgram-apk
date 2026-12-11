package com.example.data.spotify

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class SpotifyTrackItem(
    val id: String,
    val title: String,
    val artistName: String,
    val albumName: String,
    val artworkUrl: String,
    val previewUrl: String,
    val spotifyUrl: String,
    val durationMs: Long
)

data class SpotifyPlaylistSummary(
    val id: String,
    val name: String,
    val ownerName: String,
    val trackCount: Int,
    val artworkUrl: String
)

data class SpotifySessionState(
    val isOAuthConfigured: Boolean = false,
    val isConnected: Boolean = false,
    val userDisplayName: String = "",
    val isAuthorizing: Boolean = false,
    val lastError: String? = null
)

class SpotifyRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val accountsApi: SpotifyAccountsApi = Retrofit.Builder()
        .baseUrl("https://accounts.spotify.com/")
        .client(okHttpClient)
        .build()
        .create(SpotifyAccountsApi::class.java)

    private val webApi: SpotifyWebApi = Retrofit.Builder()
        .baseUrl("https://api.spotify.com/v1/")
        .client(okHttpClient)
        .build()
        .create(SpotifyWebApi::class.java)

    private val publicApi: SpotifyPublicApi = Retrofit.Builder()
        .baseUrl("https://open.spotify.com/")
        .client(okHttpClient)
        .build()
        .create(SpotifyPublicApi::class.java)

    private val _session = MutableStateFlow(readSessionState())
    val session: StateFlow<SpotifySessionState> = _session.asStateFlow()

    fun isSpotifyClientConfigured(): Boolean {
        val id = runCatching { BuildConfig.SPOTIFY_CLIENT_ID }.getOrDefault("").trim()
        return id.isNotEmpty() && id != "MY_SPOTIFY_CLIENT_ID"
    }

    private fun clientId(): String = runCatching { BuildConfig.SPOTIFY_CLIENT_ID }.getOrDefault("").trim()

    private fun readSessionState(): SpotifySessionState {
        val token = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty()
        val display = prefs.getString(KEY_USER_NAME, "").orEmpty()
        return SpotifySessionState(
            isOAuthConfigured = isSpotifyClientConfigured(),
            isConnected = token.isNotBlank(),
            userDisplayName = display.ifBlank { "Spotify Account" }
        )
    }

    fun startOAuthPkceIntent(): Result<Intent> {
        if (!isSpotifyClientConfigured()) {
            return Result.failure(
                IllegalStateException(
                    "Set SPOTIFY_CLIENT_ID in the Secrets panel in AI Studio to enable Spotify account sign-in."
                )
            )
        }
        val codeVerifier = generateCodeVerifier()
        val codeChallenge = generateCodeChallenge(codeVerifier)
        val state = generateCodeVerifier().take(24)

        prefs.edit()
            .putString(KEY_PENDING_VERIFIER, codeVerifier)
            .putString(KEY_PENDING_STATE, state)
            .apply()

        _session.value = _session.value.copy(isAuthorizing = true, lastError = null)

        val uri = Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
            .appendQueryParameter("client_id", clientId())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", OAUTH_SCOPES)
            .build()

        return Result.success(Intent(Intent.ACTION_VIEW, uri))
    }

    suspend fun handleOAuthRedirect(callbackUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        if (callbackUri.scheme != "pixgram" || callbackUri.host != "spotify-callback") {
            return@withContext Result.failure(IllegalArgumentException("Not a Spotify callback URI"))
        }

        val err = callbackUri.getQueryParameter("error")
        if (!err.isNullOrBlank()) {
            _session.value = _session.value.copy(isAuthorizing = false, lastError = "Spotify sign-in cancelled ($err)")
            return@withContext Result.failure(IllegalStateException("Spotify sign-in failed: $err"))
        }

        val code = callbackUri.getQueryParameter("code")
        val returnedState = callbackUri.getQueryParameter("state")
        val expectedState = prefs.getString(KEY_PENDING_STATE, "")
        val verifier = prefs.getString(KEY_PENDING_VERIFIER, "")

        if (code.isNullOrBlank() || verifier.isNullOrBlank() || returnedState != expectedState) {
            _session.value = _session.value.copy(isAuthorizing = false, lastError = "Invalid Spotify OAuth state")
            return@withContext Result.failure(IllegalStateException("Invalid Spotify authorization response"))
        }

        return@withContext runCatching {
            val response = accountsApi.exchangeCodeForToken(
                code = code,
                redirectUri = REDIRECT_URI,
                clientId = clientId(),
                codeVerifier = verifier
            )
            val bodyStr = response.body()?.string().orEmpty()
            if (!response.isSuccessful || bodyStr.isBlank()) {
                val errBody = response.errorBody()?.string().orEmpty()
                throw IllegalStateException("Spotify token exchange failed (${response.code()}): $errBody")
            }
            val json = JSONObject(bodyStr)
            val accessToken = json.getString("access_token")
            val refreshToken = json.optString("refresh_token", "")
            val expiresInSec = json.optLong("expires_in", 3600L)
            val expiresAtMs = System.currentTimeMillis() + (expiresInSec - 60L).coerceAtLeast(60L) * 1000L

            var userName = "Spotify User"
            val meResp = webApi.getCurrentProfile("Bearer $accessToken")
            if (meResp.isSuccessful) {
                val meBody = meResp.body()?.string().orEmpty()
                if (meBody.isNotBlank()) {
                    val meJson = JSONObject(meBody)
                    userName = meJson.optString("display_name", "").ifBlank {
                        meJson.optString("id", "Spotify User")
                    }
                }
            }

            prefs.edit()
                .remove(KEY_PENDING_VERIFIER)
                .remove(KEY_PENDING_STATE)
                .putString(KEY_ACCESS_TOKEN, accessToken)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_EXPIRES_AT, expiresAtMs)
                .putString(KEY_USER_NAME, userName)
                .apply()

            _session.value = SpotifySessionState(
                isOAuthConfigured = isSpotifyClientConfigured(),
                isConnected = true,
                userDisplayName = userName,
                isAuthorizing = false,
                lastError = null
            )
            userName
        }.onFailure { error ->
            _session.value = _session.value.copy(
                isAuthorizing = false,
                lastError = error.localizedMessage ?: "Spotify sign-in failed"
            )
        }
    }

    fun disconnectSpotify() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_USER_NAME)
            .remove(KEY_PENDING_VERIFIER)
            .remove(KEY_PENDING_STATE)
            .apply()
        _session.value = SpotifySessionState(
            isOAuthConfigured = isSpotifyClientConfigured(),
            isConnected = false,
            userDisplayName = "",
            isAuthorizing = false,
            lastError = null
        )
    }

    private suspend fun requireValidAccessToken(): String {
        val token = prefs.getString(KEY_ACCESS_TOKEN, "").orEmpty()
        if (token.isBlank()) {
            throw IllegalStateException("Connect your Spotify account first.")
        }
        val expiresAt = prefs.getLong(KEY_EXPIRES_AT, 0L)
        if (System.currentTimeMillis() < expiresAt) {
            return token
        }
        val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, "").orEmpty()
        if (refreshToken.isBlank() || !isSpotifyClientConfigured()) {
            return token
        }
        val resp = accountsApi.refreshAccessToken(
            refreshToken = refreshToken,
            clientId = clientId()
        )
        val bodyStr = resp.body()?.string().orEmpty()
        if (!resp.isSuccessful || bodyStr.isBlank()) {
            disconnectSpotify()
            throw IllegalStateException("Spotify session expired. Please reconnect.")
        }
        val json = JSONObject(bodyStr)
        val newToken = json.getString("access_token")
        val newRefresh = json.optString("refresh_token", refreshToken)
        val expiresIn = json.optLong("expires_in", 3600L)
        val newExpiry = System.currentTimeMillis() + (expiresIn - 60L).coerceAtLeast(60L) * 1000L
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, newToken)
            .putString(KEY_REFRESH_TOKEN, newRefresh)
            .putLong(KEY_EXPIRES_AT, newExpiry)
            .apply()
        return newToken
    }

    suspend fun fetchSavedTracks(): Result<List<SpotifyTrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireValidAccessToken()
            val resp = webApi.getSavedTracks("Bearer $token")
            val body = resp.body()?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                throw IllegalStateException("Could not load Liked Songs (${resp.code()})")
            }
            val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                    parseTrackObject(trackObj)?.let { add(it) }
                }
            }
        }
    }

    suspend fun fetchUserPlaylists(): Result<List<SpotifyPlaylistSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireValidAccessToken()
            val resp = webApi.getUserPlaylists("Bearer $token")
            val body = resp.body()?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                throw IllegalStateException("Could not load Spotify playlists (${resp.code()})")
            }
            val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val name = obj.optString("name", "")
                    if (id.isBlank() || name.isBlank()) continue
                    val owner = obj.optJSONObject("owner")?.optString("display_name", "Spotify") ?: "Spotify"
                    val trackCount = obj.optJSONObject("tracks")?.optInt("total", 0) ?: 0
                    val art = obj.optJSONArray("images")?.optJSONObject(0)?.optString("url", "") ?: ""
                    add(
                        SpotifyPlaylistSummary(
                            id = id,
                            name = name,
                            ownerName = owner,
                            trackCount = trackCount,
                            artworkUrl = art
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchPlaylistTracks(playlistId: String): Result<List<SpotifyTrackItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val token = requireValidAccessToken()
            val resp = webApi.getPlaylistTracks("Bearer $token", playlistId = playlistId)
            val body = resp.body()?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                throw IllegalStateException("Could not load playlist tracks (${resp.code()})")
            }
            val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val trackObj = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                    parseTrackObject(trackObj)?.let { add(it) }
                }
            }
        }
    }

    suspend fun searchSpotifyCatalog(query: String): Result<List<SpotifyTrackItem>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())
        runCatching {
            val token = requireValidAccessToken()
            val resp = webApi.searchTracks("Bearer $token", query = trimmed)
            val body = resp.body()?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                throw IllegalStateException("Spotify search failed (${resp.code()})")
            }
            val tracksObj = JSONObject(body).optJSONObject("tracks") ?: JSONObject()
            val items = tracksObj.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val trackObj = items.optJSONObject(i) ?: continue
                    parseTrackObject(trackObj)?.let { add(it) }
                }
            }
        }
    }

    /**
     * Resolves any public Spotify track, album, or playlist URL (or spotify:track:... URI)
     * using Spotify's public oEmbed API and Embed metadata—no API key required.
     */
    suspend fun resolveSpotifyLink(rawInput: String): Result<SpotifyTrackItem> = withContext(Dispatchers.IO) {
        val normalizedUrl = normalizeSpotifyUrl(rawInput)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Enter a valid Spotify link (e.g. https://open.spotify.com/track/...) or spotify:track: URI.")
            )

        runCatching {
            val oembedResp = publicApi.getOEmbed(normalizedUrl)
            val oembedBody = oembedResp.body()?.string().orEmpty()
            if (!oembedResp.isSuccessful || oembedBody.isBlank()) {
                throw IllegalStateException("Could not resolve Spotify link (${oembedResp.code()}). Check the URL and try again.")
            }
            val oembedJson = JSONObject(oembedBody)
            val title = oembedJson.optString("title", "").trim().ifBlank { "Spotify Audio" }
            val artworkUrl = oembedJson.optString("thumbnail_url", "").trim()
            val iframeUrl = oembedJson.optString("iframe_url", "")
            var artistName = "Spotify"
            var previewUrl = ""
            var durationMs = 0L

            // Inspect embed page for richer artist attribution + optional audioPreview stream URL
            val embedTarget = iframeUrl.ifBlank {
                val trackId = extractTrackId(normalizedUrl)
                if (trackId != null) "https://open.spotify.com/embed/track/$trackId" else normalizedUrl
            }
            val embedHtml = runCatching {
                publicApi.fetchHtml(embedTarget).body()?.string().orEmpty()
            }.getOrDefault("")

            if (embedHtml.isNotBlank()) {
                val previewMatch = Regex(""""audioPreview"\s*:\s*\{\s*"url"\s*:\s*"([^"]+)"""").find(embedHtml)
                if (previewMatch != null) {
                    previewUrl = previewMatch.groupValues[1].replace("\\u002F", "/").replace("\\/", "/")
                }
                val artistMatch = Regex(""""artists"\s*:\s*\[\s*\{[^}]*"name"\s*:\s*"([^"]+)"""").find(embedHtml)
                if (artistMatch != null) {
                    artistName = decodeJsonEscapes(artistMatch.groupValues[1])
                } else {
                    val subtitleMatch = Regex(""""subtitle"\s*:\s*"([^"]+)"""").find(embedHtml)
                    if (subtitleMatch != null) {
                        artistName = decodeJsonEscapes(subtitleMatch.groupValues[1])
                    }
                }
                val durationMatch = Regex(""""duration"\s*:\s*(\d+)""").find(embedHtml)
                if (durationMatch != null) {
                    durationMs = durationMatch.groupValues[1].toLongOrNull() ?: 0L
                }
            }

            if (artistName == "Spotify") {
                // Fallback to og:description from public web page if embed didn't carry artist
                val pageHtml = runCatching {
                    publicApi.fetchHtml(normalizedUrl).body()?.string().orEmpty()
                }.getOrDefault("")
                val ogDesc = Regex("""<meta\s+(?:property|name)="og:description"\s+content="([^"]+)"""").find(pageHtml)
                val descText = ogDesc?.groupValues?.getOrNull(1).orEmpty()
                if (descText.isNotBlank()) {
                    artistName = descText.substringBefore(" · ").substringBefore("•").trim().ifBlank { "Spotify" }
                }
            }

            val idPart = extractEntityId(normalizedUrl) ?: title.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24)
            SpotifyTrackItem(
                id = "sp_$idPart",
                title = title,
                artistName = artistName.take(80),
                albumName = "Spotify",
                artworkUrl = artworkUrl,
                previewUrl = previewUrl,
                spotifyUrl = normalizedUrl,
                durationMs = durationMs
            )
        }
    }

    private fun parseTrackObject(obj: JSONObject): SpotifyTrackItem? {
        val id = obj.optString("id", "")
        val name = obj.optString("name", "")
        if (id.isBlank() || name.isBlank()) return null

        val artistsArr = obj.optJSONArray("artists") ?: JSONArray()
        val artistNames = buildList {
            for (i in 0 until artistsArr.length()) {
                val n = artistsArr.optJSONObject(i)?.optString("name", "").orEmpty()
                if (n.isNotBlank()) add(n)
            }
        }.joinToString(", ").ifBlank { "Spotify Artist" }

        val albumObj = obj.optJSONObject("album")
        val albumName = albumObj?.optString("name", "").orEmpty()
        val artworkUrl = albumObj?.optJSONArray("images")?.optJSONObject(0)?.optString("url", "").orEmpty()
        val previewUrl = obj.optString("preview_url", "").takeIf { it != "null" }.orEmpty()
        val spotifyUrl = obj.optJSONObject("external_urls")?.optString("spotify", "")
            ?.ifBlank { "https://open.spotify.com/track/$id" }
            ?: "https://open.spotify.com/track/$id"
        val durationMs = obj.optLong("duration_ms", 0L).coerceAtLeast(0L)

        return SpotifyTrackItem(
            id = "sp_$id",
            title = name,
            artistName = artistNames.take(80),
            albumName = albumName,
            artworkUrl = artworkUrl,
            previewUrl = previewUrl,
            spotifyUrl = spotifyUrl,
            durationMs = durationMs
        )
    }

    private fun normalizeSpotifyUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("spotify:", ignoreCase = true)) {
            val parts = trimmed.split(":")
            if (parts.size >= 3) {
                val type = parts[1].lowercase()
                val id = parts[2].substringBefore("?")
                if (id.isNotBlank() && type in setOf("track", "album", "playlist", "episode")) {
                    return "https://open.spotify.com/$type/$id"
                }
            }
            return null
        }
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (!host.endsWith("spotify.com") && host != "spotify.link") return null
        val cleanUri = if (uri.scheme.isNullOrBlank()) "https://$trimmed" else trimmed
        return cleanUri.substringBefore("?")
    }

    private fun extractTrackId(url: String): String? {
        val match = Regex("""/track/([a-zA-Z0-9]+)""").find(url)
        return match?.groupValues?.getOrNull(1)
    }

    private fun extractEntityId(url: String): String? {
        val match = Regex("""/(track|album|playlist|episode)/([a-zA-Z0-9]+)""").find(url)
        return match?.groupValues?.getOrNull(2)
    }

    private fun decodeJsonEscapes(value: String): String {
        return runCatching {
            JSONObject("{\"v\":\"$value\"}").getString("v")
        }.getOrDefault(value)
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private companion object {
        const val PREFS_NAME = "pixgram_spotify_session"
        const val KEY_ACCESS_TOKEN = "access_token"
        const val KEY_REFRESH_TOKEN = "refresh_token"
        const val KEY_EXPIRES_AT = "expires_at_ms"
        const val KEY_USER_NAME = "user_display_name"
        const val KEY_PENDING_VERIFIER = "pending_code_verifier"
        const val KEY_PENDING_STATE = "pending_oauth_state"
        const val REDIRECT_URI = "pixgram://spotify-callback"
        const val OAUTH_SCOPES = "user-library-read playlist-read-private playlist-read-collaborative user-read-private"
    }
}
