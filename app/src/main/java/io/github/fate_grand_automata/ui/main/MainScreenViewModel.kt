package io.github.fate_grand_automata.ui.main

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.runner.ScriptRunnerService
import io.github.fate_grand_automata.scripts.enums.GameServers
import io.github.fate_grand_automata.scripts.prefs.IPreferences
import io.github.fate_grand_automata.util.StorageProvider
import io.github.fate_grand_automata.util.SupportImageExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@HiltViewModel
class MainScreenViewModel @Inject constructor(
    val prefsCore: PrefsCore,
    val prefs: IPreferences,
    val storageProvider: StorageProvider,
    @ApplicationContext context: Context,
) : ViewModel() {

    init {
        // init the perServerConfigs
        CoroutineScope(Dispatchers.IO).launch {
            GameServers.values.filterNot {
                it.betterFgo
            }.forEach { server ->
                prefs.addPerServerConfigPref(server)
            }
        }

        // Updates can ship new default support images
        viewModelScope.launch(Dispatchers.IO) {
            if (storageProvider.areSupportImagesOutdated) {
                extractSupportImages(context)
            }
        }
    }

    private suspend fun extractSupportImages(context: Context) {
        try {
            SupportImageExtractor(context, storageProvider).extract()
            Timber.i("Extracted support images after app update")
        } catch (e: Exception) {
            val msg = context.getString(R.string.support_imgs_extract_failed)
            Timber.e(e, msg)

            withContext(Dispatchers.Main) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val autoStartService
        get() =
            prefsCore.autoStartService.get() &&
                oncePerActivityStart.getAndSet(false) &&
                !ScriptRunnerService.serviceStarted.value

    private val oncePerActivityStart = AtomicBoolean(false)
    fun activityStarted() = oncePerActivityStart.set(true)

    /** Whether a folder is chosen and FGA can still access it. */
    fun hasUsableRootDir(context: Context): Boolean {
        val dirRoot = prefsCore.dirRoot.get()

        return dirRoot.isNotBlank() && DocumentFile.fromTreeUri(context, dirRoot.toUri())?.exists() == true
    }

    // Activity context is needed since we can't show AlertDialog with Application context.
    fun ensureRootDir(context: Context, pickDirectory: () -> Unit): Boolean {
        val dirRoot = prefsCore.dirRoot.get()

        if (dirRoot.isBlank()) {
            AlertDialog.Builder(context)
                .setTitle(R.string.p_choose_folder_title)
                .setMessage(R.string.p_choose_folder_message)
                .setPositiveButton(R.string.p_choose_folder_action) { _, _ ->
                    pickDirectory()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()

            return false
        }

        val docFile = DocumentFile.fromTreeUri(context, dirRoot.toUri())

        if (docFile?.exists() != true) {
            AlertDialog.Builder(context)
                .setTitle(R.string.p_choose_folder_not_exist_title)
                .setMessage(R.string.p_choose_folder_not_exist_message)
                .setPositiveButton(R.string.p_choose_folder_action) { _, _ ->
                    pickDirectory()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()

            return false
        }

        return true
    }

    fun onStartMediaProjectionResult(context: Context, intent: Intent?) {
        if (intent == null) {
            Timber.i("MediaProjection cancelled by user")
            ScriptRunnerService.stopService(context)
        } else {
            ScriptRunnerService.startService(context)
            ScriptRunnerService.mediaProjectionToken = intent
        }
    }
}
