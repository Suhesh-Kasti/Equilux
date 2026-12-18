package com.equilux.app.feature.settings

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.R
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.OnlineWallpaper
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.WallpaperError
import com.equilux.core.domain.preferences.WallpaperKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WallpaperSettingsGroup(
    settings: ThemeSettings,
    modifier: Modifier = Modifier,
    viewModel: WallpaperViewModel? = null,
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel?.importLocal(uri.toString())
    }
    val launchPicker = {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        Unit
    }
    if (viewModel == null) {
        WallpaperSettingsContent(
            settings = settings,
            state = remember { WallpaperUiState() },
            onQueryChange = {},
            onSearch = {},
            onSelect = {},
            loadThumb = { Result.failure(IllegalStateException("Wallpaper view model unavailable")) },
            onBuiltIn = {},
            onPickLocal = launchPicker,
            modifier = modifier,
        )
    } else {
        val state by viewModel.state.collectAsStateWithLifecycle()
        WallpaperSettingsContent(
            settings = settings,
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onSearch = viewModel::submitWallhaven,
            onSelect = viewModel::selectOnline,
            loadThumb = viewModel::loadThumbnail,
            onBuiltIn = viewModel::useBuiltIn,
            onPickLocal = launchPicker,
            modifier = modifier,
        )
    }
}

@Composable
private fun WallpaperSettingsContent(
    settings: ThemeSettings,
    state: WallpaperUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelect: (OnlineWallpaper) -> Unit,
    loadThumb: suspend (String) -> Result<ByteArray>,
    onBuiltIn: () -> Unit,
    onPickLocal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GroupedList(title = stringResource(R.string.settings_background), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EqSpacing.m),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            WallpaperStatus(settings)
            WallpaperActions(
                kind = settings.wallpaper.kind,
                onBuiltIn = onBuiltIn,
                onPickLocal = onPickLocal,
            )
            if (state.importing) LoadingRow(text = stringResource(R.string.background_importing))
            EqDivider()
            WallpaperOnlineSection(
                state = state,
                settings = settings,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                onSelect = onSelect,
                loadThumb = loadThumb,
            )
        }
    }
}

