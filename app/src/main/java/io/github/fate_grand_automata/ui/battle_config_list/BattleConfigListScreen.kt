package io.github.fate_grand_automata.ui.battle_config_list

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.BattleConfigCore
import io.github.fate_grand_automata.scripts.enums.GameServer
import io.github.fate_grand_automata.ui.GridRow
import io.github.fate_grand_automata.ui.TabAction
import io.github.fate_grand_automata.ui.TabActionButton
import io.github.fate_grand_automata.ui.battle_config_item.Material
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.floatingButtonClearance
import io.github.fate_grand_automata.ui.gridColumns
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.util.simpleStringRes
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * @param openConfig the ID of the config open beside the list on large screens, which is highlighted
 * @param closeConfig closes [openConfig], when it gets deleted from the list
 */
@Composable
fun BattleConfigListScreen(
    vm: BattleConfigListViewModel = viewModel(),
    openConfig: String?,
    navigate: (String) -> Unit,
    closeConfig: () -> Unit,
) {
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
            onSubmit = {
                val openConfigDeleted = openConfig in vm.selectedConfigs.value
                vm.deleteSelected()

                if (openConfigDeleted) {
                    closeConfig()
                }
            },
        )
    }

    /* Nothing until the configs are loaded: before that, there is only the "All" page, and the pager
     * would replace a server page restored after rotation with it. */
    val items = vm.battleConfigItems.collectAsState(null).value ?: return

    BattleConfigListContent(
        items = items,
        openConfig = openConfig,
        selectionMode = selectionMode,
        selectedConfigs = selectedConfigs,
        action = {
            when (it) {
                BattleConfigListAction.AddNew -> navigate(vm.newConfig().id)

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

                BattleConfigListAction.EndSelection -> vm.endSelection()
            }
        },
    )
}

private sealed class BattleConfigListAction {
    object Export : BattleConfigListAction()
    object Import : BattleConfigListAction()
    object Delete : BattleConfigListAction()
    object AddNew : BattleConfigListAction()
    object EndSelection : BattleConfigListAction()
    class ToggleSelected(val id: String) : BattleConfigListAction()
    class StartSelection(val id: String) : BattleConfigListAction()
    class Edit(val id: String) : BattleConfigListAction()
}

@Composable
private fun BattleConfigListContent(
    items: List<BattleConfigListViewModel.Item>,
    openConfig: String?,
    selectionMode: Boolean,
    selectedConfigs: Set<String>,
    action: (BattleConfigListAction) -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }

    fun closeSearch() {
        searching = false
        query = ""
    }

    BackHandler(
        enabled = searching,
        onBack = { closeSearch() },
    )

    val search = query.trim()
    val matches = if (search.isEmpty()) items else items.filter { it.matches(search) }

    val configs = matches.map { it.config }
    val configsByServer = matches.groupBy({ it.server }, { it.config })
    // From every config, so that a search doesn't take away the page it is on
    val servers = items.mapNotNull { it.server }.distinct()

    // One page per server filter; the null page shows every config
    val pages = listOf(null) + servers
    fun configsOn(server: GameServer?) = if (server == null) configs else configsByServer[server].orEmpty()
    val pageKeys = pages.map { it?.serialize() }

    // The chosen page, by GameServer.serialize(), so it stays on its server when servers come or go
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val filterPage = pageKeys.indexOf(filter).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = filterPage) { pages.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.settledPage) {
        filter = pageKeys.getOrNull(pagerState.settledPage)
    }

    LaunchedEffect(pageKeys) {
        pagerState.scrollToPage(filterPage)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // The list is narrow beside an open config on large screens
        val compactSelectionActions = maxWidth < 400.dp

        // Leaves more room for the list, such as on landscape phones
        val header = remember { ScrollAwayHeader() }

        // The search field stays in view while it filters the list
        SideEffect { header.pinned = searching }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(header),
        ) {
            Column(
                modifier = Modifier
                    .clipToBounds()
                    .scrollAway(header),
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
                                pages = pages,
                                counts = pages.map { configsOn(it).size },
                                selectedPage = pagerState.targetPage,
                                onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } },
                            )
                        }
                    }

                    if (!searching) {
                        IconButton(onClick = { searching = true }) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = stringResource(R.string.battle_config_list_search),
                            )
                        }
                    }

                    // Export works on the selection while there is one, so Export all would be misleading
                    if (!selectionMode) {
                        ListMenu(action)
                    }
                }

                if (searching) {
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        onClose = { closeSearch() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                key = { page -> pageKeys[page] ?: "" },
                modifier = Modifier
                    .weight(1f),
            ) { page ->
                val server = pages[page]

                ConfigGrid(
                    configs = configsOn(server),
                    emptyText = if (search.isEmpty()) {
                        stringResource(R.string.battle_config_list_no_items)
                    } else {
                        stringResource(R.string.battle_config_list_no_matches, search)
                    },
                    // Lets the last cards scroll out from under the buttons at the bottom
                    bottomPadding = floatingButtonClearance,
                    // On a server's page, every card would show the same server
                    showServer = server == null,
                    openConfig = openConfig,
                    selectionMode = selectionMode,
                    selectedConfigs = selectedConfigs,
                    action = action,
                    modifier = Modifier
                        .fillMaxSize(),
                )
            }
        }

        TabActionButton(
            action = TabAction(
                label = stringResource(R.string.battle_config_list_new),
                icon = icon(Icons.Default.Add),
                // Matches the Start Service button on the home screen
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                onClick = { action(BattleConfigListAction.AddNew) },
            ),
            visible = !selectionMode,
        )

        AnimatedVisibility(
            visible = selectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            SelectionActions(action, iconsOnly = compactSelectionActions)
        }
    }
}

