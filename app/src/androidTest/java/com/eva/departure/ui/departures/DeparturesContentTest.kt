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
 * UI test of the stateless [DeparturesContent]: what does the board show when
 * it comes live or from the cache?
 *
 * The expected texts come from the resources instead of literals – so the
 * test runs in any device language.
 */
@RunWith(AndroidJUnit4::class)
class DeparturesContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val cachedAt = Instant.parse("2026-12-26T07:55:00Z")

    /** As in the app: HH:mm in the device's time zone. */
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
        // The hint must not push the board away.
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

        // Swipe over the whole content: swipeDown() stays within the node's
        // bounds, and a text line is shorter than the trigger threshold (80 dp).
        composeRule.onRoot().performTouchInput { swipeDown() }

        assertEquals(1, refreshes)
    }

    /** The empty board can only be pulled if it scrolls – hence a separate test. */
    @Test
    fun swipingDownOnAnEmptyBoardRefreshes() {
        var refreshes = 0
        show(DeparturesUiState.Content.Success(emptyList(), cachedAt = cachedAt), onRefresh = { refreshes++ })

        composeRule.onRoot().performTouchInput { swipeDown() }

        assertEquals(1, refreshes)
    }
}
