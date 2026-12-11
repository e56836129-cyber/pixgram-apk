package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.R
import com.example.data.StarterShowcase
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val base64BitmapCache = LruCache<String, ImageBitmap>(24)

private const val MAX_CACHED_VIDEO_BYTES = 512L * 1024L * 1024L
private const val MAX_VIDEO_CACHE_TOTAL_BYTES = 2048L * 1024L * 1024L
private const val MAX_VIDEO_CACHE_FILES = 300
private const val VIDEO_RELOCATIONS_PREFS = "pixgram_video_relocations"

enum class VideoSourceKind {
    DIRECT_STREAM_OR_LOCAL,
    EXTERNAL_PAGE_ONLY,
    UNAVAILABLE
}

enum class VideoPlaybackFailureKind {
    NO_INTERNET,
    SERVER_ERROR,
    TRY_AGAIN
}

fun isNetworkAvailable(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
    val network = cm.activeNetwork ?: return false
    val capabilities = cm.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun classifyVideoPlaybackError(
    isOnline: Boolean,
    isRemoteStream: Boolean,
    mediaPlayerWhat: Int = 0,
    mediaPlayerExtra: Int = 0,
    rawMessage: String? = null
): VideoPlaybackFailureKind {
    if (!isOnline && isRemoteStream) {
        return VideoPlaybackFailureKind.NO_INTERNET
    }
    val msg = rawMessage.orEmpty().lowercase()
    if (msg.contains("no internet") ||
        msg.contains("offline") ||
        msg.contains("unknown host") ||
        msg.contains("failed to connect") ||
        msg.contains("network")
    ) {
        return VideoPlaybackFailureKind.NO_INTERNET
    }
    if (mediaPlayerWhat == MediaPlayer.MEDIA_ERROR_SERVER_DIED ||
        mediaPlayerExtra == MediaPlayer.MEDIA_ERROR_TIMED_OUT ||
        (isRemoteStream && mediaPlayerExtra == MediaPlayer.MEDIA_ERROR_IO) ||
        msg.contains("server error") ||
        msg.contains("server died") ||
        msg.contains("timed out") ||
        msg.contains("http 5") ||
        msg.contains("status 5")
    ) {
        return VideoPlaybackFailureKind.SERVER_ERROR
    }
    return VideoPlaybackFailureKind.TRY_AGAIN
}

data class ResolvedVideoSource(
    val kind: VideoSourceKind,
    val directUri: String = "",
    val externalUrl: String = ""
)

fun isExternalSocialPageUrl(rawUrl: String): Boolean {
    val normalized = rawUrl.trim().lowercase(Locale.US)
    if (normalized.isBlank()) return false
    if (!(normalized.startsWith("http://") || normalized.startsWith("https://"))) return false
    val directExtensions = listOf(".mp4", ".m4v", ".mov", ".webm", ".m3u8", ".mpd", ".3gp", ".mkv")
    val withoutQuery = normalized.substringBefore('?').substringBefore('#')
    if (directExtensions.any { withoutQuery.endsWith(it) }) return false
    val socialDomains = listOf(
        "youtube.com/",
        "youtu.be/",
        "m.youtube.com/",
        "instagram.com/",
        "tiktok.com/",
        "vm.tiktok.com/",
        "facebook.com/",
        "m.facebook.com/",
        "fb.watch/"
    )
    return socialDomains.any { normalized.contains(it) }
}

fun isDirectPlayableVideoUri(uriString: String): Boolean {
    val trimmed = uriString.trim()
    if (trimmed.isBlank()) return false
    if (isExternalSocialPageUrl(trimmed)) return false
    val lower = trimmed.lowercase(Locale.US)
    return lower.startsWith("file://") ||
        lower.startsWith("content://") ||
        lower.startsWith("android.resource://") ||
        lower.startsWith("https://") ||
        lower.startsWith("http://") ||
        trimmed.startsWith("/")
}

fun isDeviceLocalVideoReference(rawUriOrPath: String): Boolean {
    val trimmed = rawUriOrPath.trim()
    if (trimmed.isBlank()) return false
    val lower = trimmed.lowercase(Locale.US)
    return lower.startsWith("file://") ||
        lower.startsWith("content://") ||
        lower.startsWith("android.resource://") ||
        trimmed.startsWith("/")
}

fun classifyVideoSource(
    videoUriString: String,
    externalFallbackUrl: String = ""
): ResolvedVideoSource {
    val trimmedVideo = videoUriString.trim()
    val trimmedFallback = externalFallbackUrl.trim()
    return when {
        isExternalSocialPageUrl(trimmedVideo) -> ResolvedVideoSource(
            kind = VideoSourceKind.EXTERNAL_PAGE_ONLY,
            externalUrl = trimmedFallback.ifBlank { trimmedVideo }
        )
        isDirectPlayableVideoUri(trimmedVideo) -> ResolvedVideoSource(
            kind = VideoSourceKind.DIRECT_STREAM_OR_LOCAL,
            directUri = trimmedVideo,
            externalUrl = trimmedFallback
        )
        trimmedFallback.startsWith("http://", ignoreCase = true) ||
            trimmedFallback.startsWith("https://", ignoreCase = true) -> ResolvedVideoSource(
            kind = VideoSourceKind.EXTERNAL_PAGE_ONLY,
            externalUrl = trimmedFallback
        )
        else -> ResolvedVideoSource(
            kind = VideoSourceKind.UNAVAILABLE,
            externalUrl = trimmedFallback
        )
    }
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

fun safeStartShareChooser(context: Context, shareText: String, chooserTitle: String): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    return runCatching {
        val chooser = Intent.createChooser(intent, chooserTitle)
        if (context.findActivityOrNull() == null) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}

fun safeOpenExternalUrl(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return false
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
    if (scheme != "http" && scheme != "https") return false
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        if (context.findActivityOrNull() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

enum class PhotoSourceKind {
    STARTER_ASSET,
    BASE64_DATA_URI,
    URI_OR_PATH,
    UNAVAILABLE
}

fun classifyPhotoSource(imageKey: String): PhotoSourceKind {
    val trimmed = imageKey.trim()
    if (trimmed.isBlank()) return PhotoSourceKind.UNAVAILABLE
    if (resolveStarterDrawable(trimmed) != null) return PhotoSourceKind.STARTER_ASSET
    val lower = trimmed.lowercase(Locale.US)
    if (lower.startsWith("data:image/")) return PhotoSourceKind.BASE64_DATA_URI
    if (lower.startsWith("http://") ||
        lower.startsWith("https://") ||
        lower.startsWith("content://") ||
        lower.startsWith("file://") ||
        lower.startsWith("android.resource://") ||
        trimmed.startsWith("/")
    ) {
        return PhotoSourceKind.URI_OR_PATH
    }
    return PhotoSourceKind.UNAVAILABLE
}

private fun decodeBoundedBase64Image(imageKey: String): ImageBitmap? {
    synchronized(base64BitmapCache) {
        base64BitmapCache.get(imageKey)
    }?.let { return it }
    return runCatching {
        val rawPart = imageKey.substringAfter("base64,", "").replace("\\s+".toRegex(), "")
        if (rawPart.isBlank()) return@runCatching null
        val bytes = runCatching { Base64.decode(rawPart, Base64.DEFAULT) }
            .getOrElse { Base64.decode(rawPart, Base64.URL_SAFE) }
        if (bytes.isEmpty()) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1080)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()?.also { bmp ->
            synchronized(base64BitmapCache) {
                base64BitmapCache.put(imageKey, bmp)
            }
        }
    }.getOrNull()
}

data class PickedVisualMediaResult(
    val thumbnailKey: String,
    val isVideo: Boolean,
    val videoUriString: String = "",
    val durationLabel: String = "",
    val id: String = UUID.randomUUID().toString()
)

fun resolveStarterDrawable(key: String): Int? = when (key) {
    StarterShowcase.ASSET_COFFEE -> R.drawable.img_feed_coffee
    StarterShowcase.ASSET_COAST -> R.drawable.img_feed_coast
    StarterShowcase.ASSET_ARCHITECTURE -> R.drawable.img_feed_architecture
    StarterShowcase.ASSET_NEON -> R.drawable.img_feed_neon
    StarterShowcase.ASSET_MAR10_BANNER -> R.drawable.img_mar10_banner
    StarterShowcase.ASSET_MAR10_WALLPAPER -> R.drawable.img_mar10_wallpaper
    else -> null
}

@Composable
private fun PhotoErrorFallback(
    allowRetry: Boolean,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (allowRetry && onRetry != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.BrokenImage,
                    contentDescription = stringResource(R.string.photo_load_error),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = stringResource(R.string.photo_load_error),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.photo_unavailable_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                FilledTonalButton(
                    onClick = onRetry,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("photo_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.retry_action))
                }
            }
        } else {
            Icon(
                imageVector = Icons.Outlined.BrokenImage,
                contentDescription = stringResource(R.string.photo_load_error),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PixgramMediaImage(
    imageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    showLoadingIndicator: Boolean = false,
    allowRetryOnError: Boolean = false,
    colorFilter: ColorFilter? = null
) {
    val context = LocalContext.current
    var reloadNonce by remember(imageKey) { mutableIntStateOf(0) }
    val sourceKind = remember(imageKey) { classifyPhotoSource(imageKey) }

    when (sourceKind) {
        PhotoSourceKind.STARTER_ASSET -> {
            val drawableRes = resolveStarterDrawable(imageKey.trim()) ?: R.drawable.img_feed_coffee
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                colorFilter = colorFilter
            )
        }
        PhotoSourceKind.BASE64_DATA_URI -> {
            val bitmap = remember(imageKey, reloadNonce) {
                decodeBoundedBase64Image(imageKey)
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale,
                    colorFilter = colorFilter
                )
            } else {
                PhotoErrorFallback(
                    allowRetry = allowRetryOnError,
                    onRetry = { reloadNonce += 1 },
                    modifier = modifier
                )
            }
        }
        PhotoSourceKind.URI_OR_PATH -> {
            val trimmed = imageKey.trim()
            val modelData: Any = remember(trimmed) {
                if (trimmed.startsWith("/")) File(trimmed) else trimmed
            }
            val request = remember(modelData, reloadNonce, context) {
                ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(true)
                    .setParameter("retry_nonce", reloadNonce, memoryCacheKey = null)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (showLoadingIndicator) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    is AsyncImagePainter.State.Error -> {
                        PhotoErrorFallback(
                            allowRetry = allowRetryOnError,
                            onRetry = { reloadNonce += 1 },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        SubcomposeAsyncImageContent(colorFilter = colorFilter)
                    }
                }
            }
        }
        PhotoSourceKind.UNAVAILABLE -> {
            if (allowRetryOnError) {
                PhotoErrorFallback(
                    allowRetry = false,
                    onRetry = null,
                    modifier = modifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_feed_coffee),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale,
                    colorFilter = colorFilter
                )
            }
        }
    }
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    videoWidth: Int,
    videoHeight: Int
) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return
    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
    val viewRatio = viewW / viewH
    val scaleX: Float
    val scaleY: Float
    if (videoRatio > viewRatio) {
        scaleX = videoRatio / viewRatio
        scaleY = 1f
    } else {
        scaleX = 1f
        scaleY = viewRatio / videoRatio
    }
    val matrix = Matrix().apply {
        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
    }
    textureView.setTransform(matrix)
}

internal fun buildCandidateLocalVideoPaths(
    rawUriOrPath: String,
    filesDirPath: String?,
    cacheDirPath: String?,
    extraDirs: List<String> = emptyList()
): List<String> {
    val trimmed = rawUriOrPath.trim()
    if (trimmed.isBlank()) return emptyList()
    val lower = trimmed.lowercase(Locale.US)
    if (lower.startsWith("http://") || lower.startsWith("https://")) return emptyList()

    val parsedPath = when {
        lower.startsWith("file://") -> {
            val afterScheme = trimmed.substring(7)
            val rawPath = if (afterScheme.startsWith("localhost/", ignoreCase = true)) {
                afterScheme.removePrefix("localhost")
            } else {
                afterScheme
            }
            rawPath.substringBefore('?').substringBefore('#')
        }
        lower.startsWith("content://") -> {
            trimmed.substringBefore('?').substringBefore('#')
        }
        else -> trimmed.substringBefore('?').substringBefore('#')
    }
    if (parsedPath.isBlank()) return emptyList()
    val decodedPath = runCatching { Uri.decode(parsedPath) }.getOrNull()
        ?: parsedPath.replace("%20", " ")
    val fileName = decodedPath.substringAfterLast('/').takeIf {
        it.isNotBlank() && it != decodedPath && (it.contains('.') || it.startsWith("vid_") || it.startsWith("short_"))
    } ?: parsedPath.substringAfterLast('/').takeIf {
        it.isNotBlank() && (it.contains('.') || it.startsWith("vid_") || it.startsWith("short_"))
    }

    val candidates = linkedSetOf<String>()
    if (!lower.startsWith("content://")) {
        candidates.add(parsedPath)
        if (decodedPath.isNotBlank()) {
            candidates.add(decodedPath)
        }
    }
    if (!fileName.isNullOrBlank()) {
        if (!filesDirPath.isNullOrBlank()) {
            val baseFiles = filesDirPath.trimEnd('/')
            candidates.add("$baseFiles/pixgram_videos/$fileName")
            candidates.add("$baseFiles/recorded_shorts/$fileName")
            candidates.add("$baseFiles/offline_media/$fileName")
            candidates.add("$baseFiles/$fileName")
        }
        if (!cacheDirPath.isNullOrBlank()) {
            val baseCache = cacheDirPath.trimEnd('/')
            candidates.add("$baseCache/pixgram_videos/$fileName")
            candidates.add("$baseCache/recorded_shorts/$fileName")
            candidates.add("$baseCache/$fileName")
        }
        for (extraDir in extraDirs) {
            val cleanExtra = extraDir.trim().trimEnd('/')
            if (cleanExtra.isNotBlank()) {
                candidates.add("$cleanExtra/pixgram_videos/$fileName")
                candidates.add("$cleanExtra/recorded_shorts/$fileName")
                candidates.add("$cleanExtra/$fileName")
            }
        }
    }
    return candidates.toList()
}

private fun resolveCandidateLocalVideoFile(context: Context, rawUriOrPath: String): File? {
    val extraDirs = listOfNotNull(
        runCatching { context.getExternalFilesDir(null)?.absolutePath }.getOrNull(),
        runCatching { context.externalCacheDir?.absolutePath }.getOrNull()
    )
    val candidates = buildCandidateLocalVideoPaths(
        rawUriOrPath = rawUriOrPath,
        filesDirPath = context.filesDir?.absolutePath,
        cacheDirPath = context.cacheDir?.absolutePath,
        extraDirs = extraDirs
    )
    for (path in candidates) {
        val f = File(path)
        if (f.exists() && f.isFile && f.canRead() && f.length() > 0L) {
            runCatching { f.setLastModified(System.currentTimeMillis()) }
            return f
        }
    }
    return null
}

internal fun extractRelocationFilenameKey(rawUriOrPath: String): String? {
    val trimmed = rawUriOrPath.trim().substringBefore('?').substringBefore('#')
    if (trimmed.isBlank()) return null
    val decoded = runCatching { Uri.decode(trimmed) }.getOrNull() ?: trimmed.replace("%20", " ")
    val leaf = decoded.substringAfterLast('/').trim()
    if (leaf.isBlank() || leaf == decoded) return null
    val lower = leaf.lowercase(Locale.US)
    val videoExts = listOf(".mp4", ".mov", ".m4v", ".webm", ".3gp", ".mkv")
    return if (videoExts.any { lower.endsWith(it) }) "name:$lower" else null
}

private object VideoRelocationStore {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(VIDEO_RELOCATIONS_PREFS, Context.MODE_PRIVATE)

    fun getResolvedUri(context: Context, originalUri: String): String? {
        val key = originalUri.trim()
        if (key.isBlank()) return null
        val store = prefs(context)
        val keysToCheck = listOfNotNull(key, extractRelocationFilenameKey(key))
        for (lookupKey in keysToCheck) {
            val saved = store.getString(lookupKey, null)?.trim().orEmpty()
            if (saved.isBlank()) continue
            if (saved.startsWith("file://", ignoreCase = true) || saved.startsWith("/")) {
                val resolvedFile = resolveCandidateLocalVideoFile(context, saved)
                if (resolvedFile != null) {
                    return Uri.fromFile(resolvedFile).toString()
                } else {
                    store.edit().remove(lookupKey).apply()
                }
            } else {
                return saved
            }
        }
        return null
    }

    fun saveRelocation(context: Context, originalUri: String, resolvedUri: String) {
        val key = originalUri.trim()
        val value = resolvedUri.trim()
        if (key.isBlank() || value.isBlank()) return
        val editor = prefs(context).edit()
        if (key != value) {
            editor.putString(key, value)
        }
        extractRelocationFilenameKey(key)?.let { fileKey ->
            editor.putString(fileKey, value)
        }
        editor.apply()
    }
}

private fun isLocalVideoAvailableOnDevice(context: Context, uriString: String): Boolean {
    val trimmed = uriString.trim()
    if (trimmed.isBlank()) return false
    val lower = trimmed.lowercase(Locale.US)
    if (lower.startsWith("http://") || lower.startsWith("https://")) return true
    val effective = VideoRelocationStore.getResolvedUri(context, trimmed) ?: trimmed
    val effLower = effective.lowercase(Locale.US)
    if (effLower.startsWith("file://") || effective.startsWith("/")) {
        return resolveCandidateLocalVideoFile(context, effective) != null
    }
    if (effLower.startsWith("content://") || effLower.startsWith("android.resource://")) {
        if (resolveCandidateLocalVideoFile(context, effective) != null) return true
        val parsed = runCatching { Uri.parse(effective) }.getOrNull() ?: return false
        val afdOk = runCatching {
            context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
        }.getOrDefault(false)
        if (afdOk) return true
        return runCatching {
            context.contentResolver.openInputStream(parsed)?.use { true } ?: false
        }.getOrDefault(false)
    }
    return false
}

private fun trySetLocalFileDataSource(
    context: Context,
    player: MediaPlayer,
    file: File
): Boolean {
    if (runCatching {
            FileInputStream(file).use { fis ->
                player.setDataSource(fis.fd)
            }
        }.isSuccess
    ) {
        return true
    }
    if (runCatching { player.setDataSource(file.absolutePath) }.isSuccess) {
        return true
    }
    return runCatching { player.setDataSource(context, Uri.fromFile(file)) }.isSuccess
}

private fun configureDataSourceSafely(
    context: Context,
    player: MediaPlayer,
    uriString: String
): String? {
    val trimmed = uriString.trim()
    val unavailableMsg = context.getString(R.string.video_unavailable_device)
    val effective = VideoRelocationStore.getResolvedUri(context, trimmed) ?: trimmed
    val parsedUri = runCatching { Uri.parse(effective) }.getOrNull()
        ?: return context.getString(R.string.video_play_error)
    val scheme = parsedUri.scheme?.lowercase(Locale.US).orEmpty()

    return when {
        scheme == "file" || effective.startsWith("/") -> {
            val resolvedFile = resolveCandidateLocalVideoFile(context, effective)
                ?: return unavailableMsg
            if (trySetLocalFileDataSource(context, player, resolvedFile)) {
                null
            } else {
                unavailableMsg
            }
        }
        scheme == "content" || scheme == "android.resource" -> {
            // 0) Direct local file lookup if this is an app FileProvider URI
            val directLocal = resolveCandidateLocalVideoFile(context, effective)
            if (directLocal != null && trySetLocalFileDataSource(context, player, directLocal)) {
                return null
            }
            runCatching { player.reset() }

            // 1) Android's native ContentResolver MediaPlayer binding (handles cloud picker + MediaDataSource)
            if (runCatching { player.setDataSource(context, parsedUri) }.isSuccess) {
                return null
            }
            runCatching { player.reset() }

            // 2) ParcelFileDescriptor fallback
            val pfdSet = runCatching {
                context.contentResolver.openFileDescriptor(parsedUri, "r")?.use { pfd ->
                    player.setDataSource(pfd.fileDescriptor)
                    true
                } ?: false
            }.getOrDefault(false)
            if (pfdSet) return null
            runCatching { player.reset() }

            // 3) AssetFileDescriptor fallback
            val afdSet = runCatching {
                context.contentResolver.openAssetFileDescriptor(parsedUri, "r")?.use { afd ->
                    if (afd.declaredLength < 0L) {
                        player.setDataSource(afd.fileDescriptor)
                    } else {
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.declaredLength)
                    }
                    true
                } ?: false
            }.getOrDefault(false)
            if (afdSet) return null
            runCatching { player.reset() }

            // 4) Last-resort local cache copy so non-seekable ContentProviders play reliably
            val cachedUriString = cachePickedVideoLocally(context, parsedUri)
            if (cachedUriString != null) {
                val cachedFile = resolveCandidateLocalVideoFile(context, cachedUriString)
                if (cachedFile != null && trySetLocalFileDataSource(context, player, cachedFile)) {
                    VideoRelocationStore.saveRelocation(context, trimmed, cachedUriString)
                    return null
                }
            }
            unavailableMsg
        }
        scheme == "http" || scheme == "https" -> {
            if (runCatching { player.setDataSource(context, parsedUri) }.isSuccess) {
                null
            } else {
                runCatching { player.reset() }
                runCatching {
                    player.setDataSource(context, parsedUri, mapOf("User-Agent" to "PixgramAndroid/1.0"))
                    null
                }.getOrElse {
                    context.getString(R.string.video_play_error)
                }
            }
        }
        else -> unavailableMsg
    }
}

private class VideoControllerHolder {
    var mediaPlayer: MediaPlayer? = null
    var textureView: TextureView? = null
    var surfaceTexture: SurfaceTexture? = null
    var surface: Surface? = null
    var isPrepared: Boolean = false
    var videoWidth: Int = 0
    var videoHeight: Int = 0
    var generation: Long = 0L

    fun applyTransform() {
        val tv = textureView ?: return
        applyCenterCropTransform(tv, videoWidth, videoHeight)
    }

    fun releasePlayerOnly() {
        generation += 1L
        isPrepared = false
        videoWidth = 0
        videoHeight = 0
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.setOnInfoListener(null) }
            runCatching { mp.setOnVideoSizeChangedListener(null) }
            runCatching { mp.setSurface(null) }
            runCatching {
                if (mp.isPlaying) {
                    mp.stop()
                }
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    fun releaseAll() {
        releasePlayerOnly()
        val s = surface
        surface = null
        if (s != null) {
            runCatching { s.release() }
        }
        surfaceTexture = null
        textureView?.surfaceTextureListener = null
        textureView = null
    }
}

@Composable
fun PixgramVideoPlayer(
    videoUriString: String,
    posterImageKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    externalFallbackUrl: String = "",
    playbackSpeed: Float = 1f,
    posterColorFilter: ColorFilter? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var relinkedUri by remember(videoUriString) {
        mutableStateOf(VideoRelocationStore.getResolvedUri(context, videoUriString))
    }
    val effectiveUri = relinkedUri?.takeIf { it.isNotBlank() } ?: videoUriString
    val resolved = remember(effectiveUri, externalFallbackUrl) {
        classifyVideoSource(effectiveUri, externalFallbackUrl)
    }

    var isPlaying by remember(videoUriString) { mutableStateOf(false) }
    var isMuted by remember(videoUriString) { mutableStateOf(false) }
    var isBuffering by remember(videoUriString) { mutableStateOf(false) }
    var firstFrameRendered by remember(videoUriString) { mutableStateOf(false) }
    var isPosterPreviewFallback by remember(videoUriString) { mutableStateOf(false) }
    var hasAttemptedAutoCache by remember(videoUriString) { mutableStateOf(false) }
    var errorMessage by remember(videoUriString) { mutableStateOf<String?>(null) }
    var playbackFailureKind by remember(videoUriString) { mutableStateOf<VideoPlaybackFailureKind?>(null) }
    var playbackAttempt by remember(videoUriString) { mutableIntStateOf(0) }

    val holder = remember(videoUriString) { VideoControllerHolder() }

    LaunchedEffect(effectiveUri, playbackAttempt) {
        val freshRelink = withContext(Dispatchers.IO) {
            VideoRelocationStore.getResolvedUri(context, videoUriString)
        }
        if (!freshRelink.isNullOrBlank() && freshRelink != relinkedUri) {
            relinkedUri = freshRelink
        }
        val uriToCheck = freshRelink?.takeIf { it.isNotBlank() } ?: effectiveUri
        val source = classifyVideoSource(uriToCheck, externalFallbackUrl)
        if (source.kind == VideoSourceKind.DIRECT_STREAM_OR_LOCAL &&
            !(source.directUri.startsWith("http://", ignoreCase = true) ||
                source.directUri.startsWith("https://", ignoreCase = true))
        ) {
            val existsOnDevice = withContext(Dispatchers.IO) {
                isLocalVideoAvailableOnDevice(context, source.directUri)
            }
            isPosterPreviewFallback = !existsOnDevice
            if (!existsOnDevice) {
                errorMessage = null
                playbackFailureKind = null
            }
        } else if (source.kind == VideoSourceKind.UNAVAILABLE && source.externalUrl.isBlank()) {
            isPosterPreviewFallback = true
            errorMessage = null
            playbackFailureKind = null
        } else {
            isPosterPreviewFallback = false
        }
    }

    fun stopPlaybackAndReset() {
        holder.releasePlayerOnly()
        isPlaying = false
        isBuffering = false
        firstFrameRendered = false
    }

    fun startOrResumePlayback(overrideUri: String? = null) {
        if (!isActive) return
        val activeSource = if (!overrideUri.isNullOrBlank()) {
            classifyVideoSource(overrideUri, externalFallbackUrl)
        } else {
            resolved
        }
        if (activeSource.kind == VideoSourceKind.EXTERNAL_PAGE_ONLY) {
            if (!safeOpenExternalUrl(context, activeSource.externalUrl)) {
                playbackFailureKind = VideoPlaybackFailureKind.TRY_AGAIN
                errorMessage = context.getString(R.string.video_external_only_hint)
            }
            return
        }
        if (activeSource.kind == VideoSourceKind.UNAVAILABLE) {
            if (activeSource.externalUrl.isNotBlank()) {
                if (!safeOpenExternalUrl(context, activeSource.externalUrl)) {
                    playbackFailureKind = VideoPlaybackFailureKind.TRY_AGAIN
                    errorMessage = context.getString(R.string.video_external_only_hint)
                }
            } else {
                // Play smoothly as a visual motion preview instead of blocking with a device error
                holder.releasePlayerOnly()
                errorMessage = null
                playbackFailureKind = null
                isPosterPreviewFallback = true
                isBuffering = false
                isPlaying = true
            }
            return
        }
        val isRemoteStream = activeSource.directUri.startsWith("http://", ignoreCase = true) ||
            activeSource.directUri.startsWith("https://", ignoreCase = true)
        if (isRemoteStream && !isNetworkAvailable(context)) {
            playbackFailureKind = VideoPlaybackFailureKind.NO_INTERNET
            errorMessage = context.getString(R.string.shorts_error_no_internet)
            isPlaying = false
            isBuffering = false
            return
        }
        if (isPosterPreviewFallback && overrideUri.isNullOrBlank()) {
            errorMessage = null
            playbackFailureKind = null
            isBuffering = false
            isPlaying = true
            return
        }

        errorMessage = null
        playbackFailureKind = null
        val existing = holder.mediaPlayer
        if (overrideUri == null && existing != null && holder.isPrepared) {
            runCatching {
                val vol = if (isMuted) 0f else 1f
                existing.setVolume(vol, vol)
                existing.start()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    runCatching {
                        existing.playbackParams = existing.playbackParams.setSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
                    }
                }
                isPlaying = true
            }.onFailure {
                holder.releasePlayerOnly()
                errorMessage = context.getString(R.string.video_play_error)
                isPlaying = false
            }
            return
        }

        holder.releasePlayerOnly()
        val gen = holder.generation + 1L
        holder.generation = gen
        isPlaying = true
        isBuffering = true
        firstFrameRendered = false

        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build()
            )
            setOnVideoSizeChangedListener { player, width, height ->
                if (holder.generation == gen && holder.mediaPlayer === player) {
                    holder.videoWidth = width
                    holder.videoHeight = height
                    holder.applyTransform()
                }
            }
            setOnInfoListener { player, what, _ ->
                if (holder.generation != gen || holder.mediaPlayer !== player) return@setOnInfoListener false
                when (what) {
                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> isBuffering = true
                    MediaPlayer.MEDIA_INFO_BUFFERING_END -> isBuffering = false
                    MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> {
                        firstFrameRendered = true
                        isBuffering = false
                    }
                }
                false
            }
            setOnPreparedListener { player ->
                if (holder.generation != gen || holder.mediaPlayer !== player) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                holder.isPrepared = true
                holder.videoWidth = player.videoWidth
                holder.videoHeight = player.videoHeight
                holder.applyTransform()
                player.isLooping = true
                val vol = if (isMuted) 0f else 1f
                runCatching { player.setVolume(vol, vol) }
                val activeSurface = holder.surface
                if (activeSurface != null && activeSurface.isValid) {
                    runCatching { player.setSurface(activeSurface) }
                }
                if (isPlaying && isActive) {
                    runCatching {
                        player.start()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && playbackSpeed != 1f) {
                            runCatching {
                                player.playbackParams = player.playbackParams.setSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
                            }
                        }
                        isBuffering = false
                    }.onFailure {
                        stopPlaybackAndReset()
                        if (isRemoteStream) {
                            errorMessage = context.getString(R.string.video_play_error)
                        } else {
                            isPosterPreviewFallback = true
                            isPlaying = true
                        }
                    }
                } else {
                    isBuffering = false
                }
            }
            setOnErrorListener { player, what, extra ->
                if (holder.generation == gen && holder.mediaPlayer === player) {
                    stopPlaybackAndReset()
                    if (isRemoteStream) {
                        val kind = classifyVideoPlaybackError(
                            isOnline = isNetworkAvailable(context),
                            isRemoteStream = true,
                            mediaPlayerWhat = what,
                            mediaPlayerExtra = extra
                        )
                        playbackFailureKind = kind
                        errorMessage = when (kind) {
                            VideoPlaybackFailureKind.NO_INTERNET ->
                                context.getString(R.string.shorts_error_no_internet)
                            VideoPlaybackFailureKind.SERVER_ERROR ->
                                context.getString(R.string.shorts_error_server)
                            VideoPlaybackFailureKind.TRY_AGAIN ->
                                context.getString(R.string.try_again_action)
                        }
                    } else if (!hasAttemptedAutoCache &&
                        activeSource.directUri.startsWith("content://", ignoreCase = true)
                    ) {
                        hasAttemptedAutoCache = true
                        isBuffering = true
                        coroutineScope.launch {
                            val cached = withContext(Dispatchers.IO) {
                                cachePickedVideoLocally(context, Uri.parse(activeSource.directUri))
                            }
                            if (cached != null) {
                                if (videoUriString.isNotBlank()) {
                                    VideoRelocationStore.saveRelocation(context, videoUriString, cached)
                                }
                                relinkedUri = cached
                                isPosterPreviewFallback = false
                                startOrResumePlayback(overrideUri = cached)
                            } else {
                                isBuffering = false
                                errorMessage = null
                                playbackFailureKind = null
                                isPosterPreviewFallback = true
                                isPlaying = true
                            }
                        }
                    } else {
                        errorMessage = null
                        playbackFailureKind = null
                        isPosterPreviewFallback = true
                        isPlaying = true
                    }
                } else {
                    runCatching { player.release() }
                }
                true
            }
        }
        holder.mediaPlayer = mp

        coroutineScope.launch {
            val sourceError = try {
                withContext(Dispatchers.IO) {
                    configureDataSourceSafely(context, mp, activeSource.directUri)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                context.getString(R.string.video_unavailable_device)
            }

            if (holder.generation != gen || holder.mediaPlayer !== mp) {
                runCatching { mp.reset() }
                runCatching { mp.release() }
                return@launch
            }

            if (sourceError != null) {
                stopPlaybackAndReset()
                if (isRemoteStream) {
                    val kind = classifyVideoPlaybackError(
                        isOnline = isNetworkAvailable(context),
                        isRemoteStream = true,
                        rawMessage = sourceError
                    )
                    playbackFailureKind = kind
                    errorMessage = when (kind) {
                        VideoPlaybackFailureKind.NO_INTERNET ->
                            context.getString(R.string.shorts_error_no_internet)
                        VideoPlaybackFailureKind.SERVER_ERROR ->
                            context.getString(R.string.shorts_error_server)
                        VideoPlaybackFailureKind.TRY_AGAIN ->
                            context.getString(R.string.try_again_action)
                    }
                } else {
                    errorMessage = null
                    playbackFailureKind = null
                    isPosterPreviewFallback = true
                    isPlaying = true
                }
                return@launch
            }

            val currentSurface = holder.surface
            if (currentSurface != null && currentSurface.isValid) {
                runCatching { mp.setSurface(currentSurface) }
            }
            runCatching {
                mp.prepareAsync()
            }.onFailure { err ->
                stopPlaybackAndReset()
                if (isRemoteStream) {
                    val kind = classifyVideoPlaybackError(
                        isOnline = isNetworkAvailable(context),
                        isRemoteStream = true,
                        rawMessage = err.message
                    )
                    playbackFailureKind = kind
                    errorMessage = when (kind) {
                        VideoPlaybackFailureKind.NO_INTERNET ->
                            context.getString(R.string.shorts_error_no_internet)
                        VideoPlaybackFailureKind.SERVER_ERROR ->
                            context.getString(R.string.shorts_error_server)
                        VideoPlaybackFailureKind.TRY_AGAIN ->
                            context.getString(R.string.try_again_action)
                    }
                } else {
                    errorMessage = null
                    playbackFailureKind = null
                    isPosterPreviewFallback = true
                    isPlaying = true
                }
            }
        }
    }

    val relinkVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                isBuffering = true
                val cachedUri = try {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                pickedUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        }
                        cachePickedVideoLocally(context, pickedUri) ?: pickedUri.toString()
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
                if (!cachedUri.isNullOrBlank()) {
                    if (videoUriString.isNotBlank()) {
                        VideoRelocationStore.saveRelocation(context, videoUriString, cachedUri)
                    }
                    relinkedUri = cachedUri
                    isPosterPreviewFallback = false
                    hasAttemptedAutoCache = false
                    errorMessage = null
                    playbackAttempt += 1
                    startOrResumePlayback(overrideUri = cachedUri)
                } else {
                    isBuffering = false
                    Toast.makeText(
                        context,
                        context.getString(R.string.video_pick_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun togglePlayPause() {
        if (isPosterPreviewFallback) {
            isPlaying = !isPlaying
            return
        }
        val current = holder.mediaPlayer
        if (isPlaying && current != null) {
            runCatching {
                if (current.isPlaying) {
                    current.pause()
                }
            }
            isPlaying = false
            isBuffering = false
        } else {
            playbackAttempt += 1
            startOrResumePlayback()
        }
    }

    LaunchedEffect(isActive) {
        if (!isActive) {
            stopPlaybackAndReset()
        }
    }

    LaunchedEffect(playbackSpeed, isPlaying) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && isPlaying && holder.isPrepared) {
            holder.mediaPlayer?.let { player ->
                runCatching {
                    player.playbackParams = player.playbackParams.setSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, videoUriString) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                val mp = holder.mediaPlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying) {
                            mp.pause()
                        }
                    }
                }
                isPlaying = false
                isBuffering = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            holder.releaseAll()
        }
    }

    val previewTransition = rememberInfiniteTransition(label = "posterPreviewMotion")
    val previewZoomScale by previewTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "posterPreviewZoom"
    )

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable { togglePlayPause() },
        contentAlignment = Alignment.Center
    ) {
        if (resolved.kind == VideoSourceKind.DIRECT_STREAM_OR_LOCAL && isActive && !isPosterPreviewFallback) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        holder.textureView = this
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                holder.surfaceTexture = surfaceTexture
                                holder.surface?.let { old -> runCatching { old.release() } }
                                val newSurface = Surface(surfaceTexture)
                                holder.surface = newSurface
                                runCatching { holder.mediaPlayer?.setSurface(newSurface) }
                                holder.applyTransform()
                            }

                            override fun onSurfaceTextureSizeChanged(
                                surfaceTexture: SurfaceTexture,
                                width: Int,
                                height: Int
                            ) {
                                holder.applyTransform()
                            }

                            override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                runCatching { holder.mediaPlayer?.setSurface(null) }
                                holder.surface?.let { old -> runCatching { old.release() } }
                                holder.surface = null
                                holder.surfaceTexture = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                                if (isPlaying && !firstFrameRendered) {
                                    firstFrameRendered = true
                                    isBuffering = false
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!firstFrameRendered || !isPlaying || isPosterPreviewFallback || errorMessage != null) {
            PixgramMediaImage(
                imageKey = posterImageKey,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = posterColorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isPosterPreviewFallback && isPlaying) {
                            Modifier.graphicsLayer {
                                scaleX = previewZoomScale
                                scaleY = previewZoomScale
                            }
                        } else {
                            Modifier
                        }
                    )
            )
        }

        val currentError = errorMessage
        if (currentError != null) {
            val externalActionUrl = resolved.externalUrl.ifBlank {
                if (resolved.directUri.startsWith("http://", ignoreCase = true) ||
                    resolved.directUri.startsWith("https://", ignoreCase = true)
                ) {
                    resolved.directUri
                } else {
                    ""
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = stringResource(R.string.shorts_error_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = currentError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                errorMessage = null
                                playbackFailureKind = null
                                playbackAttempt += 1
                                val refreshedRelink = VideoRelocationStore.getResolvedUri(context, videoUriString)
                                if (!refreshedRelink.isNullOrBlank()) {
                                    relinkedUri = refreshedRelink
                                    startOrResumePlayback(overrideUri = refreshedRelink)
                                } else {
                                    startOrResumePlayback()
                                }
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("video_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.shorts_retry_uppercase))
                        }

                        if (externalActionUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    if (!safeOpenExternalUrl(context, externalActionUrl)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.no_app_to_open_link),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_open_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.open_external_video_action))
                            }
                        }
                    }
                }
            }
        } else {
            if (isPosterPreviewFallback) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .testTag("video_preview_badge")
                ) {
                    Text(
                        text = stringResource(R.string.video_preview_badge),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (isBuffering && isPlaying) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { togglePlayPause() }
                            .testTag("video_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) {
                                    stringResource(R.string.cd_pause_video)
                                } else {
                                    stringResource(R.string.cd_play_video)
                                },
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    if (isPosterPreviewFallback && !isPlaying) {
                        if (resolved.externalUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    if (!safeOpenExternalUrl(context, resolved.externalUrl)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.no_app_to_open_link),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.56f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_open_external_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.open_external_video_action))
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        relinkVideoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.Black.copy(alpha = 0.56f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("video_relink_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VideoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.choose_video_action))
                            }
                        }
                    }
                }
            }

            if (!isPosterPreviewFallback && (isPlaying || firstFrameRendered)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    IconButton(
                        onClick = {
                            val nextMuted = !isMuted
                            isMuted = nextMuted
                            val vol = if (nextMuted) 0f else 1f
                            runCatching { holder.mediaPlayer?.setVolume(vol, vol) }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("video_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (isMuted) {
                                stringResource(R.string.cd_unmute_video)
                            } else {
                                stringResource(R.string.cd_mute_video)
                            },
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun openContentInputStream(context: Context, uri: Uri): InputStream? {
    val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
    if (scheme == "file" || scheme.isBlank()) {
        resolveCandidateLocalVideoFile(context, uri.toString())?.let { localFile ->
            runCatching { FileInputStream(localFile) }.getOrNull()?.let { return it }
        }
    }
    runCatching { context.contentResolver.openInputStream(uri) }.getOrNull()?.let { return it }
    runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }
        .getOrNull()
        ?.let { return it }
    return runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.let { pfd ->
            ParcelFileDescriptor.AutoCloseInputStream(pfd)
        }
    }.getOrNull()
}

private fun cachePickedVideoLocally(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "pixgram_videos").apply { mkdirs() }
        val existingFile = resolveCandidateLocalVideoFile(context, uri.toString())
        if (existingFile != null && existingFile.parentFile?.absolutePath == dir.absolutePath) {
            val existingUri = Uri.fromFile(existingFile).toString()
            VideoRelocationStore.saveRelocation(context, uri.toString(), existingUri)
            return@runCatching existingUri
        }
        val destFile = File(dir, "vid_${UUID.randomUUID()}.mp4")
        var totalBytes = 0L
        var copiedOk = false
        try {
            openContentInputStream(context, uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_CACHED_VIDEO_BYTES) {
                            return@use
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                    if (totalBytes in 1L..MAX_CACHED_VIDEO_BYTES) {
                        copiedOk = true
                    }
                }
            }
        } finally {
            if (!copiedOk && destFile.exists()) {
                runCatching { destFile.delete() }
            }
        }
        if (copiedOk && destFile.exists() && destFile.length() > 0L) {
            runCatching { destFile.setLastModified(System.currentTimeMillis()) }
            pruneVideoCache(dir, excludeFile = destFile)
            val cachedUri = Uri.fromFile(destFile).toString()
            VideoRelocationStore.saveRelocation(context, uri.toString(), cachedUri)
            cachedUri
        } else {
            null
        }
    }.getOrNull()
}

