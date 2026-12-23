package io.github.fate_grand_automata.imaging

import android.content.Context
import android.os.ParcelFileDescriptor
import io.github.fate_grand_automata.util.StorageProvider
import timber.log.Timber

/**
 * Records the screen into the recording file by letting [mirror] render into a video encoder.
 */
class ScreenMirrorRecording(context: Context, storageProvider: StorageProvider, private val mirror: ScreenMirror) :
    AutoCloseable {
    private val mediaRecorder = createMediaRecorder(context)

    // MediaRecorder writes into this until stop(), and closing it afterward is up to us
    private var outputFile: ParcelFileDescriptor? = null

    private var started = false
    private var closed = false

    init {
        // The caller only gets an exception, never an object to close, so clean up here
        try {
            val fileDescriptor = storageProvider.recordingFileDescriptor
            outputFile = fileDescriptor

            mediaRecorder.prepareScreenRecording(mirror.imageSize, fileDescriptor)
            mediaRecorder.start()
            started = true

            // If the mirror stops on its own, finish the file instead of leaving the recorder running
            val mirroring = mirror.start(mediaRecorder.surface) { close() }
            check(mirroring) { "Could not mirror the screen for recording" }
        } catch (e: Throwable) {
            close()
            throw e
        }
    }

    @Synchronized
    override fun close() {
        if (closed) {
            return
        }
        closed = true

        if (started) {
            // stop() throws when the encoder never received a frame, e.g. when a script dies right
            // after starting. The rest still has to be freed.
            runCatching { mediaRecorder.stop() }
                .onFailure { Timber.w(it, "Failed to stop the recorder") }
        }

        runCatching { mirror.close() }
            .onFailure { Timber.w(it, "Failed to stop the recording mirror") }

        runCatching { mediaRecorder.release() }
            .onFailure { Timber.w(it, "Failed to release the recorder") }

        runCatching { outputFile?.close() }
            .onFailure { Timber.w(it, "Failed to close the recording file") }
        outputFile = null
    }
}