/** Filters the configs by [query], and takes the keyboard focus when it appears. */
@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.battle_config_list_search_hint)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.battle_config_list_search_close))
            }
        },
        singleLine = true,
        // The list filters while typing, so the keyboard's search key only hides the keyboard
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier
            .focusRequester(focusRequester),
    )
}

/**
 * Moves a header up out of view while the content below it scrolls up, and brings it back as soon
 * as the content scrolls down. Pass it to [nestedScroll] on a parent of both, and to [scrollAway]
 * on the header.
 */
private class ScrollAwayHeader : NestedScrollConnection {
    var height = 0

    // Keeps the header in view
    var pinned = false
        set(value) {
            field = value

            if (value) {
                offset = 0f
            }
        }

    // How far the header is moved up, from 0 to -height
    var offset by mutableFloatStateOf(0f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (pinned) {
            return Offset.Zero
        }

        val previous = offset
        offset = (offset + available.y).coerceIn(-height.toFloat(), 0f)

        return Offset(0f, offset - previous)
    }
}

/** Takes only the part of the height that [header] leaves in view, so the content below moves up with it. */
private fun Modifier.scrollAway(header: ScrollAwayHeader) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    header.height = placeable.height
    val offset = header.offset.roundToInt()

    layout(placeable.width, placeable.height + offset) {
        placeable.place(0, offset)
    }
}

/** One chip per page, "All" or a server, each with its number of configs in [counts]. */
@Composable
private fun ServerFilterChips(
    pages: List<GameServer?>,
    counts: List<Int>,
    selectedPage: Int,
    onSelect: (Int) -> Unit,
) {
    val scrollState = rememberScrollState()

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .horizontalScroll(scrollState),
    ) {
        pages.forEachIndexed { page, server ->
            val name = if (server == null) {
                stringResource(R.string.battle_config_list_all)
            } else {
                stringResource(server.simpleStringRes)
            }
            val label = "$name ${counts[page]}"

            FilterChip(
                selected = page == selectedPage,
                onClick = { onSelect(page) },
                label = { Text(label) },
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

/**
 * Ending the selection, and Export and Delete for the configs chosen with a long press.
 *
 * @param iconsOnly shows Export and Delete as icons, for where their labels don't fit
 */
@Composable
private fun SelectionActions(action: (BattleConfigListAction) -> Unit, iconsOnly: Boolean) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            IconButton(onClick = { action(BattleConfigListAction.EndSelection) }) {
                Icon(Icons.Default.Close, contentDescription = stringResource(android.R.string.cancel))
            }

            if (iconsOnly) {
                FilledTonalIconButton(onClick = { action(BattleConfigListAction.Export) }) {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = stringResource(R.string.battle_config_item_export),
                    )
                }

                FilledIconButton(
                    onClick = { action(BattleConfigListAction.Delete) },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.battle_config_list_delete),
                    )
                }

                return@Row
            }

            FilledTonalButton(onClick = { action(BattleConfigListAction.Export) }) {
                Text(stringResource(R.string.battle_config_item_export))
            }

            Button(
                onClick = { action(BattleConfigListAction.Delete) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(18.dp),
                )
                Text(stringResource(R.string.battle_config_list_delete))
            }
        }
    }
}

