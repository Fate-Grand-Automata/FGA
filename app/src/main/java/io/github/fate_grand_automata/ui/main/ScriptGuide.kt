package io.github.fate_grand_automata.ui.main

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R

/** A script FGA can run, the FGO screen that starts it and its page in the wiki. */
private class ScriptGuide(@StringRes val name: Int, @StringRes val screen: Int, val wikiPage: String)

private class ScriptGroup(@StringRes val title: Int, val scripts: List<ScriptGuide>)

private val scriptGroups = listOf(
    ScriptGroup(
        R.string.script_group_quests,
        listOf(
            ScriptGuide(R.string.p_script_mode_battle, R.string.script_battle_screen, "Battle"),
            ScriptGuide(
                R.string.p_script_mode_support_image_maker,
                R.string.script_support_image_maker_screen,
                "Support-Image-Maker",
            ),
        ),
    ),
    ScriptGroup(
        R.string.script_group_enhancement,
        listOf(
            ScriptGuide(
                R.string.servant_enhancement,
                R.string.script_servant_enhancement_screen,
                "Servant-Enhancement",
            ),
            ScriptGuide(
                R.string.script_skill_enhancement,
                R.string.script_skill_enhancement_screen,
                "Skill-Enhancement",
            ),
        ),
    ),
    ScriptGroup(
        R.string.script_group_summon,
        listOf(
            ScriptGuide(
                R.string.script_friend_point_summon,
                R.string.script_friend_point_summon_screen,
                "Friend-Point-Summon",
            ),
        ),
    ),
    ScriptGroup(
        R.string.script_group_lottery_events,
        listOf(
            ScriptGuide(R.string.p_script_mode_lottery, R.string.script_lottery_screen, "Lottery"),
            ScriptGuide(R.string.p_script_mode_gift_box, R.string.script_gift_box_screen, "Gift-Box"),
        ),
    ),
)

/**
 * The scripts FGA can run, grouped, as tiles that open their wiki page. Wider screens get more
 * columns, and the tiles in a row share the height of the tallest one.
 *
 * @param header shown above the groups, scrolling with them
 */
@Composable
fun ScriptGuideGrid(
    openWikiPage: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val spacing = 10.dp

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        header?.invoke()

        BoxWithConstraints {
            val columns = ((maxWidth + spacing) / (minTileWidth + spacing)).toInt().coerceAtLeast(1)

            Column(
                verticalArrangement = Arrangement.spacedBy(spacing),
            ) {
                scriptGroups.forEach { group ->
                    Text(
                        stringResource(group.title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp, top = 6.dp),
                    )

                    group.scripts.chunked(columns).forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            modifier = Modifier
                                .height(IntrinsicSize.Min),
                        ) {
                            row.forEach { script ->
                                ScriptTile(
                                    script = script,
                                    onClick = { openWikiPage(script.wikiPage) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }

                            // Keeps the last row's tiles as wide as the others
                            repeat(columns - row.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

private val minTileWidth = 160.dp

/** The instruction above [ScriptGuideGrid]. */
@Composable
fun ScriptGuideIntro(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.home_scripts_title),
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier,
    )
}

@Composable
private fun ScriptTile(script: ScriptGuide, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f),
            ) {
                Text(
                    stringResource(script.name),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    stringResource(script.screen),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            // Tapping opens the script's guide, it doesn't start the script
            Icon(
                Icons.AutoMirrored.Default.MenuBook,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp),
            )
        }
    }
}
