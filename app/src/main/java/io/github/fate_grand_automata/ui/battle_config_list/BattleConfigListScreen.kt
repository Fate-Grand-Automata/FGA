package io.github.fate_grand_automata.ui.battle_config_list

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.BattleConfigCore
import io.github.fate_grand_automata.scripts.enums.GameServer
import io.github.fate_grand_automata.ui.HeadingButton
import io.github.fate_grand_automata.ui.battle_config_item.Material
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.util.simpleStringRes

@Composable
fun BattleConfigListScreen(vm: BattleConfigListViewModel = viewModel(), navigate: (String) -> Unit) {
    val selectionMode by vm.selectionMode.collectAsState()
    val selectedConfigs by vm.selectedConfigs.collectAsState()

    BackHandler(
        enabled = selectionMode,
        onBack = { vm.endSelection() },
    )

    val context = LocalContext.current

    val battleConfigsExport = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { dirUri ->
        vm.exportBattleConfigs(context, dirUri)
    }

    val battleConfigImport = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        vm.importBattleConfigs(context, uris)
    }

    val deleteConfirmDialog = FgaDialog()
    deleteConfirmDialog.build {
        title(stringResource(R.string.battle_config_list_delete_confirm_title))
        message(stringResource(R.string.battle_config_list_delete_confirm_message, selectedConfigs.size))

        buttons(
            onSubmit = { vm.deleteSelected() },
        )
    }

    val configs by vm.battleConfigItems.collectAsState(emptyList())

    BattleConfigListContent(
        configs = configs,
        selectionMode = selectionMode,
        selectedConfigs = selectedConfigs,
        action = {
            when (it) {
                BattleConfigListAction.AddNew -> {
                    navigate(vm.newConfig().id)
                }

                BattleConfigListAction.Delete -> deleteConfirmDialog.show()

                is BattleConfigListAction.Edit -> {
                    navigate(it.id)
                }

                BattleConfigListAction.Export -> battleConfigsExport.launch(Uri.EMPTY)

                BattleConfigListAction.Import -> battleConfigImport.launch(
                    // octet-stream as backup in case Android doesn't detect json
                    arrayOf("application/json", "application/octet-stream"),
                )

                is BattleConfigListAction.ToggleSelected -> vm.toggleSelected(it.id)

                is BattleConfigListAction.StartSelection -> vm.startSelection(it.id)
            }
        },
    )
}

private sealed class BattleConfigListAction {
    object Export : BattleConfigListAction()
    object Import : BattleConfigListAction()
    object Delete : BattleConfigListAction()
    object AddNew : BattleConfigListAction()
    class ToggleSelected(val id: String) : BattleConfigListAction()
    class StartSelection(val id: String) : BattleConfigListAction()
    class Edit(val id: String) : BattleConfigListAction()
}

@Composable
private fun BattleConfigListContent(
    configs: List<BattleConfigCore>,
    selectionMode: Boolean,
    selectedConfigs: Set<String>,
    action: (BattleConfigListAction) -> Unit,
) {
    val servers = configs
        .mapNotNull { it.server.get().asGameServer() }
        .distinct()

    // The chosen server filter, by GameServer.serialize(); null shows every config
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val activeFilter = filter?.takeIf { selected -> servers.any { it.serialize() == selected } }

    val shownConfigs = configs.filter { config ->
        activeFilter == null || config.server.get().asGameServer()?.serialize() == activeFilter
    }

    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            // No title, since the navigation bar already shows which screen this is
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 16.dp, end = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f),
                ) {
                    if (servers.isNotEmpty()) {
                        ServerFilterChips(
                            servers = servers,
                            configs = configs,
                            selected = activeFilter,
                            onSelect = { filter = it },
                        )
                    }
                }

                Crossfade(selectionMode) { inSelection ->
                    if (inSelection) {
                        SelectionActions(action)
                    } else {
                        ListMenu(action)
                    }
                }
            }

            ConfigGrid(
                configs = shownConfigs,
                selectionMode = selectionMode,
                selectedConfigs = selectedConfigs,
                action = action,
                modifier = Modifier
                    .weight(1f),
            )
        }

        AnimatedVisibility(
            visible = !selectionMode,
            enter = scaleIn(),
            exit = scaleOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.battle_config_list_new)) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                onClick = { action(BattleConfigListAction.AddNew) },
                // Matches the Start Service button on the home screen
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            )
        }
    }
}

/** "All" plus one chip per server that has configs, each with its number of configs. */
@Composable
private fun ServerFilterChips(
    servers: List<GameServer>,
    configs: List<BattleConfigCore>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(rememberScrollState()),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("${stringResource(R.string.battle_config_list_all)} ${configs.size}") },
        )

        servers.forEach { server ->
            val count = configs.count { it.server.get().asGameServer() == server }

            FilterChip(
                selected = selected == server.serialize(),
                onClick = { onSelect(server.serialize()) },
                label = { Text("${stringResource(server.simpleStringRes)} $count") },
            )
        }
    }
}

