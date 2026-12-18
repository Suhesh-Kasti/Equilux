package com.equilux.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.core.domain.preferences.OnlineWallpaper
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.preferences.WallpaperError
import com.equilux.core.domain.preferences.WallpaperException
import com.equilux.core.domain.preferences.WallpaperKind
import com.equilux.core.domain.preferences.WallpaperRepository
import com.equilux.core.domain.preferences.WallpaperSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WallpaperUiState(
    val query: String = "",
    val results: List<OnlineWallpaper> = emptyList(),
    val searching: Boolean = false,
    val downloadingId: String? = null,
    val importing: Boolean = false,
    val hasSearched: Boolean = false,
    val error: WallpaperError? = null,
)

@HiltViewModel
class WallpaperViewModel
    @Inject
    constructor(
        private val wallpaperRepository: WallpaperRepository,
        private val themeSettingsRepository: ThemeSettingsRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(WallpaperUiState())
        val state: StateFlow<WallpaperUiState> = _state.asStateFlow()

        fun onQueryChange(value: String) {
            _state.update { it.copy(query = value) }
        }

        fun submitWallhaven() {
            val query = _state.value.query.trim()
            if (looksLikeLink(query)) {
                applyLink(query)
            } else {
                search()
            }
        }

        private fun looksLikeLink(value: String): Boolean =
            value.startsWith("http://", ignoreCase = true) ||
                value.startsWith("https://", ignoreCase = true) ||
                value.contains("wallhaven.cc", ignoreCase = true) ||
                value.contains("whvn.cc", ignoreCase = true)

        private fun applyLink(link: String) {
            viewModelScope.launch {
                _state.update { it.copy(downloadingId = LINK_ID, error = null) }
                val resolved = wallpaperRepository.resolveWallhavenLink(link).getOrElse { error ->
                    _state.update {
                        it.copy(
                            downloadingId = null,
                            error = error.toWallpaperError(WallpaperError.LINK_FAILED),
                        )
                    }
                    return@launch
                }
                wallpaperRepository.downloadWallhaven(resolved).fold(
                    onSuccess = { path ->
                        updateWallpaper(
                            WallpaperSettings(
                                kind = WallpaperKind.ONLINE,
                                localPath = path,
                                sourceUrl = resolved.pageUrl.ifBlank { link },
                                title = resolved.resolution.ifBlank { resolved.id },
                                author = resolved.author,
                            ),
                        )
                        _state.update {
                            it.copy(
                                downloadingId = null,
                                query = "",
                                results = emptyList(),
                                hasSearched = false,
                            )
                        }
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(
                                downloadingId = null,
                                error = error.toWallpaperError(WallpaperError.DOWNLOAD_FAILED),
                            )
                        }
                    },
                )
            }
        }

        fun search() {
            val query = _state.value.query.ifBlank { "abstract" }
            viewModelScope.launch {
                _state.update { it.copy(searching = true, hasSearched = true, error = null) }
                wallpaperRepository.searchWallhaven(query).fold(
                    onSuccess = { results ->
                        _state.update { it.copy(searching = false, results = results) }
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(searching = false, error = error.toWallpaperError(WallpaperError.SEARCH_FAILED))
                        }
                    },
                )
            }
        }

        fun importLocal(uriString: String) {
            viewModelScope.launch {
                _state.update { it.copy(importing = true, error = null) }
                wallpaperRepository.importLocal(uriString).fold(
                    onSuccess = { path ->
                        updateWallpaper(
                            WallpaperSettings(
                                kind = WallpaperKind.LOCAL,
                                localPath = path,
                            ),
                        )
                        _state.update { it.copy(importing = false) }
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(importing = false, error = error.toWallpaperError(WallpaperError.IMPORT_FAILED))
                        }
                    },
                )
            }
        }

        fun selectOnline(wallpaper: OnlineWallpaper) {
            viewModelScope.launch {
                _state.update { it.copy(downloadingId = wallpaper.id, error = null) }
                wallpaperRepository.downloadWallhaven(wallpaper).fold(
                    onSuccess = { path ->
                        updateWallpaper(
                            WallpaperSettings(
                                kind = WallpaperKind.ONLINE,
                                localPath = path,
                                sourceUrl = wallpaper.pageUrl,
                                title = wallpaper.resolution.ifBlank { wallpaper.id },
                                author = wallpaper.author,
                            ),
                        )
                        _state.update { it.copy(downloadingId = null) }
                    },
                    onFailure = { error ->
                        _state.update {
                            it.copy(
                                downloadingId = null,
                                error = error.toWallpaperError(WallpaperError.DOWNLOAD_FAILED),
                            )
                        }
                    },
                )
            }
        }

        fun useBuiltIn() {
            viewModelScope.launch {
                _state.update { it.copy(error = null) }
                updateWallpaper(WallpaperSettings())
                wallpaperRepository.clearCache()
            }
        }

        suspend fun loadThumbnail(url: String): Result<ByteArray> = wallpaperRepository.loadThumbnail(url)

        private suspend fun updateWallpaper(wallpaper: WallpaperSettings) {
            themeSettingsRepository.update { settings: ThemeSettings ->
                settings.copy(wallpaper = wallpaper)
            }
        }

        private fun Throwable.toWallpaperError(fallback: WallpaperError): WallpaperError =
            (this as? WallpaperException)?.error ?: fallback

        private companion object {
            const val LINK_ID = "link"
        }
    }
