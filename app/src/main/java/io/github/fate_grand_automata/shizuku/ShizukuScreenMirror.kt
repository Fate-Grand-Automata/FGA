package io.github.fate_grand_automata.shizuku

import android.os.IBinder
import android.os.RemoteException
import android.view.Surface
import io.github.fate_grand_automata.imaging.ScreenMirror
import io.github.fate_grand_automata.util.KnownException
import io.github.lib_automata.Size
import timber.log.Timber

/**
 * Mirrors the screen through [ShizukuUserService], without the screen capture consent.
 */
class ShizukuScreenMirror(private val service: IShizukuService, override val imageSize: Size) : ScreenMirror {
    override val stoppedReason = KnownException.Reason.ShizukuUnavailable

    private var deathRecipient: IBinder.DeathRecipient? = null
    private var mirrorId = -1

    override fun start(surface: Surface, onStopped: () -> Unit): Boolean = try {
        // The display dies with the Shizuku process and would otherwise just stop sending frames
        val recipient = IBinder.DeathRecipient { onStopped() }
        service.asBinder().linkToDeath(recipient, 0)
        deathRecipient = recipient

        mirrorId = service.startMirror(surface, imageSize.width, imageSize.height)
        mirrorId >= 0
    } catch (e: RemoteException) {
        Timber.e(e, "Shizuku user service died while starting the mirror")
        false
    }

    override fun close() {
        deathRecipient?.let { service.asBinder().unlinkToDeath(it, 0) }

        if (mirrorId < 0) {
            return
        }

        try {
            service.stopMirror(mirrorId)
        } catch (e: RemoteException) {
            Timber.w(e, "Shizuku user service died before the mirror was stopped")
        }
    }
}
