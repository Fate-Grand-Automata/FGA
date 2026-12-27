package io.github.fate_grand_automata.ui.settings

import android.app.AppOpsManager
import android.os.Process
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.accessibility.canReconnect
import io.github.fate_grand_automata.runner.ScriptRunnerService
import io.github.fate_grand_automata.shizuku.isShizukuReady
import io.github.fate_grand_automata.ui.OnResume
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.Preference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import timber.log.Timber

private const val SETUP_REQUEST = 749

@RequiresApi(29)
@Composable
internal fun OneTimeSetup(vm: SettingsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dialog = FgaDialog()
    var busy by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf(R.string.setup_once) }

    fun refresh() {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return
        val sharing = runCatching {
            ops.unsafeCheckOpNoThrow("android:project_media", Process.myUid(), context.packageName) ==
                AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
        val secure = canReconnect(context)
        title = when {
            sharing && secure -> R.string.setup_reset
            sharing || secure -> R.string.setup_partial
            else -> R.string.setup_once
        }
    }

    OnResume { refresh() }

    fun showNotice(id: Int) = Toast.makeText(context, id, Toast.LENGTH_LONG).show()

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { code, _ ->
            if (code == SETUP_REQUEST && isShizukuReady()) dialog.show()
        }
        Shizuku.addRequestPermissionResultListener(listener)
        onDispose { Shizuku.removeRequestPermissionResultListener(listener) }
    }

    val enable = title == R.string.setup_once
    Preference(
        title = stringResource(title),
        summary = stringResource(if (enable) R.string.setup_help else R.string.setup_active_hint),
        icon = icon(R.drawable.ic_key),
        enabled = !busy && !ScriptRunnerService.serviceStarted.value,
        onClick = {
            refresh()
            when {
                !Shizuku.pingBinder() -> showNotice(R.string.shizuku_not_running)
                !isShizukuReady() -> Shizuku.requestPermission(SETUP_REQUEST)
                else -> dialog.show()
            }
        },
    )

    dialog.build {
        title(stringResource(title))
        message(stringResource(if (enable) R.string.setup_confirm else R.string.setup_revoke))
        buttons(
            okEnabled = !busy && !ScriptRunnerService.serviceStarted.value,
            onSubmit = {
                busy = true
                scope.launch {
                    try {
                        val ok = withContext(Dispatchers.IO) {
                            vm.connection.call { it.configureFga(enable) }
                        }
                        refresh()
                        val expected = if (enable) R.string.setup_reset else R.string.setup_once
                        if (!ok || title != expected) {
                            showNotice(R.string.setup_failed)
                        }
                    } catch (e: Exception) {
                        Timber.w(e, "Could not change FGA setup")
                        showNotice(R.string.setup_failed)
                    } finally {
                        if (!ScriptRunnerService.serviceStarted.value) vm.connection.disconnect()
                        busy = false
                        refresh()
                    }
                }
            },
        )
    }
}
