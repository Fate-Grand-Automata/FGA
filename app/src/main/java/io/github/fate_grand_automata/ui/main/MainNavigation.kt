package io.github.fate_grand_automata.ui.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.TabActionFab
import io.github.fate_grand_automata.ui.TabActionSlot
import io.github.fate_grand_automata.ui.VectorIcon
import io.github.fate_grand_automata.ui.icon

/** The screens reachable from the navigation bar, in the order it shows them. */
enum class TopLevelDestination(val route: Route, @StringRes val label: Int, val icon: VectorIcon) {
    Home(Route.Home, R.string.nav_home, icon(Icons.Default.Home)),
    BattleConfigs(Route.BattleConfigList, R.string.p_battle_config, icon(R.drawable.ic_formation)),
    Settings(Route.Settings, R.string.settings, icon(Icons.Default.Settings)),
    Help(Route.Help, R.string.help, icon(Icons.AutoMirrored.Default.Help)),
    ;

    companion object {
        fun of(route: Route?) = entries.firstOrNull { it.route == route }
    }
}

/** The navigation bar for narrow screens, shown below the content. */
@Composable
fun MainNavigationBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    // Every label takes as many lines as the longest one, so a label that wraps doesn't push its icon above the others
    var labelLines by remember { mutableIntStateOf(1) }

    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon.asPainter(), contentDescription = null) },
                label = {
                    NavigationLabel(
                        destination,
                        minLines = labelLines,
                        onLineCount = { labelLines = maxOf(labelLines, it) },
                    )
                },
            )
        }
    }
}

/**
 * The navigation rail for wide screens, shown beside the content.
 *
 * @param tabActions holds the tabs' main buttons; the selected tab's, such as Start Service, is
 * shown at the bottom where the thumb reaches it
 */
@Composable
fun MainNavigationRail(
    selected: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
    tabActions: TabActionSlot,
) {
    NavigationRail {
        // Scrolls on landscape phones too short for the destinations and the button
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight),
            ) {
                Spacer(Modifier.weight(1f))

                TopLevelDestination.entries.forEach { destination ->
                    NavigationRailItem(
                        selected = destination == selected,
                        onClick = { onSelect(destination) },
                        icon = { Icon(destination.icon.asPainter(), contentDescription = null) },
                        label = {
                            NavigationLabel(
                                destination,
                                modifier = Modifier
                                    .widthIn(max = railLabelMaxWidth),
                            )
                        },
                    )
                }

                Spacer(Modifier.weight(1f))

                // Keeps its space on every tab, so the destinations don't move when switching tabs
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(vertical = 16.dp)
                        .size(56.dp),
                ) {
                    tabActions.actionOf(selected)?.let { TabActionFab(it) }
                }
            }
        }
    }
}

@Composable
private fun NavigationLabel(
    destination: TopLevelDestination,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    onLineCount: (Int) -> Unit = {},
) {
    Text(
        stringResource(destination.label),
        minLines = minLines,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        // Even line lengths, and no breaks inside a Japanese or Korean phrase
        style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading),
        onTextLayout = { onLineCount(it.lineCount) },
        modifier = modifier,
    )
}

// Long labels, like "Battle Configs", wrap instead of widening the rail beyond its 80dp
private val railLabelMaxWidth = 78.dp
