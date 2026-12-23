package io.github.fate_grand_automata.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/** How many columns at least [minWidth] wide and [spacing] apart fit into [width]. */
fun gridColumns(width: Dp, minWidth: Dp, spacing: Dp) =
    ((width + spacing) / (minWidth + spacing)).toInt().coerceAtLeast(1)

/**
 * One row of a grid with [columns] columns, from items split up with `chunked(columns)`. The cells
 * share the height of the tallest one, and a short last row keeps them as wide as in full rows.
 *
 * @param key ties a cell's saved state, like an open dialog, to its item, so it stays with the item
 * when a rotation changes the column count
 * @param cell draws an item, with the modifier that sizes it
 */
@Composable
fun <T> GridRow(
    items: List<T>,
    columns: Int,
    spacing: Dp,
    key: (T) -> Any,
    cell: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        modifier = Modifier
            .height(IntrinsicSize.Min),
    ) {
        items.forEach { item ->
            key(key(item)) {
                cell(
                    item,
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }

        repeat(columns - items.size) {
            Spacer(Modifier.weight(1f))
        }
    }
}