private fun pruneVideoCache(dir: File, excludeFile: File? = null) {
    val files = dir.listFiles()
        ?.filter { excludeFile == null || it.absolutePath != excludeFile.absolutePath }
        ?.sortedBy { it.lastModified() }
        ?.toMutableList() ?: return
    var totalBytes = files.sumOf { it.length() } + (excludeFile?.length() ?: 0L)
    while (files.isNotEmpty() && (files.size >= MAX_VIDEO_CACHE_FILES || totalBytes >= MAX_VIDEO_CACHE_TOTAL_BYTES)) {
        val oldest = files.removeAt(0)
        totalBytes -= oldest.length()
        runCatching { oldest.delete() }
    }
}

private fun queryOpenableDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx).orEmpty() else ""
            } else {
                ""
            }
        }.orEmpty()
    }.getOrDefault("")
}

private fun looksLikeVideoUri(context: Context, uri: Uri, mimeType: String): Boolean {
    if (mimeType.startsWith("video/", ignoreCase = true)) return true
    if (mimeType.startsWith("image/", ignoreCase = true)) return false
    val videoExts = listOf(".mp4", ".mov", ".m4v", ".webm", ".3gp", ".mkv", ".avi")
    val lowerUri = uri.toString().lowercase(Locale.US)
    if (lowerUri.contains("/video/") || videoExts.any { lowerUri.contains(it) }) return true
    val displayName = queryOpenableDisplayName(context, uri).lowercase(Locale.US)
    if (videoExts.any { displayName.endsWith(it) }) return true
    return runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrDefault(false)
}

