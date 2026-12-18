package com.equilux.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.equilux.app.ui.toEqThemeConfig
import com.equilux.core.design.components.EqScaffold
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.theme.EquiluxTheme
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.preferences.ThemeSettings

class HealthRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EquiluxTheme(config = ThemeSettings().toEqThemeConfig()) {
                HealthRationaleContent(onClose = { finish() })
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun HealthRationaleContent(onClose: () -> Unit) {
    val colors = LocalEqColors.current
    EqScaffold(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(EqSpacing.page),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
        ) {
            Text(
                text = stringResource(R.string.health_rationale_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.health_rationale_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.health_rationale_storage),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
            PrimaryPillButton(
                text = stringResource(R.string.health_rationale_close),
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