/**
 * The configs as cards, with more columns on wider screens. The cards in a row share the height
 * of the tallest one.
 */
@Composable
private fun ConfigGrid(
    configs: List<BattleConfigCore>,
    emptyText: String,
    bottomPadding: Dp,
    showServer: Boolean,
    openConfig: String?,
    selectionMode: Boolean,
    selectedConfigs: Set<String>,
    action: (BattleConfigListAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = 6.dp
    val sidePadding = 16.dp

    BoxWithConstraints(
        modifier = modifier,
    ) {
        val columns = gridColumns(maxWidth - sidePadding * 2, minCardWidth, spacing)
        val rows = configs.chunked(columns)
        val listState = rememberLazyListState()

        // The open config can be out of view, such as a new one or a renamed one sorted elsewhere
        LaunchedEffect(openConfig, configs) {
            val row = rows.indexOfFirst { row -> row.any { it.id == openConfig } }

            if (row >= 0 && !listState.isFullyVisible(row)) {
                listState.animateScrollToItem(row)
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            if (configs.isEmpty()) {
                item {
                    Text(
                        emptyText,
                        modifier = Modifier
                            .padding(16.dp),
                    )
                }
            }

            items(
                rows,
                key = { row -> row.joinToString { it.id } },
            ) { row ->
                GridRow(row, columns, spacing, key = { it.id }) { config, modifier ->
                    BattleConfigCard(
                        config = config,
                        showServer = showServer,
                        isOpen = config.id == openConfig,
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
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

private val minCardWidth = 300.dp

private fun LazyListState.isFullyVisible(index: Int): Boolean {
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false

    return item.offset >= layoutInfo.viewportStartOffset &&
        item.offset + item.size <= layoutInfo.viewportEndOffset
}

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

/**
 * One config as a compact row: the name with its server, the first line of the notes below it,
 * and up to 3 materials on the right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BattleConfigCard(
    config: BattleConfigCore,
    showServer: Boolean,
    isOpen: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val savedName by config.name.remember()
    // A new config's name is the default "--" until it's named in the editor
    val hasName = remember(savedName) { !config.isEmpty() }
    val name = if (hasName) savedName else stringResource(R.string.battle_config_list_new)
    val notes by config.notes.remember()
    val materials by config.materials.remember()
    val server by config.server.remember()

    // Without this, holding a card would leave it highlighted because of recomposition happening before ripple ending
    val longClickState = rememberUpdatedState(onLongClick)

    Card(
        modifier = modifier,
        border = if (isOpen) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { longClickState.value.invoke() },
                )
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            BattleConfigItemSelected(
                isSelectionMode = isSelectionMode,
                isSelected = isSelected,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val gameServer = server.asGameServer()

                    if (showServer && gameServer != null) {
                        ServerBadge(stringResource(gameServer.simpleStringRes))
                    }

                    Text(
                        name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
            }

            if (materials.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp),
                ) {
                    materials.take(3).forEach {
                        Material(it)
                    }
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
            .padding(end = 6.dp)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp),
    )
}

/** Fills the editor pane beside the list on large screens while no config is open. */
@Composable
fun NoConfigOpen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
    ) {
        Text(
            stringResource(R.string.battle_config_list_pick_one),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
