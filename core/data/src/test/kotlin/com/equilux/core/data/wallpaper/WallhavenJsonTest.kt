package com.equilux.core.data.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Test

class WallhavenJsonTest {
    @Test
    fun parsesSearchResultsAndIgnoresUnknownFields() {
        val body =
            """
            {
              "data": [
                {
                  "id": "abc123",
                  "url": "https://wallhaven.cc/w/abc123",
                  "path": "https://w.wallhaven.cc/full/ab/wallhaven-abc123.jpg",
                  "resolution": "1440x2560",
                  "thumbs": {
                    "large": "https://th.wallhaven.cc/lg/ab/abc123.jpg",
                    "original": "https://th.wallhaven.cc/orig/ab/abc123.jpg",
                    "small": "https://th.wallhaven.cc/small/ab/abc123.jpg"
                  },
                  "uploader": { "username": "nightowl", "group": "user" },
                  "extra": 42
                },
                {
                  "id": "",
                  "path": "https://w.wallhaven.cc/full/xx/missing-id.jpg"
                }
              ],
              "meta": { "current_page": 1 }
            }
            """.trimIndent()
        val results = WallhavenJson.parseSearch(body)
        assertEquals(1, results.size)
        assertEquals("abc123", results[0].id)
        assertEquals("https://th.wallhaven.cc/lg/ab/abc123.jpg", results[0].thumbUrl)
        assertEquals("https://w.wallhaven.cc/full/ab/wallhaven-abc123.jpg", results[0].imageUrl)
        assertEquals("https://wallhaven.cc/w/abc123", results[0].pageUrl)
        assertEquals("1440x2560", results[0].resolution)
        assertEquals("nightowl", results[0].author)
    }

    @Test
    fun parsesSingleWallpaperResponse() {
        val body =
            """
            {"data":{"id":"q2pww7","url":"https://wallhaven.cc/w/q2pww7","path":"https://w.wallhaven.cc/full/q2/wallhaven-q2pww7.png","resolution":"1920x1080","thumbs":{"large":"https://th.wallhaven.cc/lg/q2/q2pww7.jpg"},"uploader":{"username":"mapper"}}}
            """.trimIndent()
        val result = WallhavenJson.parseWallpaper(body)
        assertEquals("q2pww7", result?.id)
        assertEquals("https://w.wallhaven.cc/full/q2/wallhaven-q2pww7.png", result?.imageUrl)
        assertEquals("mapper", result?.author)
    }
}
