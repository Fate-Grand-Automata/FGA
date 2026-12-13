package io.github.fate_grand_automata.ui.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R

/**
 * Something FGA needs before the service can start.
 *
 * @param hint shown when [action] alone doesn't explain what to do.
 * @param action the button that fixes the step, or null when the user has to fix it elsewhere.
 */
class SetupStep(val title: String, val done: Boolean, val hint: String? = null, val action: SetupAction? = null)

class SetupAction(val label: String, val onClick: () -> Unit)

/** Lists the [SetupStep]s that aren't done yet, so the user sees them before tapping Start Service. */
@Composable
fun SetupChecklist(steps: List<SetupStep>, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 8.dp),
        ) {
            Text(
                stringResource(R.string.setup_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            steps.filterNot { it.done }.forEach { SetupStepRow(it) }
        }
    }
}

@Composable
private fun SetupStepRow(step: SetupStep) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = 16.dp, end = 8.dp),
    ) {
        Icon(
            Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = colorResource(R.color.colorBusterResist),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(step.title, style = MaterialTheme.typography.bodyLarge)

            if (step.hint != null) {
                Text(step.hint, style = MaterialTheme.typography.bodyMedium)
            }
        }

        if (step.action != null) {
            TextButton(onClick = step.action.onClick) {
                Text(step.action.label)
            }
        }
    }
}
