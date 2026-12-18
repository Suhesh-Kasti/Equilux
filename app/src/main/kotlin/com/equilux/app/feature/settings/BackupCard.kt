package com.equilux.app.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.launch

@Composable
fun BackupCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    var status by rememberSaveable { mutableStateOf("") }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                status = "Exporting backup..."
                val result = BackupController.exportBackup(context, uri)
                status = result.fold(
                    { "Backup saved ($it step days)" },
                    { "Export failed: ${it.message}" },
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                status = "Importing backup..."
                val result = BackupController.importBackup(context, uri)
                status = result.fold(
                    { it },
                    { "Import failed: ${it.message}" },
                )
            }
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(EqSpacing.m)
            .testTag("settings_backup_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = stringResource(R.string.settings_backup_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.settings_backup_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillChip(
                text = stringResource(R.string.settings_backup_export),
                onClick = { exportLauncher.launch("equilux-backup-${System.currentTimeMillis()}.json") },
                modifier = Modifier.testTag("settings_backup_export"),
            )
            PillChip(
                text = stringResource(R.string.settings_backup_import),
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain"),
                    )
                },
                modifier = Modifier.testTag("settings_backup_import"),
            )
        }
        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
    }
}