/** Import and Export all, which work on the whole list. */
@Composable
private fun ListMenu(action: (BattleConfigListAction) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.p_more_options))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.battle_config_list_import)) },
                onClick = {
                    expanded = false
                    action(BattleConfigListAction.Import)
                },
            )

            DropdownMenuItem(
                text = { Text(stringResource(R.string.battle_config_list_export_all)) },
                onClick = {
                    expanded = false
                    action(BattleConfigListAction.Export)
                },
            )
        }
    }
}

/** Export and Delete for the configs chosen with a long press. */
@Composable
private fun SelectionActions(action: (BattleConfigListAction) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(end = 12.dp),
    ) {
        HeadingButton(
            text = stringResource(R.string.battle_config_item_export),
            onClick = { action(BattleConfigListAction.Export) },
        )

        HeadingButton(
            text = stringResource(R.string.battle_config_list_delete),
            onClick = { action(BattleConfigListAction.Delete) },
            isDanger = true,
            icon = icon(Icons.Default.Delete),
        )
    }
}

/**
 * The configs as cards, with more columns on wider screens. The cards in a row share the height
 * of the tallest one.
 */
@Composable
private fun ConfigGrid(
    configs: List<BattleConfigCore>,
    selectionMode: Boolean,
    selectedConfigs: Set<String>,
    action: (BattleConfigListAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = 10.dp
    val sidePadding = 16.dp

    BoxWithConstraints(
        modifier = modifier,
    ) {
        val width = maxWidth - sidePadding * 2
        val columns = ((width + spacing) / (minCardWidth + spacing)).toInt().coerceAtLeast(1)

        LazyColumn(
            // The bottom padding lets the last cards scroll out from under the New config button
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            if (configs.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.battle_config_list_no_items),
                        modifier = Modifier
                            .padding(16.dp),
                    )
                }
            }

            items(
                configs.chunked(columns),
                key = { row -> row.joinToString { it.id } },
            ) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing),
                    modifier = Modifier
                        .height(IntrinsicSize.Min),
                ) {
                    row.forEach { config ->
                        BattleConfigCard(
                            config = config,
                            isSelectionMode = selectionMode,
                            isSelected = selectionMode && config.id in selectedConfigs,
                            onClick = {
                                if (selectionMode) {
                                    action(BattleConfigListAction.ToggleSelected(config.id))
                                } else {
                                    action(BattleConfigListAction.Edit(config.id))
                                }
                            },
                            onLongClick = {
                                if (!selectionMode) {
                                    action(BattleConfigListAction.StartSelection(config.id))
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    // Keeps the last row's cards as wide as the others
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private val minCardWidth = 240.dp

@Composable
private fun BattleConfigItemSelected(isSelectionMode: Boolean, isSelected: Boolean) {
    AnimatedVisibility(isSelectionMode) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(end = 16.dp)
                .border(
                    1.dp,
                    if (isSelected) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.38f,
                        )
                    },
                    CircleShape,
                )
                .background(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                )
                .size(15.dp),
        ) {
            AnimatedVisibility(isSelected) {
                Icon(
                    rememberVectorPainter(Icons.Default.Check),
                    contentDescription = "Select",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier
                        .size(10.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BattleConfigCard(
    config: BattleConfigCore,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name by config.name.remember()
    val notes by config.notes.remember()
    val party by config.party.remember()
    val materials by config.materials.remember()
    val server by config.server.remember()

    // Without this, holding a card would leave it highlighted because of recomposition happening before ripple ending
    val longClickState = rememberUpdatedState(onLongClick)

    val partyText = if (party == -1) {
        ""
    } else {
        "${stringResource(R.string.p_battle_config_party)} ${party + 1}"
    }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { longClickState.value.invoke() },
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
            ) {
                BattleConfigItemSelected(
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                )

                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f),
                )

                server.asGameServer()?.let {
                    ServerBadge(stringResource(it.simpleStringRes))
                }
            }

            val firstNoteLine = notes.lineSequence().firstOrNull { it.isNotBlank() }

            if (firstNoteLine != null) {
                Text(
                    firstNoteLine,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Pushes the party and materials to the bottom when a taller card in the row stretches this one
            Spacer(Modifier.weight(1f))

            // As tall as the material icons, so the party lines up in cards without materials
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 26.dp),
            ) {
                Text(
                    partyText,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f),
                )

                materials.take(3).forEach {
                    Material(it)
                }
            }
        }
    }
}

@Composable
private fun ServerBadge(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 8.dp)
            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}