fun processPickedVisualMedia(
    context: Context,
    uri: Uri,
    maxSide: Int = 720,
    quality: Int = 76
): PickedVisualMediaResult? {
    return runCatching {
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val isVideo = looksLikeVideoUri(context, uri, mimeType)
        if (!isVideo) {
            val encoded = encodePickedPhotoForFirestore(
                context = context,
                uri = uri,
                maxSide = maxSide,
                quality = quality
            ) ?: return@runCatching null
            return@runCatching PickedVisualMediaResult(
                thumbnailKey = encoded,
                isVideo = false
            )
        }

        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val cachedVideoUri = cachePickedVideoLocally(context, uri)
        val playableVideoUri = (cachedVideoUri ?: uri.toString()).take(1500)

        var durationLabel = ""
        val thumbnail = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                val setFromUri = runCatching {
                    retriever.setDataSource(context, uri)
                    true
                }.getOrDefault(false)
                if (!setFromUri && cachedVideoUri != null) {
                    val cachedPath = Uri.parse(cachedVideoUri).path
                    if (!cachedPath.isNullOrBlank()) {
                        retriever.setDataSource(cachedPath)
                    }
                }
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                if (durationMs > 0L) {
                    val totalSeconds = durationMs / 1000L
                    val mins = totalSeconds / 60L
                    val secs = totalSeconds % 60L
                    durationLabel = String.format(Locale.US, "%d:%02d", mins, secs)
                }
                val frame = retriever.getFrameAtTime(0L)
                if (frame != null) {
                    try {
                        compressBitmapToDataUri(frame, maxSide = maxSide, quality = quality)
                    } finally {
                        if (!frame.isRecycled) frame.recycle()
                    }
                } else {
                    null
                }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull() ?: StarterShowcase.ASSET_NEON

        PickedVisualMediaResult(
            thumbnailKey = thumbnail,
            isVideo = true,
            videoUriString = playableVideoUri,
            durationLabel = durationLabel
        )
    }.getOrNull()
}

