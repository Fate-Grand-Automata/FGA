package io.github.fate_grand_automata.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * One setting of a tab, with an optional [below] part, such as a sub-option, shown under it.
 */
class SettingsEntry(val content: @Composable () -> Unit, val below: (@Composable () -> Unit)?)

/**
 * Collects the entries of a settings tab, so [SettingsGrid] can arrange them in columns.
 */
class SettingsEntries {
    val entries = mutableListOf<SettingsEntry>()

    fun item(below: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
        entries += SettingsEntry(content, below)
    }
}

/**
 * Shows [entries] in as many columns as fit: one in portrait, more in landscape.
 *
 * Entries in the same row get the row's height, so their icons, text and switches line up.
 * The [SettingsEntry.below] parts come after that row, each under its own entry.
 */
@Composable
fun SettingsGrid(entries: List<SettingsEntry>, state: LazyListState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val columns = (maxWidth / minColumnWidth).toInt().coerceAtLeast(1)

        LazyColumn(
            state = state,
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            items(entries.chunked(columns)) { row ->
                Column {
                    Row(
                        modifier = Modifier
                            .height(IntrinsicSize.Min),
                    ) {
                        row.forEach { entry ->
                            // Passes the row's height on to the entry, which centers its content in it
                            Box(
                                propagateMinConstraints = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            ) {
                                entry.content()
                            }
                        }

                        repeat(columns - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    if (row.any { it.below != null }) {
                        Row {
                            row.forEach { entry ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f),
                                ) {
                                    entry.below?.invoke()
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
    }
}

private val minColumnWidth = 300.dp
