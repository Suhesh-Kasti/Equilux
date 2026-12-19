package com.equilux.app.profile

import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberProfilePhotoBitmap(): ImageBitmap? {
    val context = LocalContext.current
    var path by remember { mutableStateOf(ProfilePhotoStore.photoPath(context)) }
    DisposableEffect(context) {
        val prefs = context.getSharedPreferences(ProfilePhotoStore.PREFS, android.content.Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            path = ProfilePhotoStore.photoPath(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return remember(path) {
        path?.let { filePath ->
            runCatching { BitmapFactory.decodeFile(filePath)?.asImageBitmap() }.getOrNull()
        }
    }
}
