package io.github.fate_grand_automata.shizuku

import android.os.ParcelFileDescriptor
import io.github.fate_grand_automata.imaging.ScreencapSource
import io.github.fate_grand_automata.util.KnownException
import timber.log.Timber
import java.io.DataInputStream
import java.io.EOFException

/**
 * Runs `screencap` as the shell user through [ShizukuUserService], one pipe per screenshot.
 *
 * Must not be used on the main thread, since it may wait for the service to bind.
 */
class ShizukuScreencapSource(private val connection: ShizukuConnection) : ScreencapSource {
    override fun capture(read: (DataInputStream) -> Unit) {
        val (readEnd, writeEnd) = ParcelFileDescriptor.createPipe()
        val stream = DataInputStream(ParcelFileDescriptor.AutoCloseInputStream(readEnd).buffered())

        try {
            stream.use {
                // The service holds its own copy of writeEnd. Closing ours is what lets the reader
                // see EOF once the service is done.
                writeEnd.use { output -> connection.call { it.screencap(output) } }

                read(stream)
            }
        } catch (e: EOFException) {
            Timber.e(e, "screencap output ended early")
            throw KnownException(KnownException.Reason.ShizukuUnavailable)
        }
    }

    override fun close() {}
}