fun processPickedMultipleVisualMedia(
    context: Context,
    uris: List<Uri>,
    maxItems: Int = 100,
    onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> }
): List<PickedVisualMediaResult> {
    val capped = uris.take(maxItems.coerceIn(1, 100))
    val targetSide = when {
        capped.size > 20 -> 420
        capped.size > 1 -> 560
        else -> 720
    }
    val targetQuality = when {
        capped.size > 20 -> 58
        capped.size > 1 -> 66
        else -> 76
    }
    val results = ArrayList<PickedVisualMediaResult>(capped.size)
    capped.forEachIndexed { index, uri ->
        runCatching {
            processPickedVisualMedia(
                context = context,
                uri = uri,
                maxSide = targetSide,
                quality = targetQuality
            )
        }.getOrNull()?.let { results.add(it) }
        onProgress(index + 1, capped.size)
    }
    return results
}

fun encodePickedPhotoForFirestore(
    context: Context,
    uri: Uri,
    maxSide: Int = 720,
    quality: Int = 76,
    maxDataUriChars: Int = 280_000
): String? {
    return runCatching {
        val original = decodeOrientedBitmap(context, uri, maxSide) ?: return null
        try {
            compressBitmapToDataUri(
                original = original,
                maxSide = maxSide,
                quality = quality,
                maxDataUriChars = maxDataUriChars
            )
        } finally {
            if (!original.isRecycled) original.recycle()
        }
    }.getOrNull()
}

