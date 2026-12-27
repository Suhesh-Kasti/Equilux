@file:Suppress("LongMethod")

package com.equilux.app.feature.settings

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun AboutEquiluxDialog(
    onDismiss: () -> Unit,
    onOpenSecret: () -> Unit = {},
) {
    val colors = LocalEqColors.current
    var logoMenuTaps by remember { mutableIntStateOf(0) }
    var firstMenuTapAt by remember { mutableLongStateOf(0L) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .eqGlassSurface(shape = RoundedCornerShape(30.dp), elevated = true)
                    .clip(RoundedCornerShape(30.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Text(
                    text = stringResource(R.string.settings_about_row),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.about_dialog_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.7f))))
                        .clickable {
                            val now = SystemClock.elapsedRealtime()
                            if (now - firstMenuTapAt > 4000L) {
                                firstMenuTapAt = now
                                logoMenuTaps = 0
                            }
                            logoMenuTaps++
                            if (logoMenuTaps >= 5) {
                                logoMenuTaps = 0
                                firstMenuTapAt = 0L
                                onOpenSecret()
                            }
                        }.testTag("about_logo_secret"),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_fg_daybreak),
                        contentDescription = "Equilux logo",
                        modifier = Modifier.size(54.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                PillChip(
                    text = stringResource(R.string.health_rationale_close),
                    onClick = onDismiss,
                    modifier = Modifier.testTag("about_close"),
                )
            }
        }
    }
}
