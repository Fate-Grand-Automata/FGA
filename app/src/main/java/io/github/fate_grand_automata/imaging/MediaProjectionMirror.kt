package io.github.fate_grand_automata.imaging

import android.content.Context
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.view.Surface
import io.github.fate_grand_automata.util.KnownException
import io.github.fate_grand_automata.util.StorageProvider
import io.github.lib_automata.Size

/**
 * Mirrors the screen through [mediaProjection], which needs the user's screen capture consent.
 */
class MediaProjectionMirror(
    private val context: Context,
    private val mediaProjection: MediaProjection,
    override val imageSize: Size,
    private val screenDensity: Int,
    private val storageProvider: StorageProvider,
) : ScreenMirror {
    override val stoppedReason = KnownException.Reason.ScreenCaptureStopped

    private var virtualDisplay: VirtualDisplay? = null
    private var callback: MediaProjection.Callback? = null

    override fun start(surface: Surface, onStopped: () -> Unit): Boolean {
        val callback = object : MediaProjection.Callback() {
            override fun onStop() = onStopped()
        }.also { this.callback = it }

        // Android 14+ requires the callback to be registered before the display is created
        mediaProjection.registerCallback(callback, null)

        virtualDisplay = mediaProjection.createVirtualDisplay(
            "ScreenCapture",
            imageSize.width,
            imageSize.height,
            screenDensity,
            0,
            surface,
            null,
            null,
        )

        return virtualDisplay != null
    }

    override fun close() {
        virtualDisplay?.release()

        /*
         * stop() makes the projection call onStop(). Unregistering first keeps that from reporting
         * a stop that was asked for.
         */
        callback?.let { mediaProjection.unregisterCallback(it) }
        mediaProjection.stop()
    }

    override fun startRecording() =
        MediaProjectionRecording(context, mediaProjection, recordingSize(imageSize), screenDensity, storageProvider)
}
