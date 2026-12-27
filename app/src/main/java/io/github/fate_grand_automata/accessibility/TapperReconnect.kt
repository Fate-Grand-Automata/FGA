package io.github.fate_grand_automata.accessibility

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import timber.log.Timber

private val reconnect = Mutex()

internal fun canReconnect(context: Context) =
    context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

internal suspend fun reconnectIfAllowed(context: Context) {
    if (TapperService.serviceStarted.value || !canReconnect(context) || !reconnect.tryLock()) return
    try {
        withContext(Dispatchers.IO) {
            val key = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            val component = ComponentName(context, TapperService::class.java)
            val manager = context.getSystemService(AccessibilityManager::class.java) ?: return@withContext
            val bound = manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            if (bound.any { it.id?.let(ComponentName::unflattenFromString) == component }) return@withContext
            fun read() = Settings.Secure.getString(context.contentResolver, key)
            val entry = read()?.split(':')?.singleOrNull {
                ComponentName.unflattenFromString(it) == component
            } ?: return@withContext
            refreshRegisteredTapper(
                service = entry,
                read = ::read,
                write = { Settings.Secure.putString(context.contentResolver, key, it) },
                connected = { TapperService.serviceStarted.value },
            )
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: RuntimeException) {
        Timber.w(e, "Cannot update accessibility registration")
    } finally {
        reconnect.unlock()
    }
}