private fun decodeOrientedBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val decoded = runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                if (w > 0 && h > 0 && (w > maxSide || h > maxSide)) {
                    val scale = minOf(maxSide.toFloat() / w, maxSide.toFloat() / h, 1f)
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
        }.getOrNull()
        if (decoded != null) return decoded
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxSide)
    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null

    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { exifStream ->
            ExifInterface(exifStream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                postRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                postRotate(270f)
                postScale(-1f, 1f)
            }
        }
    }
    if (matrix.isIdentity) return rawBitmap
    val rotated = runCatching {
        Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
    }.getOrNull()
    return if (rotated != null && rotated !== rawBitmap) {
        if (!rawBitmap.isRecycled) rawBitmap.recycle()
        rotated
    } else {
        rawBitmap
    }
}

fun encodeAvatarPhotoForFirestore(context: Context, uri: Uri): String? {
    return encodePickedPhotoForFirestore(
        context = context,
        uri = uri,
        maxSide = 320,
        quality = 74,
        maxDataUriChars = 180_000
    )
}

fun encodeBannerPhotoForFirestore(context: Context, uri: Uri): String? {
    return encodePickedPhotoForFirestore(
        context = context,
        uri = uri,
        maxSide = 720,
        quality = 74,
        maxDataUriChars = 180_000
    )
}

