package com.equilux.app.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.equilux.app.R
import com.equilux.app.feature.account.AccountSummary
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.icons.EqIcons

@Composable
fun AccountSettingsGroup(
    account: AccountSummary?,
    onOpenAuth: (() -> Unit)?,
    onSyncNow: (() -> Unit)?,
    onSignOut: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    GroupedList(title = stringResource(R.string.settings_section_sync), modifier = modifier) {
        if (account?.signedIn == true) {
            SettingRow(
                title = stringResource(
                    R.string.settings_account_signed_in,
                    account.email ?: stringResource(R.string.settings_account_sign_in),
                ),
                subtitle = stringResource(R.string.settings_account_signed_in_subtitle),
                icon = EqIcons.CloudDone,
                modifier = Modifier.testTag("settings_account"),
            )
            EqDivider()
            SettingRow(
                title = stringResource(
                    if (account.syncing) R.string.settings_account_syncing else R.string.settings_account_sync_now,
                ),
                subtitle = stringResource(
                    R.string.settings_account_server,
                    account.serverUrl.removePrefix("https://").removePrefix("http://"),
                ),
                icon = EqIcons.Refresh,
                onClick = onSyncNow,
                modifier = Modifier.testTag("settings_sync_now"),
            )
            EqDivider()
            SettingRow(
                title = stringResource(R.string.settings_account_sign_out),
                icon = EqIcons.CloudOff,
                onClick = onSignOut,
                modifier = Modifier.testTag("settings_sign_out"),
            )
        } else {
            SettingRow(
                title = stringResource(R.string.settings_account_sign_in),
                subtitle = stringResource(R.string.settings_account_sign_in_subtitle),
                icon = EqIcons.Person,
                onClick = onOpenAuth,
                modifier = Modifier.testTag("settings_sign_in"),
            )
        }
    }
}
