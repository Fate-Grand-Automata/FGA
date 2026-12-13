package io.github.fate_grand_automata.ui.fine_tune

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.Heading
import io.github.fate_grand_automata.ui.Tabbed

@Composable
fun FineTuneScreen(vm: FineTuneSettingsViewModel = viewModel()) {
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Heading(stringResource(R.string.p_fine_tune))

        Box(
            modifier = Modifier
                .weight(1f),
        ) {
            Tabbed(
                items = vm.groups,
                heading = { Text(stringResource(it.name)) },
                content = { group ->
                    FineTuneGrid(group.items)
                },
            )

            ExtendedFloatingActionButton(
                text = {
                    Text(
                        stringResource(R.string.fine_tune_menu_reset_to_defaults),
                        color = MaterialTheme.colorScheme.onSecondary,
                    )
                },
                onClick = { vm.resetAll() },
                icon = {
                    Icon(
                        painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.fine_tune_menu_reset_to_defaults),
                        tint = MaterialTheme.colorScheme.onSecondary,
                    )
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}

/**
 * Shows the cards of a tab in as many columns as fit: one in portrait, more in landscape.
 * Cards in the same row share its height.
 */
@Composable
private fun FineTuneGrid(items: List<FineTuneItem>) {
    BoxWithConstraints {
        val columns = ((maxWidth - edgePadding * 2 + cardSpacing) / (minCardWidth + cardSpacing))
            .toInt()
            .coerceAtLeast(1)

        LazyColumn(
            // Leaves room under the last card for the reset button
            contentPadding = PaddingValues(start = edgePadding, end = edgePadding, top = 16.dp, bottom = 90.dp),
            verticalArrangement = Arrangement.spacedBy(cardSpacing),
        ) {
            items(items.chunked(columns)) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                    modifier = Modifier
                        .height(IntrinsicSize.Min),
                ) {
                    row.forEach {
                        /* Ties the card's saved state, like an open hint dialog, to its setting.
                         * Otherwise a rotation that changes the column count hands it to whichever
                         * setting now sits at the same position. */
                        key(it.name) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                it.FineTuneSetter()
                            }
                        }
                    }

                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private val minCardWidth = 300.dp
private val cardSpacing = 16.dp
private val edgePadding = 16.dp
