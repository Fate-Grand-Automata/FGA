package io.github.fate_grand_automata.ui.settings

import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardDefaults.cardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.GameAreaMode
import io.github.fate_grand_automata.prefs.core.Pref
import io.github.fate_grand_automata.prefs.core.PrefsCore
import io.github.fate_grand_automata.root.SuperUser
import io.github.fate_grand_automata.shizuku.SHIZUKU_PERMISSION_REQUEST_CODE
import io.github.fate_grand_automata.ui.Stepper
import io.github.fate_grand_automata.ui.icon
import io.github.fate_grand_automata.ui.prefs.LanguagePref
import io.github.fate_grand_automata.ui.prefs.ListPreference
import io.github.fate_grand_automata.ui.prefs.Preference
import io.github.fate_grand_automata.ui.prefs.SwitchPreference
import io.github.fate_grand_automata.ui.prefs.remember
import io.github.fate_grand_automata.util.stringRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

fun SettingsEntries.advancedGroup(prefs: PrefsCore, goToFineTune: () -> Unit) {
    item {
        remember { LanguagePref() }.ListPreference(
            title = stringResource(R.string.p_app_language),
            hint = stringResource(R.string.p_app_language_summary),
            icon = icon(Icons.Default.Language),
            entries = LanguagePref.availableLanguages(),
        )
    }

    item {
        Preference(
            title = stringResource(R.string.p_fine_tune),
            summary = stringResource(R.string.p_fine_tune_summary),
            icon = icon(R.drawable.ic_tune),
            onClick = goToFineTune,
        )
    }

    item {
        prefs.debugMode.SwitchPreference(
            title = stringResource(R.string.p_debug_mode),
            summary = stringResource(R.string.p_debug_mode_summary),
            icon = icon(R.drawable.ic_bug),
        )
    }

    item {
        val rootForScreenshots by prefs.useRootForScreenshots.remember()
        val useShizuku by prefs.useShizuku.remember()

        val enabled = when {
            useShizuku -> true

            rootForScreenshots -> false

            // MediaProjection recording only works before Android 13
            else -> android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        }
        if (!enabled) {
            prefs.recordScreen.resetToDefault()
        }
        prefs.recordScreen.SwitchPreference(
            title = stringResource(R.string.p_record_screen),
            summary = stringResource(R.string.p_record_screen_summary),
            icon = icon(R.drawable.ic_video),
            enabled = enabled,
        )
    }

    item {
        RootForScreenshots(prefs.useRootForScreenshots)
    }

    item {
        UseShizuku(prefs.useShizuku)
    }

    item {
        prefs.autoStartService.SwitchPreference(
            title = stringResource(R.string.p_auto_start_service),
            summary = stringResource(R.string.p_auto_start_service_summary),
            icon = icon(R.drawable.ic_launch),
        )
    }

    item(
        below = {
            val gameAreaMode by prefs.gameAreaMode.remember()

            AnimatedVisibility(gameAreaMode == GameAreaMode.Custom) {
                Card(
                    modifier = Modifier.padding(5.dp),
                    elevation = cardElevation(5.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier.scale(0.9f),
                    ) {
                        prefs.gameOffsetLeft.customOffset(stringResource(R.string.p_game_area_custom_left))
                        prefs.gameOffsetRight.customOffset(stringResource(R.string.p_game_area_custom_right))
                        prefs.gameOffsetTop.customOffset(stringResource(R.string.p_game_area_custom_top))
                        prefs.gameOffsetBottom.customOffset(stringResource(R.string.p_game_area_custom_bottom))
                    }
                }
            }
        },
    ) {
        prefs.gameAreaMode.ListPreference(
            title = stringResource(R.string.p_game_area_mode),
            hint = stringResource(R.string.p_game_area_mode_summary),
            icon = icon(Icons.Default.Fullscreen),
            entries = GameAreaMode.entries
                .associateWith { stringResource(it.stringRes) },
        )
    }

    item {
        prefs.stageCounterNew.SwitchPreference(
            title = stringResource(R.string.p_thresholded_stage_counter),
            summary = stringResource(R.string.p_thresholded_stage_counter_summary),
            icon = icon(R.drawable.ic_counter),
        )
    }

    item {
        prefs.checkForUpdates.SwitchPreference(
            title = stringResource(R.string.p_check_for_updates),
            summary = stringResource(R.string.p_check_for_updates_summary),
            icon = icon(Icons.Default.SystemUpdate),
        )
    }
}

@Composable
private fun Pref<Int>.customOffset(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        var value by remember()

        Text(text)
        Stepper(
            value = value,
            onValueChange = { value = it },
            valueRange = 0..999,
        )
    }
}

private fun hasRootAccess() = try {
    SuperUser().close()
    true
} catch (e: Exception) {
    false
}

@Composable
private fun RootForScreenshots(pref: Pref<Boolean>) {
    var state by pref.remember()
    var enabled by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val action: (Boolean) -> Unit = { enable ->
        error = false

        if (!enable) {
            state = false
        } else {
            // Asking for root waits until the user answers the root manager's prompt
            enabled = false

            scope.launch {
                try {
                    if (withContext(Dispatchers.IO) { hasRootAccess() }) {
                        state = true
                    } else {
                        error = true
                    }
                } finally {
                    enabled = true
                }
            }
        }
    }

    PermissionSwitch(
        title = stringResource(R.string.p_root_screenshot),
        summary = stringResource(if (error) R.string.root_failed else R.string.p_root_screenshot_summary),
        checked = state,
        onCheckedChange = action,
        enabled = enabled,
    )
}

/**
 * Only turns on once Shizuku is running and has granted FGA its permission, asking for it if
 * necessary.
 */
@Composable
private fun UseShizuku(pref: Pref<Boolean>) {
    var state by pref.remember()
    var errorRes: Int? by remember { mutableStateOf(null) }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    state = true
                } else {
                    errorRes = R.string.shizuku_permission_denied
                }
            }
        }

        Shizuku.addRequestPermissionResultListener(listener)
        onDispose { Shizuku.removeRequestPermissionResultListener(listener) }
    }

    val action: (Boolean) -> Unit = { enable ->
        errorRes = null

        when {
            !enable -> state = false
            !Shizuku.pingBinder() -> errorRes = R.string.shizuku_not_running
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> state = true
            else -> Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
        }
    }

    PermissionSwitch(
        title = stringResource(R.string.p_use_shizuku),
        summary = stringResource(errorRes ?: R.string.p_use_shizuku_summary),
        checked = state,
        onCheckedChange = action,
    )
}

/**
 * A switch for a setting that needs a permission first. Unlike [SwitchPreference], it leaves
 * saving the new value to [onCheckedChange], which can refuse it.
 */
@Composable
private fun PermissionSwitch(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Preference(
        title = title,
        summary = summary,
        icon = icon(R.drawable.ic_key),
        enabled = enabled,
        onClick = { onCheckedChange(!checked) },
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}
