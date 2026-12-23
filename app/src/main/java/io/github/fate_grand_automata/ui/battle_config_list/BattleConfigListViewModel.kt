package io.github.fate_grand_automata.ui.battle_config_list

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.BattleConfigFile
import io.github.fate_grand_automata.prefs.core.BattleConfigCore
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.scripts.enums.GameServer
import io.github.fate_grand_automata.scripts.enums.GameServers
import io.github.fate_grand_automata.scripts.prefs.IBattleConfig
import io.github.fate_grand_automata.scripts.prefs.IPreferences
import io.github.fate_grand_automata.util.toggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class BattleConfigListViewModel @Inject constructor(prefsCore: PrefsCore, val prefs: IPreferences) : ViewModel() {
    /** A config with the server and name it is sorted by, and the notes it can be searched by. */
    data class Item(val config: BattleConfigCore, val server: GameServer?, val name: String, val notes: String) {
        fun matches(query: String) = name.contains(query, ignoreCase = true) || notes.contains(query, ignoreCase = true)
    }

    // Configs without a server first, then NA, JP, CN, TW, KR
    private val itemOrder = compareBy<Item, Int?>(nullsFirst()) { item ->
        item.server?.let { GameServers.values.indexOf(it) }
    }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }

    /**
     * The configs sorted by server, then by name. It updates when a config's server, name or
     * notes change too, such as in the editor beside the list on large screens.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val battleConfigItems: Flow<List<Item>> = prefsCore
        .battleConfigList
        .asFlow()
        .flatMapLatest { keys ->
            val items = keys.map { key ->
                val config = prefsCore.forBattleConfig(key)

                combine(config.server.asFlow(), config.name.asFlow(), config.notes.asFlow()) { server, name, notes ->
                    Item(config, server.asGameServer(), name, notes)
                }
            }

            if (items.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(items) { it.sortedWith(itemOrder) }
            }
        }

    private val _selectedConfigs = MutableStateFlow(emptySet<String>())
    val selectedConfigs: StateFlow<Set<String>> = _selectedConfigs

    fun toggleSelected(id: String) {
        _selectedConfigs.value = selectedConfigs.value.toggle(id)

        if (selectedConfigs.value.isEmpty()) {
            endSelection()
        }
    }

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode

    init {
        // Drops configs deleted elsewhere, such as in the editor beside the list on large screens
        viewModelScope.launch {
            prefsCore.battleConfigList.asFlow().collect { ids ->
                _selectedConfigs.value = selectedConfigs.value.intersect(ids)

                if (selectedConfigs.value.isEmpty()) {
                    endSelection()
                }
            }
        }
    }

    fun startSelection(id: String) {
        _selectedConfigs.value = setOf(id)
        _selectionMode.value = true
    }

    fun endSelection() {
        _selectionMode.value = false
    }

    private fun configsToExport() = if (selectionMode.value) {
        selectedConfigs.value.map { prefs.forBattleConfig(it) }
    } else {
        prefs.battleConfigs
    }

    fun newConfig(): IBattleConfig {
        val guid = UUID.randomUUID().toString()

        return prefs.addBattleConfig(guid)
    }

    data class ImportExportResult(val failureCount: Int)

    private suspend fun exportAsync(dirUri: Uri, context: Context): ImportExportResult {
        var failed = 0

        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val dir = DocumentFile.fromTreeUri(context, dirUri)

            val configs = configsToExport()

            configs.forEach { battleConfig ->
                val json = BattleConfigFile.encode(battleConfig.export())

                try {
                    dir?.createFile("*/*", "${battleConfig.name}.fga")
                        ?.uri
                        ?.let { uri ->
                            resolver.openOutputStream(uri)?.use { outStream ->
                                outStream.writer().use { it.write(json) }
                            }
                        }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to export")
                    ++failed
                }
            }
        }

        return ImportExportResult(failed)
    }

    fun exportBattleConfigs(context: Context, dirUri: Uri?) {
        if (dirUri != null) {
            viewModelScope.launch {
                val result = exportAsync(dirUri, context)

                if (result.failureCount > 0) {
                    val msg = context.getString(R.string.battle_config_list_export_failed, result.failureCount)
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private suspend fun importAsync(uris: List<Uri>, context: Context): ImportExportResult {
        var failed = 0

        withContext(Dispatchers.IO) {
            uris.forEach { uri ->
                try {
                    val json = context.contentResolver.openInputStream(uri)?.use { inStream ->
                        inStream.use {
                            it.reader().readText()
                        }
                    }

                    if (json != null) {
                        val values = BattleConfigFile.decode(json)
                        val guid = UUID.randomUUID().toString()

                        // The config enters the list only once it has its data, so the editor never deletes it as unnamed
                        prefs.forBattleConfig(guid).import(values)
                        prefs.addBattleConfig(guid)
                    }
                } catch (e: Exception) {
                    ++failed
                    Timber.e(e, "Import Failed")
                }
            }
        }

        return ImportExportResult(failed)
    }

    fun importBattleConfigs(context: Context, uris: List<Uri>) {
        viewModelScope.launch {
            val result = importAsync(uris, context)

            if (result.failureCount > 0) {
                val msg = context.getString(R.string.battle_config_list_import_failed, result.failureCount)
                Toast.makeText(context, msg, Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    fun deleteSelected() {
        selectedConfigs.value.forEach {
            prefs.removeBattleConfig(it)
        }

        endSelection()
    }
}
