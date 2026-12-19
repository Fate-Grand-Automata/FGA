package io.github.fate_grand_automata.imaging

import java.io.DataInputStream

/**
 * Runs the `screencap` command for [ScreencapScreenshotService].
 */
interface ScreencapSource : AutoCloseable {
    /**
     * Runs `screencap` once and lets [read] consume its raw output.
     */
    fun capture(read: (DataInputStream) -> Unit)
}
