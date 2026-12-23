package io.github.fate_grand_automata.ui.prefs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.prefs.core.Pref
import io.github.fate_grand_automata.ui.DimmedIcon
import io.github.fate_grand_automata.ui.FGAListItemColors
import io.github.fate_grand_automata.ui.VectorIcon
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach

@Composable
fun <T> Pref<T>.remember(): MutableState<T> {
    // Starts with the stored value: code that reacts to it, like a reset of dependent prefs,
    // must never see the default before the flow catches up.
    val state = remember { mutableStateOf(get()) }

    LaunchedEffect(this) {
        asFlow()
            .onEach { state.value = it }
            .collect()
    }

    return remember(this) {
        object : MutableState<T> {
            override var value: T
                get() = state.value
                set(value) {
                    state.value = value
                    set(value)
                }

            override fun component1() = value
            override fun component2(): (T) -> Unit = { value = it }
        }
    }
}

/**
 * Text style of a preference's explanation.
 *
 * Android only wraps words like "auto-detection" at their hyphen when hyphenation is on,
 * and only hyphenates with the high-quality line breaker of [LineBreak.Paragraph].
 */
val preferenceSummaryStyle
    @Composable get() = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Paragraph, hyphens = Hyphens.Auto)

@Composable
fun Preference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String = "",
    singleLineTitle: Boolean = false,
    icon: VectorIcon? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Preference(
        title = { PreferenceTitle(title, singleLineTitle, enabled) },
        summary = if (summary.isNotBlank()) {
            {
                StatusWrapper(enabled) {
                    Text(text = summary, style = preferenceSummaryStyle)
                }
            }
        } else {
            null
        },
        icon = icon,
        enabled = enabled,
        onClick = onClick,
        trailing = trailing,
        modifier = modifier,
    )
}

@Composable
fun PreferenceTitle(title: String, singleLine: Boolean, enabled: Boolean) {
    StatusWrapper(enabled) {
        Text(text = title, maxLines = if (singleLine) 1 else Int.MAX_VALUE)
    }
}

@Composable
fun Preference(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    summary: @Composable (() -> Unit)? = null,
    icon: VectorIcon? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    StatusWrapper(enabled) {
        ListItem(
            supportingContent = summary,
            colors = FGAListItemColors(),
            leadingContent = icon?.let {
                {
                    DimmedIcon(
                        it,
                        contentDescription = "icon",
                        modifier = Modifier
                            .size(40.dp)
                            .padding(7.dp),
                    )
                }
            },
            modifier = modifier.clickable(
                enabled = onClick != null && enabled,
                onClick = { onClick?.invoke() },
            ),
            trailingContent = trailing,
            // The default top-aligns rows with long summaries, which leaves trailing switches off-center.
            verticalAlignment = Alignment.CenterVertically,
            content = title,
        )
    }
}

@Composable
fun StatusWrapper(enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        ) {
            content()
        }
    } else {
        content()
    }
}
