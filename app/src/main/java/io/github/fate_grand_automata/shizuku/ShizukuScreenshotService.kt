package io.github.fate_grand_automata.shizuku

import android.content.Context
import io.github.fate_grand_automata.imaging.ImageReaderScreenshotService
import io.github.fate_grand_automata.imaging.ScreenMirrorRecording
import io.github.fate_grand_automata.imaging.recordingSize
import io.github.fate_grand_automata.util.KnownException
import io.github.fate_grand_automata.util.StorageProvider
import io.github.lib_automata.ColorManager
import io.github.lib_automata.Pattern
import io.github.lib_automata.ScreenshotService
import io.github.lib_automata.Size
import timber.log.Timber

/**
 * Takes screenshots by mirroring the screen through Shizuku, or with [fallback] if this Android
 * version doesn't allow that.
 *
 * Which one is used is decided on the first screenshot instead of in the constructor: this is
 * created on the main thread, where waiting for the Shizuku service to bind would deadlock.
 */
class ShizukuScreenshotService(
    private val context: Context,
    private val storageProvider: StorageProvider,
    private val connection: ShizukuConnection,
    private val colorManager: ColorManager,
    private val imageSize: Size,
    private val fallback: () -> ScreenshotService,
) : ScreenshotService {
    init {
        // Starts binding now, so it's done before the first script needs Shizuku
        connection.connect()
    }

    private val creationLock = Any()

    @Volatile
    private var delegate: ScreenshotService? = null

    @Volatile
    private var closed = false

    override fun takeScreenshot(): Pattern = currentDelegate().takeScreenshot()

    private fun currentDelegate(): ScreenshotService = synchronized(creationLock) {
        delegate?.let { return it }

        val created = createDelegate()
        delegate = created

        /*
         * close() doesn't take the lock. Checking after publishing means it either sees the
         * delegate or is seen here. Both may close it, which the delegates allow.
         */
        if (closed) {
            created.close()
            throw KnownException(KnownException.Reason.ShizukuUnavailable)
        }

        created
    }

    private fun createDelegate(): ScreenshotService {
        val mirrored = ImageReaderScreenshotService(colorManager, ShizukuScreenMirror(connection.service(), imageSize))

        if (mirrored.isMirroring) {
            return mirrored
        }

        Timber.w("Shizuku can't mirror the screen on this device, falling back to screencap")
        mirrored.close()

        return fallback()
    }

    /**
     * Stops the mirror so it doesn't keep rendering between runs. The next screenshot starts it
     * again.
     *
     * Must not be called while a script is taking screenshots: an in-progress screenshot would
     * fail as if Shizuku had stopped.
     */
    override fun releaseBetweenRuns() {
        val released = delegate
        delegate = null
        released?.close()
    }

    /**
     * Doesn't wait for a screenshot in progress, so the main thread never blocks on the binding or
     * the first frame.
     */
    override fun close() {
        closed = true
        delegate?.close()
    }

    /**
     * Records through a second mirror, next to the one used for screenshots.
     *
     * Called on the main thread, so it can't wait for the service to bind. Screen detection has
     * always bound it by the time a recording starts.
     */
    override fun startRecording(): AutoCloseable {
        val service = connection.connectedOrNull()
            ?: throw KnownException(KnownException.Reason.ShizukuUnavailable)

        return ScreenMirrorRecording(context, storageProvider, ShizukuScreenMirror(service, recordingSize(imageSize)))
    }
}
