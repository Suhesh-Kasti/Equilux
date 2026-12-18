package com.equilux.core.data.wallpaper

import com.equilux.core.domain.preferences.OnlineWallpaper
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object WallhavenJson {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseSearch(body: String): List<OnlineWallpaper> {
        val response = json.decodeFromString<WallhavenResponse>(body)
        return response.data.mapNotNull { it.toOnlineWallpaper() }
    }

    fun parseWallpaper(body: String): OnlineWallpaper? {
        val response = json.decodeFromString<WallhavenSingleResponse>(body)
        return response.data?.toOnlineWallpaper()
    }
}

private fun WallhavenItem.toOnlineWallpaper(): OnlineWallpaper? =
    if (id.isBlank() || path.isBlank()) {
        null
    } else {
        OnlineWallpaper(
            id = id,
            thumbUrl = thumbs.large.ifBlank { thumbs.original.ifBlank { path } },
            imageUrl = path,
            pageUrl = url,
            resolution = resolution,
            author = uploader.username,
        )
    }

@Serializable
private data class WallhavenSingleResponse(
    val data: WallhavenItem? = null,
)

@Serializable
private data class WallhavenResponse(
    val data: List<WallhavenItem> = emptyList(),
)

@Serializable
private data class WallhavenItem(
    val id: String = "",
    val url: String = "",
    val path: String = "",
    val resolution: String = "",
    val thumbs: WallhavenThumbs = WallhavenThumbs(),
    val uploader: WallhavenUploader = WallhavenUploader(),
)

@Serializable
private data class WallhavenThumbs(
    val large: String = "",
    val original: String = "",
    val small: String = "",
)

@Serializable
private data class WallhavenUploader(
    val username: String = "",
)
