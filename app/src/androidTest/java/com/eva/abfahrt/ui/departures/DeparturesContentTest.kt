package com.eva.abfahrt.ui.departures

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eva.abfahrt.R
import com.eva.abfahrt.domain.Departure
import com.eva.abfahrt.ui.theme.AbfahrtTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * UI-Test des zustandslosen [DeparturesContent]: Was zeigt die Tafel, wenn sie
 * live bzw. aus dem Cache kommt?
 *
 * Die erwarteten Texte kommen aus den Ressourcen statt als Literal – so läuft
 * der Test in jeder Gerätesprache.
 */
@RunWith(AndroidJUnit4::class)
class DeparturesContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val cachedAt = Instant.parse("2026-12-26T07:55:00Z")

    /** Wie in der App: HH:mm in der Zeitzone des Geräts. */
    private val expectedOfflineText = context.getString(
        R.string.offline_since,
        DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(cachedAt),
    )

    private val departure = Departure(
        id = "015458",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.parse("2026-12-26T08:20:00Z"),
    )

    private fun show(content: DeparturesUiState.Content) {
        composeRule.setContent {
            AbfahrtTheme {
                DeparturesContent(content = content, onRetry = {})
            }
        }
    }

    @Test
    fun offlineBoardShowsHintAndDepartures() {
        show(DeparturesUiState.Content.Success(listOf(departure), cachedAt = cachedAt))

        composeRule.onNodeWithText(expectedOfflineText).assertIsDisplayed()
        // Der Hinweis darf die Tafel nicht verdrängen.
        composeRule.onNodeWithText("Thun").assertIsDisplayed()
    }

    @Test
    fun liveBoardShowsNoOfflineHint() {
        show(DeparturesUiState.Content.Success(listOf(departure)))

        composeRule.onNodeWithText(expectedOfflineText).assertDoesNotExist()
        composeRule.onNodeWithText("Thun").assertIsDisplayed()
    }

    @Test
    fun emptyOfflineBoardExplainsWhy() {
        show(DeparturesUiState.Content.Success(emptyList(), cachedAt = cachedAt))

        composeRule.onNodeWithText(expectedOfflineText).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.departures_empty)).assertIsDisplayed()
    }
}
