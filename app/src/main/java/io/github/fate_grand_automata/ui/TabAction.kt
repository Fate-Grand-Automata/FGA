package io.github.fate_grand_automata.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A tab's main button, such as Start Service or New config. */
data class TabAction(
    val label: String,
    val icon: VectorIcon,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit,
)

/** Bottom padding that lets a list's last items scroll out from under a floating button. */
val floatingButtonClearance = 88.dp

/**
 * Shows [action] floating at the bottom end of the surrounding box.
 *
 * @param extended shows the label beside the icon, instead of just the icon
 * @param visible hides the button, such as while selecting items
 */
@Composable
fun BoxScope.TabActionButton(action: TabAction, extended: Boolean = false, visible: Boolean = true) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(),
        exit = scaleOut(),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(16.dp),
    ) {
        if (extended) {
            ExtendedFloatingActionButton(
                text = { Text(action.label) },
                icon = { Icon(action.icon.asPainter(), contentDescription = null) },
                onClick = action.onClick,
                containerColor = action.containerColor,
                contentColor = action.contentColor,
            )
        } else {
            FloatingActionButton(
                onClick = action.onClick,
                containerColor = action.containerColor,
                contentColor = action.contentColor,
            ) {
                Icon(action.icon.asPainter(), contentDescription = action.label)
            }
        }
    }
}
