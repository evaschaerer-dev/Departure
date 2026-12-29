package com.eva.departure.ui.departures

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eva.departure.R
import com.eva.departure.domain.Departure
import com.eva.departure.domain.TransportMode
import com.eva.departure.ui.theme.DepartureTheme
import org.junit.Assert.assertEquals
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

    private fun show(
        content: DeparturesUiState.Content,
        onRefresh: () -> Unit = {},
    ) {
        composeRule.setContent {
            DepartureTheme {
                DeparturesContent(
                    content = content,
                    onRetry = {},
                    isRefreshing = false,
                    onRefresh = onRefresh,
                    onDepartureClick = {},
                )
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

    @Test
    fun labelsThePlatformByTransportMode() {
        val train = departure.copy(id = "train", platform = "7")
        val bus = departure.copy(
            id = "bus",
            line = "B 20",
            destination = "Bern, Länggasse",
            platform = "F",
            mode = TransportMode.Bus,
        )
        show(DeparturesUiState.Content.Success(listOf(train, bus)))

        composeRule.onNodeWithText(context.getString(R.string.platform_train, "7")).assertIsDisplayed()
        composeRule.onNodeWithText(context.getString(R.string.platform_bus_tram, "F")).assertIsDisplayed()
    }

    @Test
    fun swipingDownOnTheBoardRefreshes() {
        var refreshes = 0
        show(DeparturesUiState.Content.Success(listOf(departure)), onRefresh = { refreshes++ })

        // Über den ganzen Inhalt wischen: swipeDown() bleibt in den Grenzen des
        // Knotens, und eine Textzeile ist kürzer als die Auslöseschwelle (80 dp).
        composeRule.onRoot().performTouchInput { swipeDown() }

        assertEquals(1, refreshes)
    }

    /** Die leere Tafel ist nur ziehbar, wenn sie scrollt – deshalb eigener Test. */
    @Test
    fun swipingDownOnAnEmptyBoardRefreshes() {
        var refreshes = 0
        show(DeparturesUiState.Content.Success(emptyList(), cachedAt = cachedAt), onRefresh = { refreshes++ })

        composeRule.onRoot().performTouchInput { swipeDown() }

        assertEquals(1, refreshes)
    }
}
