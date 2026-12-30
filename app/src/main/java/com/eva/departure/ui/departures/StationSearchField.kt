package com.eva.departure.ui.departures

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.departure.R
import com.eva.departure.ui.theme.DepartureTheme

/**
 * Looks like a search field but is a button: tapping opens the search
 * screen. Typing only happens there – so the board has no keyboard and no
 * suggestion list covering the departures any more.
 *
 * On the right, inside the field, sits the location icon. The field is
 * split into two click areas side by side instead of nesting one inside the
 * other: that way a tap on the icon never also opens the search, and
 * TalkBack announces two separate buttons.
 */
@Composable
fun StationSearchBar(
    station: String,
    isLocating: Boolean,
    onClick: () -> Unit,
    onLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The Surface rounds the corners and clips the content – so the ripple
    // on tap also stays within the shape.
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    // Takes everything except the icon on the right.
                    .weight(1f)
                    // onClickLabel: TalkBack says "Double-tap to search stop"
                    // instead of just "Double-tap to activate".
                    .clickable(
                        onClickLabel = stringResource(R.string.open_search),
                        role = Role.Button,
                        onClick = onClick,
                    )
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    // Purely decorative: the onClickLabel says what the button does.
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(modifier = Modifier.padding(start = 16.dp)) {
                    Text(
                        text = stringResource(R.string.station_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = station,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            LocationButton(
                isLocating = isLocating,
                onClick = onLocationClick,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

/** Location icon; while locating, a spinner takes its place. */
@Composable
private fun LocationButton(
    isLocating: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        // Prevent a second location request while one is running.
        enabled = !isLocating,
        modifier = modifier,
    ) {
        if (isLocating) {
            // Without text next to it, the spinner needs its own description,
            // otherwise TalkBack says nothing about what is going on.
            val description = stringResource(R.string.locating)
            Box(Modifier.semantics { contentDescription = description }) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
            }
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_my_location),
                contentDescription = stringResource(R.string.use_location),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StationSearchBarPreview() {
    DepartureTheme {
        StationSearchBar(
            station = "Bern",
            isLocating = false,
            onClick = {},
            onLocationClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StationSearchBarLocatingPreview() {
    DepartureTheme {
        StationSearchBar(
            station = "Bern",
            isLocating = true,
            onClick = {},
            onLocationClick = {},
        )
    }
}
