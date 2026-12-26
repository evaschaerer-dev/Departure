package com.eva.abfahrt.ui.departures

import app.cash.turbine.test
import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.Departure
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.DepartureResult
import com.eva.abfahrt.domain.FavoritesRepository
import com.eva.abfahrt.domain.Station
import com.eva.abfahrt.domain.LocationProvider
import com.eva.abfahrt.domain.StationRepository
import com.eva.abfahrt.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant

// setMain/resetMain sind als experimentell markiert, aber der offizielle Weg,
// Dispatchers.Main im JVM-Test zu ersetzen.
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val departure = Departure(
        id = "015458",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        // Jede Eingabe ab 2 Zeichen sucht nach Vorschlägen. Die sind hier
        // nicht Thema (siehe DeparturesViewModelSuggestionsTest), der strikte
        // Mock braucht aber eine Antwort.
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = DeparturesViewModel(
        departureRepository = departureRepository,
        stationRepository = stationRepository,
        favoritesRepository = favoritesRepository,
        locationProvider = locationProvider,
    )

    @Test
    fun loadsDefaultStationOnStart() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(departure))

        viewModel().uiState.test {
            assertEquals(DeparturesUiState.Content.Loading, awaitItem().content)

            val loaded = awaitItem()
            assertEquals(DEFAULT_STATION, loaded.station)
            assertEquals(
                DeparturesUiState.Content.Success(listOf(departure)),
                loaded.content,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emitsErrorWhenRepositoryFails() = runTest {
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Failure(DataError.Network)

        viewModel().uiState.test {
            assertEquals(DeparturesUiState.Content.Loading, awaitItem().content)
            assertEquals(
                DeparturesUiState.Content.Error(DataError.Network),
                awaitItem().content,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onQueryChangeDoesNotTriggerALoad() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, emptyList())

        val viewModel = viewModel()

        viewModel.uiState.test {
            skipItems(1) // Loading
            awaitItem() // Ergebnis des Starts

            viewModel.onQueryChange("Thu")

            val afterTyping = awaitItem()
            assertEquals("Thu", afterTyping.query)
            // Tippen aendert die geladene Haltestelle nicht.
            assertEquals(DEFAULT_STATION, afterTyping.station)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onSearchLoadsTheTrimmedQuery() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, emptyList())
        coEvery { departureRepository.getDepartures("Thun") } returns
            DepartureResult.Success(Station("8507100", "Thun"), listOf(departure))

        val viewModel = viewModel()
        advanceUntilIdle() // Start-Ladevorgang abschliessen

        viewModel.onQueryChange("  Thun  ")
        viewModel.onSearch()
        advanceUntilIdle()

        // Hier interessiert nur der Endzustand, nicht die Abfolge - deshalb
        // advanceUntilIdle() statt Turbine: alle Coroutinen zu Ende laufen
        // lassen und dann den aktuellen Wert pruefen.
        val state = viewModel.uiState.value
        assertEquals("  Thun  ", state.query)
        assertEquals("Thun", state.station)
        assertEquals(
            DeparturesUiState.Content.Success(listOf(departure)),
            state.content,
        )
    }

    @Test
    fun passesCachedAtFromRepositoryToContent() = runTest {
        val cachedAt = Instant.parse("2026-12-26T07:55:00Z")
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(departure), cachedAt = cachedAt)

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(
            DeparturesUiState.Content.Success(listOf(departure), cachedAt = cachedAt),
            viewModel.uiState.value.content,
        )
    }
}