fun saveMessagesBackgroundToAppFiles(
    context: Context,
    ownerId: String,
    uri: Uri
): String? {
    return runCatching {
        val decoded = decodeOrientedBitmap(context, uri, maxSide = 1080) ?: return null
        try {
            val dir = File(context.filesDir, "messages_backgrounds").apply {
                if (!exists()) mkdirs()
            }
            val safeOwner = ownerId.trim()
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .ifEmpty { "guest" }
                .take(48)
            dir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("bg_${safeOwner}_")) {
                    runCatching { existing.delete() }
                }
            }
            val destFile = File(dir, "bg_${safeOwner}_${UUID.randomUUID().toString().take(8)}.jpg")
            FileOutputStream(destFile).use { out ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 84, out)
                out.flush()
            }
            "file://${destFile.absolutePath}"
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
    }.getOrNull()
}

private fun calculateInSampleSize(width: Int, height: Int, maxSide: Int): Int {
    if (width <= 0 || height <= 0) return 1
    var inSampleSize = 1
    while ((width / inSampleSize) > maxSide * 2 || (height / inSampleSize) > maxSide * 2) {
        inSampleSize *= 2
    }
    return inSampleSize.coerceAtLeast(1)
}

private fun compressBitmapToDataUri(
    original: Bitmap,
    maxSide: Int,
    quality: Int,
    maxDataUriChars: Int = 280_000
): String {
    var currentMaxSide = maxSide
    var currentQuality = quality.coerceIn(25, 95)
    var bestResult = ""

    for (attempt in 0 until 8) {
        val scale = minOf(
            currentMaxSide.toFloat() / original.width,
            currentMaxSide.toFloat() / original.height,
            1f
        )
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = if (targetW != original.width || targetH != original.height) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }
        val candidate = try {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, currentQuality, out)
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        } finally {
            if (resized !== original && !resized.isRecycled) {
                resized.recycle()
            }
        }
        bestResult = candidate
        if (candidate.length <= maxDataUriChars) {
            return candidate
        }
        currentQuality = (currentQuality - 10).coerceAtLeast(25)
        if (attempt >= 1) {
            currentMaxSide = (currentMaxSide * 0.72f).toInt().coerceAtLeast(120)
        }
    }
    return bestResult
}
