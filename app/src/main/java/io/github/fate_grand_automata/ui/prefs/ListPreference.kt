package io.github.fate_grand_automata.ui.prefs

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import io.github.fate_grand_automata.prefs.core.Pref
import io.github.fate_grand_automata.ui.VectorIcon
import io.github.fate_grand_automata.ui.dialog.FgaDialog
import io.github.fate_grand_automata.ui.dialog.singleChoiceList

@Composable
fun <T> listDialog(selected: T, onSelectedChange: (T) -> Unit, entries: Map<T, String>, title: String): FgaDialog {
    val dialog = FgaDialog()

    dialog.build {
        title(text = title)

        singleChoiceList(
            selected = selected,
            onSelectedChange = {
                onSelectedChange(it)
                hide()
            },
            items = entries.keys.toList(),
        ) {
            Text(entries[it] ?: "--")
        }
    }

    return dialog
}

@Composable
fun <T> Pref<T>.ListPreference(
    title: String,
    entries: Map<T, String>,
    modifier: Modifier = Modifier,
    summary: String = "",
    hint: String? = null,
    singleLineTitle: Boolean = false,
    icon: VectorIcon? = null,
    enabled: Boolean = true,
) {
    var selected by remember()

    val dialog = listDialog(
        selected = selected,
        onSelectedChange = { selected = it },
        entries = entries,
        title = title,
    )

    val value = entries[selected] ?: summary

    val summaryContent: (@Composable () -> Unit)? = when {
        // The value stands out from the explanation below it
        hint != null -> {
            {
                Column {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                    )

                    Text(text = hint, style = preferenceSummaryStyle)
                }
            }
        }

        value.isNotBlank() -> {
            { Text(text = value, style = preferenceSummaryStyle) }
        }

        else -> null
    }

    Preference(
        title = { PreferenceTitle(title, singleLineTitle, enabled) },
        summary = summaryContent?.let { { StatusWrapper(enabled, it) } },
        icon = icon,
        enabled = enabled,
        onClick = { dialog.show() },
        modifier = modifier,
    )
}
