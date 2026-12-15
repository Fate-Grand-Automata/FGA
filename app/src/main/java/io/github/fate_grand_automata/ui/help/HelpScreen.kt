package io.github.fate_grand_automata.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.openLinkIntent
import io.github.fate_grand_automata.ui.prefs.Preference

@Composable
fun HelpScreen() {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                HelpCard {
                    Preference(
                        title = stringResource(R.string.troubleshoot),
                        summary = stringResource(R.string.troubleshoot_summary),
                        icon = icon(Icons.AutoMirrored.Default.Help),
                        onClick = { context.openLinkIntent(R.string.link_troubleshoot) },
                    )

                    HorizontalDivider()

                    Preference(
                        title = stringResource(R.string.discord),
                        summary = stringResource(R.string.discord_summary),
                        icon = icon(R.drawable.ic_discord),
                        onClick = { context.openLinkIntent(R.string.link_discord) },
                    )
                }
            }

            item {
                HelpCard {
                    Preference(
                        title = stringResource(R.string.donate),
                        icon = icon(R.drawable.ic_donate),
                        onClick = { context.openLinkIntent(R.string.link_donate) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column {
            content()
        }
    }
}
