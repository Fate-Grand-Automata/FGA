package io.github.fate_grand_automata.ui.settings

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.root.SuperUser
import io.github.fate_grand_automata.util.StorageProvider
import io.github.fate_grand_automata.util.SupportImageExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    val storageProvider: StorageProvider,
    val prefsCore: PrefsCore,
    val connection: io.github.fate_grand_automata.shizuku.ShizukuConnection,
) : ViewModel() {
    val storageSummary: MutableState<String?> = mutableStateOf(null)
    val extractSummary: MutableState<String> = mutableStateOf("")

    init {
        storageSummary.value = storageProvider.rootDirName
    }

    fun performSupportImageExtraction(context: Context) = viewModelScope.launch {
        // TODO: Translate
        extractSummary.value = "Extracting ..."

        val msg = try {
            SupportImageExtractor(context, storageProvider).extract()

            context.getString(R.string.support_imgs_extracted)
        } catch (e: Exception) {
            context.getString(R.string.support_imgs_extract_failed).also { msg ->
                Timber.e(e, msg)
            }
        }

        extractSummary.value = msg
    }

    /** Whether FGA is asking for root, which waits until the user answers the root manager's prompt. */
    val askingForRoot = mutableStateOf(false)
    val rootDenied = mutableStateOf(false)

    /** Turns on root screenshots once root access is granted. */
    fun enableRootScreenshots() {
        rootDenied.value = false
        askingForRoot.value = true

        viewModelScope.launch {
            try {
                if (withContext(Dispatchers.IO) { hasRootAccess() }) {
                    prefsCore.useRootForScreenshots.set(true)
                } else {
                    rootDenied.value = true
                }
            } finally {
                askingForRoot.value = false
            }
        }
    }

    private fun hasRootAccess() = try {
        SuperUser().close()
        true
    } catch (e: Exception) {
        false
    }

    fun pickedDirectory(uri: Uri?) {
        if (uri != null) {
            storageProvider.setRoot(uri)

            storageSummary.value = storageProvider.rootDirName
        }
    }
}
