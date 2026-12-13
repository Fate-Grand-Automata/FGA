package io.github.fate_grand_automata.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.fate_grand_automata.BuildConfig
import io.github.fate_grand_automata.util.KnownException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/** Identifies FGA's requests for Shizuku's permission; FGA only ever asks for this one. */
const val SHIZUKU_PERMISSION_REQUEST_CODE = 1

/**
 * True if the Shizuku app is running and has granted FGA its permission.
 */
fun isShizukuReady(): Boolean =
    Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED

/**
 * Why Shizuku can't be used right now, for the error shown to the user.
 *
 * A missing permission falls under [KnownException.Reason.ShizukuConnectionLost]: Start Service
 * asks for it, and revoking it force-stops FGA.
 */
fun shizukuUnavailableReason() = if (Shizuku.pingBinder()) {
    KnownException.Reason.ShizukuConnectionLost
} else {
    KnownException.Reason.ShizukuNotRunning
}

/**
 * Binds [ShizukuUserService] through Shizuku and hands out its binder.
 */
@Singleton
class ShizukuConnection @Inject constructor(@ApplicationContext context: Context) {
    private val serviceArgs = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ShizukuUserService::class.java.name),
    )
        // Stops the service when FGA's process dies
        .daemon(false)
        .processNameSuffix("shizuku")
        .debuggable(BuildConfig.DEBUG)
        .version(BuildConfig.VERSION_CODE)

    private val connected = MutableStateFlow<IShizukuService?>(null)
    private var isBinding = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null || !binder.pingBinder()) {
                Timber.e("Shizuku returned a dead binder for the user service")
                return
            }

            Timber.i("Shizuku user service connected")
            connected.value = IShizukuService.Stub.asInterface(binder)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Timber.w("Shizuku user service disconnected")
            reset()
        }
    }

    init {
        // Fires when the Shizuku app itself stops, which also takes the user service down
        Shizuku.addBinderDeadListener { reset() }
    }

    /**
     * Starts binding the user service without waiting for it. Does nothing if Shizuku isn't
     * ready or binding has already started.
     */
    @Synchronized
    fun connect() {
        if (isBinding || !isShizukuReady()) {
            return
        }

        Shizuku.bindUserService(serviceArgs, connection)
        isBinding = true
    }

    /**
     * The user service if it is bound right now, without waiting for it.
     *
     * Safe to call on the main thread, unlike [service].
     */
    fun connectedOrNull(): IShizukuService? = connected.value

    /**
     * Waits for the user service, binding it first if necessary.
     *
     * Must not be called on the main thread: Shizuku delivers [ServiceConnection] callbacks there.
     *
     * @throws KnownException if Shizuku isn't ready or the service doesn't come up in time
     */
    fun service(): IShizukuService {
        connected.value?.let { return it }

        if (!isShizukuReady()) {
            throw KnownException(shizukuUnavailableReason())
        }

        connect()

        return runBlocking { withTimeoutOrNull(5.seconds) { connected.filterNotNull().first() } }
            ?: run {
                // Lets the next call bind again instead of waiting on this attempt forever
                disconnect()
                throw KnownException(shizukuUnavailableReason())
            }
    }

    /**
     * Runs [block] with the user service, waiting for it like [service] does.
     *
     * @throws KnownException if Shizuku isn't available or the service dies during [block]
     */
    fun <T> call(block: (IShizukuService) -> T): T = try {
        block(service())
    } catch (e: RemoteException) {
        Timber.e(e, "Shizuku user service died")
        throw KnownException(shizukuUnavailableReason())
    }

    @Synchronized
    fun disconnect() {
        if (!isBinding) {
            return
        }

        try {
            if (Shizuku.pingBinder()) {
                Shizuku.unbindUserService(serviceArgs, connection, true)
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to unbind the Shizuku user service")
        }

        reset()
    }

    @Synchronized
    private fun reset() {
        connected.value = null
        isBinding = false
    }
}
