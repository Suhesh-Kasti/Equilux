package com.equilux.app.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.profile.ProfilePhotoStore
import com.equilux.app.profile.rememberProfilePhotoBitmap
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.launch

@Composable
fun ProfilePhotoCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val photo = rememberProfilePhotoBitmap()
    var googleUrl by remember { mutableStateOf(ProfilePhotoStore.googlePhotoUrl(context)) }
    var status by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ProfilePhotoStore.copyFromUri(context, uri)
                status = if (saved) "Photo updated" else "Could not read that photo"
            }
        }
    }
    GroupedList(title = stringResource(R.string.settings_photo_title), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(EqSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape).background(colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (photo != null) {
                    Image(
                        bitmap = photo,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else {
                    EqIcon(
                        icon = EqIcons.Person,
                        contentDescription = null,
                        tint = colors.onAccentContainer,
                        size = 24.dp,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.settings_photo_row),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                )
                Text(
                    stringResource(
                        if (photo != null) R.string.settings_photo_active else R.string.settings_photo_subtitle,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                if (status.isNotBlank()) {
                    Text(status, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                }
            }
        }
        EqDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(EqSpacing.m),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillChip(
                text = stringResource(R.string.settings_photo_choose),
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("settings_photo_choose"),
            )
            googleUrl?.let { url ->
                PillChip(
                    text = stringResource(R.string.settings_photo_google),
                    onClick = {
                        scope.launch {
                            val saved = ProfilePhotoStore.downloadGooglePhoto(context, url)
                            status = if (saved) "Google photo restored" else "Could not load Google photo"
                        }
                    },
                    modifier = Modifier.testTag("settings_photo_google"),
                )
            }
            if (photo != null) {
                PillChip(
                    text = stringResource(R.string.settings_photo_remove),
                    onClick = {
                        ProfilePhotoStore.remove(context)
                        status = "Photo removed"
                    },
                    modifier = Modifier.testTag("settings_photo_remove"),
                )
            }
        }
    }
}
