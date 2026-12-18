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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.ui.main.TopLevelDestination

/** A tab's main button, such as Start Service or New config. */
data class TabAction(
    val label: String,
    val icon: VectorIcon,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: () -> Unit,
)

/**
 * Collects the [TabAction] of the tab on screen, so the navigation rail can show it on wide
 * screens instead of the tab floating it over its content.
 */
class TabActionSlot {
    // While switching tabs both are composed, so the outgoing tab's button stays registered until it's gone
    private val registered = mutableStateListOf<Registration>()

    private class Registration(val owner: Any, val tab: TopLevelDestination, val action: TabAction)

    /** The main button of [tab], or null if it has none. */
    fun actionOf(tab: TopLevelDestination): TabAction? = registered.lastOrNull { it.tab == tab }?.action

    fun register(owner: Any, tab: TopLevelDestination, action: TabAction) {
        val registration = Registration(owner, tab, action)
        val index = registered.indexOfFirst { it.owner === owner }

        if (index >= 0) {
            registered[index] = registration
        } else {
            registered += registration
        }
    }

    fun unregister(owner: Any) {
        registered.removeAll { it.owner === owner }
    }
}

/** Set on wide screens, where the navigation rail shows the tabs' main buttons. */
val LocalTabActionSlot = staticCompositionLocalOf<TabActionSlot?> { null }

/** Whether [TabActionButton] floats over the tab, so its content needs room to scroll out from under it. */
val isTabActionFloating: Boolean
    @Composable get() = LocalTabActionSlot.current == null

/** Bottom padding that lets a list's last items scroll out from under a floating button. */
val floatingButtonClearance = 88.dp

/** Bottom padding for a tab's content, with room for [TabActionButton] while it floats. */
val tabActionClearance: Dp
    @Composable get() = if (isTabActionFloating) floatingButtonClearance else 16.dp

/**
 * Shows [action] in the navigation rail on wide screens, or floating at the bottom end of the
 * surrounding box otherwise.
 *
 * @param tab the tab showing this button, which the rail shows it for
 * @param extended shows the label beside the icon while floating, instead of just the icon
 * @param floatingVisible hides the floating button, such as while selecting items; the rail keeps it
 */
@Composable
fun BoxScope.TabActionButton(
    tab: TopLevelDestination,
    action: TabAction,
    extended: Boolean = false,
    floatingVisible: Boolean = true,
) {
    val slot = LocalTabActionSlot.current

    if (slot != null) {
        val owner = remember { Any() }

        SideEffect { slot.register(owner, tab, action) }

        DisposableEffect(slot) {
            onDispose { slot.unregister(owner) }
        }

        return
    }

    AnimatedVisibility(
        visible = floatingVisible,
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
            TabActionFab(action)
        }
    }
}

/** [action] as a round button with only its icon. */
@Composable
fun TabActionFab(action: TabAction) {
    FloatingActionButton(
        onClick = action.onClick,
        containerColor = action.containerColor,
        contentColor = action.contentColor,
    ) {
        Icon(action.icon.asPainter(), contentDescription = action.label)
    }
}
