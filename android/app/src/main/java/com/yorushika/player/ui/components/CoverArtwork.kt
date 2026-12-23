package com.yorushika.player.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.yorushika.player.ui.theme.coverDrawableForKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Lightweight two-tier (in-memory LRU + app cacheDir disk) image loader supporting both
 * remote HTTP(S) official cover URLs and local content:// / file:// gallery image URIs.
 */
object RemoteCoverCache {
    // Bound simultaneous full-size decodes when many covers enter the viewport.
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    internal val dispatcher = Dispatchers.IO.limitedParallelism(3)

    private val memoryCache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun peekMemory(key: String): Bitmap? = memoryCache.get(key)

    private fun thumbFile(context: Context, url: String, maxSizePx: Int): File {
        val dir = File(context.cacheDir, "thumbs").apply { mkdirs() }
        return File(dir, "${hashKey(url)}_${maxSizePx}.thumb.jpg")
    }

    private fun saveThumb(file: File, bitmap: Bitmap) {
        runCatching {
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
        }
    }

    fun loadSync(context: Context, rawUrl: String, maxSizePx: Int = 512): Bitmap? {
        val url = rawUrl.trim()
        if (url.isEmpty()) return null
        val cacheKey = "$url#$maxSizePx"
        memoryCache.get(cacheKey)?.let { return it }

        // 1. 优先命中磁盘缩略图缓存（本地 content:// / file:// 和远程 http(s) 全部秒开，几 KB 免解码原图）
        val thumb = thumbFile(context, url, maxSizePx)
        if (thumb.exists() && thumb.length() > 0L) {
            runCatching { BitmapFactory.decodeFile(thumb.absolutePath) }.getOrNull()?.let { bmp ->
                memoryCache.put(cacheKey, bmp)
                return bmp
            }
        }

        // 2. 本地 Android SAF content:// 或 file:// 图片：采样解码并写入持久化缩略图缓存
        if (url.startsWith("content://") || url.startsWith("file://") || url.startsWith("/")) {
            val bytes = runCatching {
                when {
                    url.startsWith("content://") -> context.contentResolver.openInputStream(Uri.parse(url))?.use { it.readBytes() }
                    url.startsWith("file://") -> File(Uri.parse(url).path.orEmpty()).takeIf { it.exists() }?.readBytes()
                    else -> File(url).takeIf { it.exists() }?.readBytes()
                }
            }.getOrNull() ?: return null
            val bitmap = decodeSampled(bytes, maxSizePx) ?: return null
            memoryCache.put(cacheKey, bitmap)
            saveThumb(thumb, bitmap)
            return bitmap
        }

        if (!url.startsWith("http://") && !url.startsWith("https://")) return null

        // 3. 兼容旧版原始封面磁盘缓存
        val cacheDir = File(context.cacheDir, "covers").apply { mkdirs() }
        val file = File(cacheDir, hashKey(url) + ".img")
        if (file.exists() && file.length() > 0L) {
            decodeSampled(file.readBytes(), maxSizePx)?.let { bmp ->
                memoryCache.put(cacheKey, bmp)
                saveThumb(thumb, bmp)
                return bmp
            }
        }

        val bytes = runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { it.readBytes() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return null

        val bitmap = decodeSampled(bytes, maxSizePx) ?: return null
        runCatching { file.writeBytes(bytes) }
        saveThumb(thumb, bitmap)
        memoryCache.put(cacheKey, bitmap)
        return bitmap
    }

    private fun decodeSampled(bytes: ByteArray, maxSizePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSizePx || bounds.outHeight / sample > maxSizePx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun hashKey(value: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}

/**
 * Renders a sharp cover/gallery artwork: prefers [coverUrl] (http/https/content/file URI with
 * LRU + disk cache) and falls back seamlessly to bundled [fallbackCoverKey].
 */
@Composable
fun SquareCoverArtwork(
    coverUrl: String?,
    fallbackCoverKey: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    maxSizePx: Int = 512,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val cleanUrl = coverUrl?.trim().orEmpty()
    val hasDynamicSource = cleanUrl.startsWith("http://") ||
        cleanUrl.startsWith("https://") ||
        cleanUrl.startsWith("content://") ||
        cleanUrl.startsWith("file://") ||
        cleanUrl.startsWith("/")
    val cacheKey = "$cleanUrl#$maxSizePx"
    val context = LocalContext.current
    var bitmap by remember(cacheKey) {
        mutableStateOf(if (hasDynamicSource) RemoteCoverCache.peekMemory(cacheKey) else null)
    }

    var loadFinished by remember(cacheKey) {
        mutableStateOf(!hasDynamicSource || bitmap != null)
    }

    if (hasDynamicSource && bitmap == null) {
        LaunchedEffect(cacheKey) {
            val loaded = withContext(RemoteCoverCache.dispatcher) {
                RemoteCoverCache.loadSync(context, cleanUrl, maxSizePx)
            }
            if (loaded != null) {
                bitmap = loaded
            }
            loadFinished = true
        }
    }

    val loadedBitmap = bitmap
    if (loadedBitmap != null) {
        Image(
            bitmap = loadedBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else if (hasDynamicSource && !loadFinished) {
        // 图片正在从缩略图缓存或网络加载时，显示柔和主题色占位块，不再闪一下默认 LOGO
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)))
    } else {
        Image(
            painter = painterResource(coverDrawableForKey(fallbackCoverKey)),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}
