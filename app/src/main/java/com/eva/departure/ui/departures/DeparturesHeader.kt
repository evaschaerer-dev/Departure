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
 * Dekorativer Kopfbereich mit Titel über dem Bild.
 *
 * Der Verlauf darüber ("Scrim") ist kein Zierrat: Ohne ihn hinge die
 * Lesbarkeit des Titels davon ab, welcher Bildausschnitt gerade zu sehen ist.
 * Mit dem Verlauf ist der untere Rand immer dunkel genug für weisse Schrift.
 */
@Composable
fun DeparturesHeader(
    modifier: Modifier = Modifier,
    // Standardwerte werden im Composable-Kontext ausgewertet, deshalb darf
    // hier stringResource stehen.
    title: String = stringResource(R.string.departures_title),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.hero_train),
            // null = rein dekorativ, Screenreader überspringen es.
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
