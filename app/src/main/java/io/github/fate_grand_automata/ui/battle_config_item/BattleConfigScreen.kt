package io.github.fate_grand_automata.ui.battle_config_item

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.BattleConfigCore
import io.github.fate_grand_automata.scripts.enums.SpamEnum
import io.github.fate_grand_automata.scripts.models.CardPriorityPerWave
import io.github.fate_grand_automata.scripts.models.CardScore
import io.github.fate_grand_automata.ui.FGACardColors
import io.github.fate_grand_automata.ui.FGAMenuContainerColor
import io.github.fate_grand_automata.ui.Heading
import io.github.fate_grand_automata.ui.ScrollAwayHeader
import io.github.fate_grand_automata.ui.VerticalDivider
import io.github.fate_grand_automata.ui.card_priority.getColorRes
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.prefs.EditTextPreference
import io.github.fate_grand_automata.ui.prefs.Preference
import io.github.fate_grand_automata.ui.prefs.PreferenceTextEditor
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.ui.scrollAway
import io.github.fate_grand_automata.util.toSp

@Composable
fun BattleConfigScreen(vm: BattleConfigScreenViewModel, navigate: (BattleConfigDestination) -> Unit) {
    val context = LocalContext.current

    val battleConfigExport =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            vm.export(context, uri)
        }

    BattleConfigContent(
        config = vm.battleConfigCore,
        vm = vm,
        onExport = { battleConfigExport.launch("${vm.battleConfig.name}.fga") },
        onCopy = {
            val id = vm.createCopyAndReturnId(context)
            navigate(BattleConfigDestination.Other(id))
        },
        onDelete = {
            vm.delete()
            navigate(BattleConfigDestination.Back)
        },
        navigate = navigate,
    )
}

sealed class BattleConfigDestination {
    object SkillMaker : BattleConfigDestination()
    object CardPriority : BattleConfigDestination()
    object Spam : BattleConfigDestination()
    object PreferredSupport : BattleConfigDestination()
    object Back : BattleConfigDestination()
    class Other(val id: String) : BattleConfigDestination()
}

@Composable
private fun BattleConfigContent(
    config: BattleConfigCore,
    vm: BattleConfigScreenViewModel,
    onExport: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    navigate: (BattleConfigDestination) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        // Leaves more room for the cards, such as on landscape phones
        val header = remember { ScrollAwayHeader() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(header),
        ) {
            val deleteConfirmDialog = FgaDialog()
            deleteConfirmDialog.build {
                title(stringResource(R.string.battle_config_item_delete_confirm_title))
                message(stringResource(R.string.battle_config_item_delete_confirm_message))

                buttons(
                    onSubmit = onDelete,
                    okLabel = stringResource(R.string.battle_config_item_delete_confirm_ok),
                )
            }

            // A new config needs a name before anything else can be set
            var hasName by remember { mutableStateOf(!config.isEmpty()) }

            Heading(
                text = stringResource(R.string.battle_config_edit),
                trailing = {
                    if (hasName) {
                        ConfigActionsMenu(
                            onExport = onExport,
                            onCopy = onCopy,
                            onDelete = { deleteConfirmDialog.show() },
                        )
                    } else {
                        // Keeps the menu button's space, so the cards don't move once the config is named
                        Spacer(Modifier.size(48.dp))
                    }
                },
                modifier = Modifier
                    .scrollAway(header),
            )

            val maxSkillText by vm.maxSkillText.collectAsState("")

            if (!hasName) {
                NameFirstCard(
                    onSubmit = { name ->
                        config.name.set(name)
                        hasName = true
                    },
                    onCancel = { navigate(BattleConfigDestination.Back) },
                    modifier = Modifier
                        .padding(contentPadding),
                )

                return@Column
            }

            BoxWithConstraints(
                modifier = Modifier.weight(1f),
            ) {
                val cardModifier = Modifier.fillMaxWidth()

                // Two columns in landscape, instead of wide cards that are mostly empty
                if (maxWidth >= twoColumnMinWidth) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(sectionSpacing),
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(contentPadding),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                            modifier = Modifier.weight(1f),
                        ) {
                            NameAndNotesCard(config, cardModifier)
                            CommandCard(config, vm, navigate, cardModifier)
                            SummaryCard(config, vm, navigate, cardModifier)
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                            modifier = Modifier.weight(1f),
                        ) {
                            SupportGroup(
                                config = config.support,
                                goToPreferred = { navigate(BattleConfigDestination.PreferredSupport) },
                                maxSkillText = maxSkillText,
                                modifier = cardModifier,
                            )
                            ShuffleCardsGroup(config, cardModifier)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = contentPadding,
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                    ) {
                        item { NameAndNotesCard(config, cardModifier) }
                        item { CommandCard(config, vm, navigate, cardModifier) }
                        item { SummaryCard(config, vm, navigate, cardModifier) }
                        item {
                            SupportGroup(
                                config = config.support,
                                goToPreferred = { navigate(BattleConfigDestination.PreferredSupport) },
                                maxSkillText = maxSkillText,
                                modifier = cardModifier,
                            )
                        }
                        item { ShuffleCardsGroup(config, cardModifier) }
                    }
                }
            }
        }
    }
}

private val twoColumnMinWidth = 720.dp
private val sectionSpacing = 16.dp

