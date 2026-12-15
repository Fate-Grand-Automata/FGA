package io.github.fate_grand_automata.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.Preference

fun SettingsEntries.storageGroup(vm: SettingsViewModel, onPickDirectory: () -> Unit) {
    item {
        val directoryName by vm.storageSummary

        Preference(
            title = stringResource(R.string.p_folder),
            summary = directoryName ?: "",
            icon = icon(R.drawable.ic_folder_edit),
            onClick = onPickDirectory,
        )
    }

    item {
        val extractSummary by vm.extractSummary
        val context = LocalContext.current

        Preference(
            title = stringResource(R.string.support_menu_extract_default_support_images),
            icon = icon(Icons.Default.Image),
            onClick = { vm.performSupportImageExtraction(context) },
            summary = extractSummary.ifEmpty {
                stringResource(R.string.support_menu_extract_default_support_images_summary)
            },
        )
    }
}
