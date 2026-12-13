package io.github.fate_grand_automata.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.ui.Tabbed
import io.github.fate_grand_automata.util.OpenDocTreePersistable
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel(), navigateToFineTune: () -> Unit) {
    val pickDirectory = rememberLauncherForActivityResult(OpenDocTreePersistable()) {
        vm.pickedDirectory(it)
    }

    Tabbed(
        items = SettingsTab.entries.toList(),
        heading = { Text(stringResource(it.stringRes)) },
        content = {
            val scrollState = rememberScrollState()
            val entries = SettingsEntries()
                .apply {
                    when (it) {
                        SettingsTab.Battle -> battleGroup(vm.prefsCore)
                        SettingsTab.Storage -> storageGroup(vm, onPickDirectory = { pickDirectory.launch(Uri.EMPTY) })
                        SettingsTab.Advanced -> advancedGroup(vm.prefsCore, goToFineTune = navigateToFineTune)
                    }
                }
                .entries

            Box {
                SettingsGrid(
                    entries = entries,
                    state = scrollState,
                )

                ScrollDownButton(
                    scrollState = scrollState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                )
            }
        },
        modifier = Modifier
            .fillMaxSize(),
    )
}

/**
 * Shows that the list continues below what fits on the screen, and scrolls down when tapped.
 */
@Composable
private fun ScrollDownButton(scrollState: ScrollState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = scrollState.canScrollForward,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        SmallFloatingActionButton(
            onClick = {
                scope.launch {
                    scrollState.animateScrollBy(scrollState.viewportSize * 0.8f)
                }
            },
            modifier = Modifier
                .size(32.dp),
        ) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(R.string.scroll_down),
                modifier = Modifier
                    .size(20.dp),
            )
        }
    }
}

private enum class SettingsTab {
    Battle,
    Storage,
    Advanced,
    ;

    val stringRes
        get() = when (this) {
            Battle -> R.string.p_script_mode_battle
            Storage -> R.string.p_storage
            Advanced -> R.string.p_advanced
        }
}
