package com.eva.departure.ui.departures

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eva.departure.R
import com.eva.departure.ui.theme.DepartureTheme

/**
 * Decorative header with the title over the image.
 *
 * The gradient on top ("scrim") is not decoration: without it, the title's
 * legibility would depend on which part of the image is visible. With the
 * gradient the bottom edge is always dark enough for white text.
 */
@Composable
fun DeparturesHeader(
    modifier: Modifier = Modifier,
    // Default values are evaluated in the composable context, so
    // stringResource is allowed here.
    title: String = stringResource(R.string.departures_title),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.hero_train),
            // null = purely decorative, screen readers skip it.
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                    ),
                ),
        )

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeparturesHeaderPreview() {
    DepartureTheme {
        DeparturesHeader()
    }
}