@Composable
private fun WallpaperOnlineSection(
    state: WallpaperUiState,
    settings: ThemeSettings,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelect: (OnlineWallpaper) -> Unit,
    loadThumb: suspend (String) -> Result<ByteArray>,
) {
    val colors = LocalEqColors.current
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        Text(
            text = stringResource(R.string.background_online_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        WallpaperSearchField(
            query = state.query,
            onQueryChange = onQueryChange,
            onSearch = {
                focusManager.clearFocus()
                onSearch()
            },
        )
        Text(
            text = stringResource(R.string.background_link_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
        if (state.downloadingId == "link") LoadingRow(text = stringResource(R.string.background_downloading))
        WallpaperResults(state, settings, onSelect, loadThumb)
        WallpaperFooter(state.error)
    }
}

@Composable
private fun WallpaperSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
) {
    val colors = LocalEqColors.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        placeholder = { Text(stringResource(R.string.background_search_hint)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        trailingIcon = {
            IconButton(onClick = onSearch) {
                EqIcon(
                    icon = EqIcons.Search,
                    contentDescription = stringResource(R.string.background_search_action),
                    tint = colors.secondaryText,
                    size = 20.dp,
                )
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.hairline,
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            cursorColor = colors.accent,
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedPlaceholderColor = colors.secondaryText,
            unfocusedPlaceholderColor = colors.secondaryText,
        ),
    )
}

@Composable
private fun WallpaperFooter(error: WallpaperError?) {
    val colors = LocalEqColors.current
    if (error != null) {
        Text(
            text = stringResource(errorMessage(error)),
            style = MaterialTheme.typography.bodySmall,
            color = colors.data.warning.deep,
        )
    }
    Text(
        text = stringResource(R.string.background_offline_note),
        style = MaterialTheme.typography.labelSmall,
        color = colors.secondaryText,
    )
}

@Composable
private fun WallpaperStatus(settings: ThemeSettings) {
    val colors = LocalEqColors.current
    val wallpaper = settings.wallpaper
    val title = when (wallpaper.kind) {
        WallpaperKind.BUILT_IN -> stringResource(R.string.background_current_builtin)

        WallpaperKind.LOCAL -> stringResource(R.string.background_current_local)

        WallpaperKind.ONLINE -> wallpaper.title?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.background_current_online)
    }
    val subtitle = when {
        wallpaper.kind == WallpaperKind.ONLINE && !wallpaper.author.isNullOrBlank() -> {
            stringResource(R.string.background_by, wallpaper.author.orEmpty())
        }

        else -> {
            stringResource(R.string.background_saved_offline)
        }
    }
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
    }
}

@Composable
private fun WallpaperActions(
    kind: WallpaperKind,
    onBuiltIn: () -> Unit,
    onPickLocal: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        PillChip(
            text = stringResource(R.string.background_builtin),
            selected = kind == WallpaperKind.BUILT_IN,
            onClick = onBuiltIn,
        )
        PillChip(
            text = stringResource(R.string.background_local),
            selected = kind == WallpaperKind.LOCAL,
            onClick = onPickLocal,
        )
    }
}

@Composable
private fun WallpaperResults(
    state: WallpaperUiState,
    settings: ThemeSettings,
    onSelect: (OnlineWallpaper) -> Unit,
    loadThumb: suspend (String) -> Result<ByteArray>,
) {
    val colors = LocalEqColors.current
    when {
        state.searching -> {
            LoadingRow(text = stringResource(R.string.background_searching))
        }

        state.hasSearched && state.results.isEmpty() && state.error == null -> {
            Text(
                text = stringResource(R.string.background_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
    if (state.results.isNotEmpty()) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().height(192.dp),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            items(state.results, key = { it.id }) { item ->
                val selected = settings.wallpaper.kind == WallpaperKind.ONLINE &&
                    settings.wallpaper.sourceUrl == item.pageUrl
                WallpaperResultCard(
                    item = item,
                    selected = selected,
                    downloading = state.downloadingId == item.id,
                    loadThumb = loadThumb,
                    onSelect = { onSelect(item) },
                )
            }
        }
    }
}

@Composable
private fun WallpaperResultCard(
    item: OnlineWallpaper,
    selected: Boolean,
    downloading: Boolean,
    loadThumb: suspend (String) -> Result<ByteArray>,
    onSelect: () -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .width(124.dp)
            .height(184.dp)
            .clip(shape)
            .background(colors.chip)
            .then(if (selected) Modifier.border(2.dp, colors.accent, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onSelect),
    ) {
        WallpaperThumb(item.thumbUrl, loadThumb, Modifier.fillMaxSize())
        WallpaperCardCaption(item)
        if (downloading) WallpaperDownloadOverlay()
        if (selected) WallpaperSelectedBadge()
    }
}

@Composable
private fun BoxScope.WallpaperCardCaption(item: OnlineWallpaper) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                ),
            ).padding(8.dp),
    ) {
        Column {
            Text(
                text = item.resolution.ifBlank { stringResource(R.string.background_current_online) },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
            )
            if (item.author.isNotBlank()) {
                Text(
                    text = stringResource(R.string.background_by, item.author),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WallpaperDownloadOverlay() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun BoxScope.WallpaperSelectedBadge() {
    val colors = LocalEqColors.current
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.accent)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = stringResource(R.string.background_selected),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onAccent,
        )
    }
}

@Composable
private fun WallpaperThumb(
    url: String,
    loadThumb: suspend (String) -> Result<ByteArray>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, url) {
        value = withContext(Dispatchers.Default) {
            val bytes = loadThumb(url).getOrNull() ?: return@withContext null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }
    val image = bitmap
    if (image != null) {
        Image(bitmap = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Box(modifier = modifier.background(colors.chip))
    }
}

@Composable
private fun LoadingRow(text: String) {
    val colors = LocalEqColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
    }
}

@StringRes
private fun errorMessage(error: WallpaperError): Int =
    when (error) {
        WallpaperError.IMPORT_FAILED -> R.string.background_error_import
        WallpaperError.SEARCH_FAILED -> R.string.background_error_search
        WallpaperError.DOWNLOAD_FAILED -> R.string.background_error_download
        WallpaperError.INVALID_IMAGE -> R.string.background_error_image
        WallpaperError.FILE_TOO_LARGE -> R.string.background_error_too_large
        WallpaperError.LINK_FAILED -> R.string.background_error_link
    }
