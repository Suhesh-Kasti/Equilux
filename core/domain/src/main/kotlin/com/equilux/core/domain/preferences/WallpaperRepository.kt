package com.equilux.core.domain.preferences

data class OnlineWallpaper(
    val id: String,
    val thumbUrl: String,
    val imageUrl: String,
    val pageUrl: String,
    val resolution: String,
    val author: String,
)

enum class WallpaperError {
    IMPORT_FAILED,
    SEARCH_FAILED,
    DOWNLOAD_FAILED,
    INVALID_IMAGE,
    FILE_TOO_LARGE,
    LINK_FAILED,
}

class WallpaperException(
    val error: WallpaperError,
) : Exception(error.name)

interface WallpaperRepository {
    suspend fun importLocal(uriString: String): Result<String>

    suspend fun searchWallhaven(query: String): Result<List<OnlineWallpaper>>

    suspend fun resolveWallhavenLink(link: String): Result<OnlineWallpaper>

    suspend fun downloadWallhaven(wallpaper: OnlineWallpaper): Result<String>

    suspend fun loadThumbnail(url: String): Result<ByteArray>

    suspend fun clearCache()
}
