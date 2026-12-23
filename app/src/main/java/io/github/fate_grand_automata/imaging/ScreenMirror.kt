package io.github.fate_grand_automata.imaging

import android.view.Surface
import io.github.fate_grand_automata.util.KnownException
import io.github.lib_automata.Size

/**
 * Renders the screen into a [Surface] for [ImageReaderScreenshotService].
 */
interface ScreenMirror : AutoCloseable {
    /**
     * Size of the frames rendered into the surface given to [start].
     */
    val imageSize: Size

    /**
     * Shown to the user when the mirror stops before [close] is called.
     */
    val stoppedReason: KnownException.Reason

    /**
     * Starts rendering the screen into [surface].
     *
     * @param onStopped called if the mirror stops on its own, before [close]
     * @return false if mirroring could not start
     */
    fun start(surface: Surface, onStopped: () -> Unit): Boolean

    /**
     * @return [AutoCloseable] which stops recording when closed, or null if recording is not supported
     */
    fun startRecording(): AutoCloseable? = null
}
