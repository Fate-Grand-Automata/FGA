package io.github.fate_grand_automata.ui.prefs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.sp
import io.github.fate_grand_automata.R
import io.github.fate_grand_automata.prefs.core.Pref
import io.github.fate_grand_automata.ui.VectorIcon

/**
 * A text field that takes focus when shown.
 *
 * @param singleLine true for one line that Enter or leaving the field saves and Back cancels;
 * false for several lines with cancel and save buttons
 */
@Composable
fun PreferenceTextEditor(
    label: String,
    prefill: String,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    validate: (String) -> Boolean = { true },
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = false,
) {
    var textFieldValue by remember(prefill) {
        mutableStateOf(
            TextFieldValue(
                prefill,
                selection = TextRange(prefill.length),
            ),
        )
    }
    val valid = remember(textFieldValue) { validate(textFieldValue.text) }

    val focusRequester = remember { FocusRequester() }
    var hadFocus by remember { mutableStateOf(false) }

    // A single-line field also loses focus when it closes, which mustn't save again or undo a cancel
    var finished by remember { mutableStateOf(false) }

    fun submit() {
        if (valid && !finished) {
            // A multi-line field stays open when onSubmit rejects the text, so it can be submitted again
            finished = singleLine
            onSubmit(textFieldValue.text)
        }
    }

    fun cancel() {
        finished = true
        onCancel()
    }

    BackHandler(enabled = singleLine, onBack = ::cancel)

    TextField(
        value = textFieldValue,
        onValueChange = { textFieldValue = it },
        label = { Text(label, color = MaterialTheme.colorScheme.onBackground.copy(0.8f)) },
        modifier = modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .onFocusChanged { focus ->
                // The field starts out unfocused, so only a focus it had before counts as leaving it
                if (focus.isFocused) {
                    hadFocus = true
                } else if (hadFocus && singleLine) {
                    submit()
                }
            },
        isError = !valid,
        singleLine = singleLine,
        keyboardOptions = if (singleLine) keyboardOptions.copy(imeAction = ImeAction.Done) else keyboardOptions,
        textStyle = TextStyle(MaterialTheme.colorScheme.onBackground, fontSize = 16.sp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        keyboardActions = KeyboardActions(
            onDone = { submit() },
        ),
        trailingIcon = if (singleLine) {
            null
        } else {
            {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = ::cancel,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(android.R.string.cancel),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }

                    IconButton(
                        onClick = ::submit,
                        enabled = valid,
                    ) {
                        StatusWrapper(enabled = valid) {
                            Icon(
                                rememberVectorPainter(Icons.Default.Check),
                                contentDescription = stringResource(android.R.string.ok),
                            )
                        }
                    }
                }
            }
        },
    )

    SideEffect {
        focusRequester.requestFocus()
    }
}

@Composable
fun Pref<String>.EditTextPreference(
    title: String,
    modifier: Modifier = Modifier,
    singleLineTitle: Boolean = false,
    singleLine: Boolean = false,
    icon: VectorIcon? = null,
    enabled: Boolean = true,
    summary: (String) -> String = { it },
    validate: (String) -> Boolean = { true },
) {
    var state by remember()
    var editing by remember { mutableStateOf(false) }

    if (editing) {
        PreferenceTextEditor(
            label = title,
            prefill = state,
            validate = validate,
            onSubmit = {
                state = it
                editing = false
            },
            onCancel = { editing = false },
            singleLine = singleLine,
            modifier = modifier,
        )
    } else {
        /*
         * The String overload of Preference fixes its summary at bodySmall; here the summary is
         * the value itself, so it gets the same weight as a dropdown's selected value.
         */
        val summaryText = summary(state)

        Preference(
            title = {
                StatusWrapper(enabled) {
                    Text(text = title, maxLines = if (singleLineTitle) 1 else Int.MAX_VALUE)
                }
            },
            summary = if (summaryText.isNotBlank()) {
                {
                    StatusWrapper(enabled) {
                        Text(text = summaryText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                null
            },
            icon = icon,
            enabled = enabled,
            onClick = { editing = true },
            modifier = modifier,
            trailing = {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = null,
                    tint = LocalContentColor.current.copy(alpha = 0.6f),
                )
            },
        )
    }
}