// No top padding, since the heading above already has its own
private val contentPadding = PaddingValues(start = sectionSpacing, end = sectionSpacing, bottom = sectionSpacing)

/** Export, Copy and Delete for the open config. */
@Composable
private fun ConfigActionsMenu(onExport: () -> Unit, onCopy: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.p_more_options),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = FGAMenuContainerColor(),
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.battle_config_item_export)) },
                leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                onClick = {
                    expanded = false
                    onExport()
                },
            )

            DropdownMenuItem(
                text = { Text(stringResource(R.string.battle_config_item_copy)) },
                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                onClick = {
                    expanded = false
                    onCopy()
                },
            )

            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(R.string.battle_config_item_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

/** The only thing shown for a config without a name. Back leaves the editor. */
@Composable
private fun NameFirstCard(onSubmit: (String) -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = FGACardColors(),
    ) {
        PreferenceTextEditor(
            label = stringResource(R.string.p_battle_config_name),
            prefill = "",
            validate = { it.isNotBlank() },
            onSubmit = onSubmit,
            onCancel = onCancel,
            singleLine = true,
        )

        Text(
            stringResource(R.string.battle_config_name_first),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .padding(16.dp),
        )
    }
}

@Composable
private fun NameAndNotesCard(config: BattleConfigCore, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column {
            config.name.EditTextPreference(
                title = stringResource(R.string.p_battle_config_name),
                validate = { it.isNotBlank() },
                singleLine = true,
            )

            HorizontalDivider()

            val notesHint = stringResource(R.string.battle_config_notes_hint)

            config.notes.EditTextPreference(
                title = stringResource(R.string.p_battle_config_notes),
                summary = { it.ifBlank { notesHint } },
            )
        }
    }
}

@Composable
private fun CommandCard(
    config: BattleConfigCore,
    vm: BattleConfigScreenViewModel,
    navigate: (BattleConfigDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        SkillCommandGroup(
            config = config,
            vm = vm,
            openSkillMaker = { navigate(BattleConfigDestination.SkillMaker) },
        )
    }
}

/**
 * Materials, Spam, Server, Party and Raid side by side, with the card priority below them.
 */
@Composable
private fun SummaryCard(
    config: BattleConfigCore,
    vm: BattleConfigScreenViewModel,
    navigate: (BattleConfigDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(IntrinsicSize.Min),
            ) {
                config.materials.Materials(Modifier.weight(1f))

                VerticalDivider()

                val spam by config.spam.remember()
                val spamEnabled = remember(spam) {
                    spam.any { servant ->
                        servant.np.spam != SpamEnum.None ||
                            servant.skills.any { it.spam != SpamEnum.None }
                    }
                }

                ConfigSummaryCell(
                    label = stringResource(R.string.p_spam_spam),
                    onClick = { navigate(BattleConfigDestination.Spam) },
                    modifier = Modifier.weight(1f),
                ) {
                    ConfigSummaryValue(
                        stringResource(
                            if (spamEnabled) {
                                R.string.config_state_on
                            } else {
                                R.string.config_state_off
                            },
                        ),
                    )
                }

                VerticalDivider()

                ServerSelection(config, Modifier.weight(1f))

                VerticalDivider()

                PartySelection(config, Modifier.weight(1f))

                VerticalDivider()

                RaidDelay(config = config, modifier = Modifier.weight(1f))
            }

            HorizontalDivider()

            val cardPriority by vm.cardPriority.collectAsState(null)

            cardPriority?.let {
                Preference(
                    title = { Text(stringResource(R.string.p_battle_config_card_priority)) },
                    summary = { CardPrioritySummary(it) },
                    onClick = { navigate(BattleConfigDestination.CardPriority) },
                )
            }
        }
    }
}

private val CardScore.color: Color
    @Composable get() {
        return colorResource(getColorRes())
    }

@Composable
private fun CardPrioritySummary(cardPriority: CardPriorityPerWave) {
    Column(
        modifier = Modifier
            .padding(vertical = 5.dp),
    ) {
        cardPriority.forEachIndexed { wave, priorities ->
            Row(
                modifier = Modifier
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "W${wave + 1}: ",
                    modifier = Modifier
                        .padding(end = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    val priorityString = buildAnnotatedString {
                        priorities.forEachIndexed { index, it ->
                            if (index != 0) {
                                withStyle(
                                    style = SpanStyle(
                                        fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                                        fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
                                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                        letterSpacing = MaterialTheme.typography.bodyMedium.letterSpacing,
                                    ),
                                ) {
                                    append(",")
                                }
                                withStyle(
                                    style = SpanStyle(
                                        letterSpacing = 4.dp.toSp(),
                                    ),
                                ) {
                                    append(" ")
                                }
                            }
                            withStyle(
                                style = SpanStyle(
                                    fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                                    fontWeight = MaterialTheme.typography.bodyMedium.fontWeight,
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                    letterSpacing = MaterialTheme.typography.bodyMedium.letterSpacing,
                                    color = it.color,
                                    shadow = Shadow(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        offset = Offset(1f, 1f),
                                        blurRadius = 0f,
                                    ),
                                ),
                            ) {
                                append(it.toString())
                            }
                        }
                    }
                    Text(
                        text = priorityString,
                        modifier = Modifier.padding(horizontal = 5.dp),
                        textAlign = TextAlign.Justify,
                    )
                }
            }
        }
    }
}
