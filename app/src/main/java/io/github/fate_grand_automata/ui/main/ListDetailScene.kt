package io.github.fate_grand_automata.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

/**
 * Shows a list entry beside the detail entry opened from it, or beside [emptyDetail] while none
 * is open.
 *
 * The list keeps its place whether a detail is open or not, and the scene keeps the list's key,
 * so opening another detail only swaps the right pane.
 */
data class ListDetailScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    val listEntry: NavEntry<T>,
    val detailEntry: NavEntry<T>?,
    val emptyDetail: @Composable () -> Unit,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOfNotNull(listEntry, detailEntry)

    // Behaves like the list's tab, so switching to and from it fades like the other tabs
    override val metadata: Map<String, Any> = listEntry.metadata

    override val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .weight(0.4f),
            ) {
                listEntry.Content()
            }

            Box(
                modifier = Modifier
                    .weight(0.6f),
            ) {
                AnimatedContent(
                    targetState = detailEntry,
                    contentKey = { it?.contentKey },
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                ) { entry ->
                    if (entry != null) {
                        entry.Content()
                    } else {
                        emptyDetail()
                    }
                }
            }
        }
    }

    companion object {
        /** Marks an entry that can be shown in the left pane. */
        fun listPane() = metadata { put(ListKey, true) }

        /** Marks an entry that can be shown in the right pane, beside the list entry below it. */
        fun detailPane() = metadata { put(DetailKey, true) }
    }

    object ListKey : NavMetadataKey<Boolean>

    object DetailKey : NavMetadataKey<Boolean>
}

/**
 * Picks a [ListDetailScene] when the top of the back stack is a list entry, or a detail entry right
 * above one. Everything else, such as screens opened from the detail, gets the whole screen.
 */
class ListDetailSceneStrategy<T : Any>(private val emptyDetail: @Composable () -> Unit) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val last = entries.lastOrNull() ?: return null
        val belowLast = entries.getOrNull(entries.size - 2)

        val (listEntry, detailEntry) = when {
            last.isList() -> last to null
            last.metadata.contains(ListDetailScene.DetailKey) && belowLast?.isList() == true -> belowLast to last
            else -> return null
        }

        return ListDetailScene(
            key = listEntry.contentKey,
            // Back closes the detail, or leaves the list when no detail is open
            previousEntries = entries.dropLast(1),
            listEntry = listEntry,
            detailEntry = detailEntry,
            emptyDetail = emptyDetail,
        )
    }

    private fun NavEntry<T>.isList() = metadata.contains(ListDetailScene.ListKey)
}
