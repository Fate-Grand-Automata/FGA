package io.github.fate_grand_automata.ui

import android.content.res.Configuration
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.fate_grand_automata.R

/**
 * Pops the current screen, or null when there is nothing to go back to. `FgaApp` provides it
 * from the navigation back stack, so a screen gets a back arrow without having to know that it
 * is navigable. A screen that passes its own [Heading] `leading` overrides it.
 */
val LocalNavigateBack = compositionLocalOf<(() -> Unit)?> { null }

/**
 * The app-wide screen header. [leading] and [trailing] sit on the title's row, [subheading]
 * wraps below it. [leading] defaults to a back arrow wherever [LocalNavigateBack] is set.
 */
@Composable
fun Heading(
    text: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    subheading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val navigateBack = LocalNavigateBack.current
    val start = leading ?: navigateBack?.let { back ->
        @Composable {
            IconButton(onClick = back) {
                Icon(
                    Icons.AutoMirrored.Default.ArrowBack,
                    contentDescription = stringResource(R.string.navigate_back),
                )
            }
        }
    }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Column(
        modifier = modifier
            // Landscape phones are short, so the heading takes less of their height
            .padding(vertical = if (landscape) 4.dp else 16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                // An icon button brings its own touch padding, so the title needs less of its own.
                .padding(start = if (start != null) 4.dp else 16.dp, end = 4.dp),
        ) {
            start?.invoke()

            Text(
                text,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )

            trailing?.invoke()
        }

        if (subheading != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.Start),
                modifier = Modifier
                    .padding(
                        top = if (landscape) 7.dp else 16.dp,
                        start = 16.dp,
                        end = 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                subheading()
            }
        }
    }
}

@Composable
fun HeadingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: VectorIcon? = null,
    isDanger: Boolean = false,
) {
    Card(
        shape = CircleShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            contentColor = if (isDanger) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = modifier
            .animateContentSize(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(10.dp, 4.dp),
        ) {
            if (icon != null) {
                Icon(
                    icon.asPainter(),
                    contentDescription = "icon",
                    modifier = Modifier
                        .padding(end = 7.dp)
                        .size(20.dp),
                )
            }

            Text(
                text.uppercase(),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
