package com.equilux.core.data.wallpaper

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.equilux.core.domain.preferences.OnlineWallpaper
import com.equilux.core.domain.preferences.WallpaperError
import com.equilux.core.domain.preferences.WallpaperException
import com.equilux.core.domain.preferences.WallpaperRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class LocalWallpaperRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : WallpaperRepository {
    private val thumbCache = ConcurrentHashMap<String, ByteArray>()

    override suspend fun importLocal(uriString: String): Result<String> =
        withContext(ioDispatcher) {
            runCatching {
                val uri = Uri.parse(uriString)
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val ext = extensionFor(mime)
                val dir = wallpaperDir()
                val temp = File(dir, "import_${System.currentTimeMillis()}.tmp")
                try {
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: throw WallpaperException(WallpaperError.IMPORT_FAILED)
                    stream.use { copyLimited(it, temp, MAX_IMAGE_BYTES) }
                    if (!isValidImage(temp)) throw WallpaperException(WallpaperError.INVALID_IMAGE)
                    val dest = File(dir, "local_${System.currentTimeMillis()}.$ext")
                    if (!temp.renameTo(dest)) throw WallpaperException(WallpaperError.IMPORT_FAILED)
                    pruneExcept(dest)
                    dest.absolutePath
                } catch (error: WallpaperException) {
                    temp.delete()
                    throw error
                } catch (_: Exception) {
                    temp.delete()
                    throw WallpaperException(WallpaperError.IMPORT_FAILED)
                }
            }
        }

    override suspend fun searchWallhaven(query: String): Result<List<OnlineWallpaper>> =
        withContext(ioDispatcher) {
            runCatching {
                val text = URLEncoder.encode(query.trim().ifBlank { DEFAULT_QUERY }, "UTF-8").replace("+", "%20")
                val url = URL(
                    "https://wallhaven.cc/api/v1/search?q=$text&categories=general&purity=100&sorting=relevance&page=1",
                )
                val body = fetchText(url)
                WallhavenJson.parseSearch(body).take(MAX_RESULTS)
            }.recoverCatching { error ->
                if (error is WallpaperException) throw error
                throw WallpaperException(WallpaperError.SEARCH_FAILED)
            }
        }

    override suspend fun resolveWallhavenLink(link: String): Result<OnlineWallpaper> =
        withContext(ioDispatcher) {
            runCatching {
                when (val target = parseWallhavenLink(link.trim())) {
                    is LinkTarget.ById -> fetchWallpaper(target.id)
                    is LinkTarget.Direct -> target.wallpaper
                    null -> throw WallpaperException(WallpaperError.LINK_FAILED)
                }
            }
        }

    private fun fetchWallpaper(id: String): OnlineWallpaper {
        val body = fetchText(URL("https://wallhaven.cc/api/v1/w/$id"))
        return WallhavenJson.parseWallpaper(body) ?: throw WallpaperException(WallpaperError.LINK_FAILED)
    }

    private fun parseWallhavenLink(link: String): LinkTarget? {
        val uri = Uri.parse(link)
        if (uri.scheme != "https") return null
        val host = uri.host.orEmpty().lowercase()
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        return when (host) {
            "whvn.cc", "www.whvn.cc" -> byId(segments.firstOrNull())
            "wallhaven.cc", "www.wallhaven.cc" -> byId(wallhavenIdFrom(segments))
            "w.wallhaven.cc" -> directWallpaper(uri, link)
            else -> null
        }
    }

    private fun byId(id: String?): LinkTarget? = id?.takeIf(::isWallhavenId)?.let { LinkTarget.ById(it) }

    private fun wallhavenIdFrom(segments: List<String>): String? {
        if (segments.firstOrNull() == "w") return segments.getOrNull(1)
        val isApi = segments.getOrNull(0) == "api" && segments.getOrNull(1) == "v1" && segments.getOrNull(2) == "w"
        return if (isApi) segments.getOrNull(3) else null
    }

    private fun directWallpaper(
        uri: Uri,
        link: String,
    ): LinkTarget? {
        if (!uri.path.orEmpty().startsWith("/full/")) return null
        val file = uri.lastPathSegment.orEmpty()
        val id = file
            .substringAfterLast("wallhaven-")
            .substringBefore('.')
            .ifBlank { "direct-${link.hashCode().toUInt()}" }
        return LinkTarget.Direct(
            OnlineWallpaper(
                id = id,
                thumbUrl = link,
                imageUrl = link,
                pageUrl = link,
                resolution = "",
                author = "",
            ),
        )
    }

    private fun isWallhavenId(value: String): Boolean = Regex("[A-Za-z0-9]{4,16}").matches(value)

    override suspend fun downloadWallhaven(wallpaper: OnlineWallpaper): Result<String> =
        withContext(ioDispatcher) {
            runCatching {
                requireWallhavenHttps(wallpaper.imageUrl)
                val safeId = wallpaper.id.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "wallpaper" }
                val dir = wallpaperDir()
                val temp = File(dir, "online_$safeId.tmp")
                try {
                    val connection = openConnection(URL(wallpaper.imageUrl))
                    try {
                        if (connection.responseCode !in 200..299) {
                            throw WallpaperException(WallpaperError.DOWNLOAD_FAILED)
                        }
                        val contentType = connection.contentType.orEmpty()
                        if (contentType.isNotEmpty() && !contentType.startsWith("image/")) {
                            throw WallpaperException(WallpaperError.INVALID_IMAGE)
                        }
                        connection.inputStream.use { copyLimited(it, temp, MAX_IMAGE_BYTES) }
                    } finally {
                        connection.disconnect()
                    }
                    if (!isValidImage(temp)) throw WallpaperException(WallpaperError.INVALID_IMAGE)
                    val dest = File(dir, "online_$safeId.jpg")
                    if (!temp.renameTo(dest)) throw WallpaperException(WallpaperError.DOWNLOAD_FAILED)
                    pruneExcept(dest)
                    dest.absolutePath
                } catch (error: WallpaperException) {
                    temp.delete()
                    throw error
                } catch (_: Exception) {
                    temp.delete()
                    throw WallpaperException(WallpaperError.DOWNLOAD_FAILED)
                }
            }
        }

    override suspend fun loadThumbnail(url: String): Result<ByteArray> =
        withContext(ioDispatcher) {
            runCatching {
                thumbCache[url]?.let { return@runCatching it }
                requireWallhavenHttps(url)
                val connection = openConnection(URL(url))
                val bytes = try {
                    if (connection.responseCode !in 200..299) {
                        throw WallpaperException(WallpaperError.DOWNLOAD_FAILED)
                    }
                    connection.inputStream.use { readLimited(it, MAX_THUMB_BYTES) }
                } finally {
                    connection.disconnect()
                }
                thumbCache[url] = bytes
                bytes
            }
        }

    override suspend fun clearCache() {
        withContext(ioDispatcher) {
            thumbCache.clear()
            wallpaperDir().listFiles()?.forEach { file -> if (file.isFile) file.delete() }
        }
    }

    private fun fetchText(url: URL): String {
        val connection = openConnection(url)
        val body = try {
            if (connection.responseCode !in 200..299) {
                null
            } else {
                connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
        return body ?: throw WallpaperException(WallpaperError.SEARCH_FAILED)
    }

    private fun openConnection(url: URL): HttpURLConnection =
        (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("Accept", "*/*")
            setRequestProperty("User-Agent", "Equilux/0.1")
        }

    private fun requireWallhavenHttps(value: String) {
        val uri = Uri.parse(value)
        val host = uri.host.orEmpty()
        val allowed = uri.scheme == "https" && (host == "wallhaven.cc" || host.endsWith(".wallhaven.cc"))
        if (!allowed) throw WallpaperException(WallpaperError.DOWNLOAD_FAILED)
    }

    private fun copyLimited(
        input: InputStream,
        dest: File,
        limit: Long,
    ) {
        var total = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        dest.outputStream().use { output ->
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > limit) throw WallpaperException(WallpaperError.FILE_TOO_LARGE)
                output.write(buffer, 0, read)
            }
        }
    }

    private fun readLimited(
        input: InputStream,
        limit: Long,
    ): ByteArray {
        var total = 0
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        val output = java.io.ByteArrayOutputStream()
        input.use { stream ->
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > limit) throw WallpaperException(WallpaperError.FILE_TOO_LARGE)
                output.write(buffer, 0, read)
            }
        }
        return output.toByteArray()
    }

    private fun isValidImage(file: File): Boolean {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth > 0 && options.outHeight > 0
    }

    private fun wallpaperDir(): File = File(context.filesDir, "wallpapers").apply { mkdirs() }

    private fun pruneExcept(keep: File) {
        wallpaperDir().listFiles()?.forEach { file ->
            if (file.isFile && file.name != keep.name) file.delete()
        }
    }

    private fun extensionFor(mime: String): String =
        when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }

    private companion object {
        const val DEFAULT_QUERY = "abstract"
        const val MAX_RESULTS = 18
        const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L
        const val MAX_THUMB_BYTES = 2L * 1024L * 1024L
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
    }
}

private sealed interface LinkTarget {
    data class ById(
        val id: String,
    ) : LinkTarget

    data class Direct(
        val wallpaper: OnlineWallpaper,
    ) : LinkTarget
}
