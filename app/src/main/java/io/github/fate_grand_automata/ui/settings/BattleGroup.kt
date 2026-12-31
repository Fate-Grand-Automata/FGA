package io.github.fate_grand_automata.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NoAccounts
import androidx.compose.material.icons.filled.Public
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.scripts.enums.GameServers
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.ListPreference
import io.github.fate_grand_automata.ui.prefs.SwitchPreference
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.util.stringRes

fun SettingsEntries.battleGroup(prefs: PrefsCore) {
    item {
        prefs.gameServerRaw.ListPreference(
            title = stringResource(R.string.p_game_server),
            hint = stringResource(R.string.p_game_server_summary),
            icon = icon(Icons.Default.Public),
            entries =
            mapOf(PrefsCore.GAME_SERVER_AUTO_DETECT to stringResource(R.string.p_game_server_auto_detect))
                .plus(
                    GameServers.values.associate {
                        it.serialize() to stringResource(it.stringRes)
                    },
                ),
        )
    }

    item {
        prefs.storySkip.SwitchPreference(
            title = stringResource(R.string.p_story_skip),
            summary = stringResource(R.string.p_story_skip_summary),
            icon = icon(Icons.Default.FastForward),
        )
    }

    item {
        prefs.withdrawEnabled.SwitchPreference(
            title = stringResource(R.string.p_enable_withdraw),
            summary = stringResource(R.string.p_enable_withdraw_summary),
            icon = icon(R.drawable.ic_exit_run),
        )
    }

    item {
        prefs.stopOnCEGet.SwitchPreference(
            title = stringResource(R.string.p_stop_on_ce_get),
            summary = stringResource(R.string.p_stop_on_ce_get_summary),
            icon = icon(R.drawable.ic_card),
        )
    }

    item {
        prefs.stopOnFirstClearRewards.SwitchPreference(
            title = stringResource(R.string.p_stop_on_first_clear_rewards),
            summary = stringResource(R.string.p_stop_on_first_clear_rewards_summary),
            icon = icon(R.drawable.ic_gift),
        )
    }

    item {
        prefs.stopOnBondLevelUp.SwitchPreference(
            title = stringResource(R.string.p_stop_on_bond_level_up),
            summary = stringResource(R.string.p_stop_on_bond_level_up_summary),
            icon = icon(Icons.Default.FavoriteBorder),
        )
    }

    item(
        // Only changes the drop screenshots, so it's indented below them and hidden while they're off
        below = {
            val screenshotDrops by prefs.screenshotDrops.remember()

            AnimatedVisibility(screenshotDrops) {
                prefs.screenshotDropsUnmodified.SwitchPreference(
                    title = stringResource(R.string.p_screenshot_drops_unmodified),
                    summary = stringResource(R.string.p_screenshot_drops_unmodified_summary),
                    icon = icon(Icons.Default.CropFree),
                    modifier = Modifier
                        .padding(start = 40.dp),
                )
            }
        },
    ) {
        prefs.screenshotDrops.SwitchPreference(
            title = stringResource(R.string.p_screenshot_drops),
            summary = stringResource(R.string.p_screenshot_drops_summary),
            icon = icon(Icons.Default.Inventory2),
        )
    }

    item {
        prefs.screenshotBond.SwitchPreference(
            title = stringResource(R.string.p_screenshot_bond),
            summary = stringResource(R.string.p_screenshot_bond_summary),
            icon = icon(Icons.Default.FavoriteBorder),
        )
    }

    item {
        prefs.hideSQInAPResources.SwitchPreference(
            title = stringResource(R.string.p_hide_sq_in_resource),
            summary = stringResource(R.string.p_hide_sq_in_resource_summary),
            icon = icon(R.drawable.ic_apple),
        )
    }

    item {
        prefs.skipServantFaceCardCheck.SwitchPreference(
            title = stringResource(R.string.p_skip_servant_face_checks),
            summary = stringResource(R.string.p_skip_servant_face_checks_summary),
            icon = icon(Icons.Default.NoAccounts),
        )
    }

    item {
        prefs.treatSupportLikeOwnServant.SwitchPreference(
            title = stringResource(R.string.p_treat_support_like_own_servant),
            summary = stringResource(R.string.p_treat_support_like_own_servant_summary),
            icon = icon(R.drawable.ic_biceps),
        )
    }
}
