package io.github.fate_grand_automata.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import io.github.fate_grand_automata.scripts.enums.GameServer
import io.github.fate_grand_automata.scripts.enums.GameServers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import timber.log.Timber

class TapperService : AccessibilityService() {
    companion object {
        private val mServiceStarted = mutableStateOf(false)
        val serviceStarted: State<Boolean> = mServiceStarted

        var instance: TapperService? = null
            private set(value) {
                field = value
                mServiceStarted.value = value != null
            }

        private val mFgoInForeground = MutableStateFlow(false)

        /** Whether the app in the foreground is one of the FGO apps in [GameServers.packageNames]. */
        val fgoInForeground: StateFlow<Boolean> = mFgoInForeground
    }

    override fun onServiceConnected() {
        Timber.i("Accessibility Service bound to system")

        instance = this

        super.onServiceConnected()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Timber.i("Accessibility Service unbind")
        Toast.makeText(this, "FGA Accessibility stopped", Toast.LENGTH_SHORT).show()
        instance = null
        mFgoInForeground.value = false

        return super.onUnbind(intent)
    }

    /**
     * The server of the last FGO app seen in the foreground, or null if none has been seen yet.
     * Only packages in [GameServers.packageNames] are detected, so unlisted FGO versions and FGO
     * running inside an app cloner leave this null.
     */
    var detectedFgoServer: GameServer? = null
        private set

    /**
     * This method is called on any subscribed [AccessibilityEvent] in tapper_service.xml.
     *
     * When the app in the foreground changes, this method will check if the foreground app is one
     * of the FGO APKs.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val foregroundAppName = event.packageName?.toString()
                    ?: return

                if (!replacesForegroundApp(foregroundAppName, event.className)) {
                    return
                }

                val server = GameServers.fromPackageName(foregroundAppName)

                if (server != null) {
                    Timber.d("Detected FGO: $server")

                    detectedFgoServer = server
                }

                mFgoInForeground.value = server != null
            }

            else -> {}
        }
    }

    /**
     * Whether a window of [windowPackage] coming up means another app is in the foreground. The
     * notification shade, the keyboard and FGA's own overlays, like the play button's dialogs,
     * open above the app in the foreground instead.
     */
    private fun replacesForegroundApp(windowPackage: String, windowClass: CharSequence?): Boolean =
        when (windowPackage) {
            packageName -> windowClass != null && isOwnActivity(windowClass.toString())
            SYSTEM_UI_PACKAGE, keyboardPackage() -> false
            else -> true
        }

    private fun isOwnActivity(className: String) = try {
        packageManager.getActivityInfo(ComponentName(packageName, className), 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    private fun keyboardPackage() = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        ?.substringBefore('/')

    override fun onInterrupt() {}
}

private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
