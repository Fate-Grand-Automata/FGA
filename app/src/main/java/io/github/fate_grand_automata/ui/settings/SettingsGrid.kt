package io.github.fate_grand_automata.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.ui.FGACardColors
import io.github.fate_grand_automata.ui.gridColumns

/**
 * One setting of a tab, with an optional [below] part, such as a sub-option, that always stays
 * in the same column under it.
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
 * Shows [entries] in as many columns as fit, one card per column: one in portrait, more in
 * landscape. The columns fill top to bottom, left column first, so they read in order. A tab with
 * too few entries for several columns leaves the right ones empty.
 */
@Composable
fun SettingsGrid(entries: List<SettingsEntry>, state: ScrollState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val gap = 16.dp
        val columns = gridColumns(maxWidth - gap * 2, minColumnWidth, gap)
        val filledColumns = (entries.size / MIN_ENTRIES_PER_COLUMN).coerceIn(1, columns)
        val perColumn = ((entries.size + filledColumns - 1) / filledColumns).coerceAtLeast(1)
        val columnEntries = entries.chunked(perColumn)

        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .verticalScroll(state)
                .padding(gap),
        ) {
            columnEntries.forEach { column ->
                Card(
                    colors = FGACardColors(),
                    modifier = Modifier
                        .weight(1f),
                ) {
                    Column {
                        column.forEach { entry ->
                            entry.content()
                            entry.below?.invoke()
                        }
                    }
                }
            }

            // Keeps the cards as wide as they would be with every column filled
            repeat(columns - columnEntries.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val minColumnWidth = 300.dp

private const val MIN_ENTRIES_PER_COLUMN = 3
