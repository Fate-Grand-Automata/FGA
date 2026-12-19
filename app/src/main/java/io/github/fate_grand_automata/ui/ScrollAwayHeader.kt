package io.github.fate_grand_automata.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * Moves a header up out of view while the content below it scrolls up, and brings it back as soon
 * as the content scrolls down. Pass it to [nestedScroll] on a parent of both, and to [scrollAway]
 * on the header.
 */
class ScrollAwayHeader : NestedScrollConnection {
    internal var height = 0

    // Keeps the header in view
    var pinned = false
        set(value) {
            field = value

            if (value) {
                offset = 0f
            }
        }

    // How far the header is moved up, from 0 to -height
    internal var offset by mutableFloatStateOf(0f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (pinned) {
            return Offset.Zero
        }

        // The header may have gotten shorter since the offset was stored
        val previous = offset.coerceIn(-height.toFloat(), 0f)
        offset = (previous + available.y).coerceIn(-height.toFloat(), 0f)

        return Offset(0f, offset - previous)
    }
}

/** Takes only the part of the height that [header] leaves in view, so the content below moves up with it. */
fun Modifier.scrollAway(header: ScrollAwayHeader) = clipToBounds()
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        header.height = placeable.height
        // The header may have gotten shorter since the offset was stored
        val offset = header.offset.coerceIn(-placeable.height.toFloat(), 0f).roundToInt()

        layout(placeable.width, placeable.height + offset) {
            placeable.place(0, offset)
        }
    }
