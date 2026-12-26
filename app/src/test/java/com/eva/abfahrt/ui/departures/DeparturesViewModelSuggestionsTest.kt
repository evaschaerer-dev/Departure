package com.eva.abfahrt.ui.departures

import com.eva.abfahrt.domain.DataError
import com.eva.abfahrt.domain.DepartureRepository
import com.eva.abfahrt.domain.DepartureResult
import com.eva.abfahrt.domain.FavoritesRepository
import com.eva.abfahrt.domain.Station
import com.eva.abfahrt.domain.LocationProvider
import com.eva.abfahrt.domain.StationRepository
import com.eva.abfahrt.domain.StationSuggestion
import com.eva.abfahrt.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Vorschläge während der Eingabe: debounce, Abbruch veralteter Anfragen und
 * Schliessen der Liste.
 *
 * Die Zeit ist virtuell: `advanceTimeBy(300)` dauert keine 300 ms, sondern
 * spult die Uhr des Test-Dispatchers vor. Damit lässt sich exakt prüfen, was
 * vor und nach Ablauf des debounce passiert.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelSuggestionsTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val bern = StationSuggestion(id = "8507000", name = "Bern")
    private val bernBahnhof = StationSuggestion(id = "8576646", name = "Bern, Bahnhof")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Success(TEST_STATION, emptyList())
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Success(listOf(bern, bernBahnhof))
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
    fun showsSuggestionsOnlyAfterDebounce() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Ber")
        advanceTimeBy(299)

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
        coVerify(exactly = 0) { stationRepository.searchStations(any()) }

        advanceTimeBy(2)

        assertEquals(listOf(bern, bernBahnhof), viewModel.uiState.value.suggestions)
    }

    @Test
    fun onlyTheLastQueryWithinTheDebounceIsSearched() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Be")
        advanceTimeBy(100)
        viewModel.onQueryChange("Ber")
        advanceTimeBy(100)
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        coVerify(exactly = 0) { stationRepository.searchStations("Be") }
        coVerify(exactly = 0) { stationRepository.searchStations("Ber") }
        coVerify(exactly = 1) { stationRepository.searchStations("Bern") }
    }

    @Test
    fun trailingSpacesDoNotTriggerASecondSearch() = runTest {
        val viewModel = viewModel()

        viewModel.onQueryChange("Bern")
        advanceUntilIdle()
        viewModel.onQueryChange("Bern ")
        advanceUntilIdle()

        coVerify(exactly = 1) { stationRepository.searchStations(any()) }
    }

    @Test
    fun shortQueryClearsSuggestionsWithoutRequest() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        viewModel.onQueryChange("B")
        advanceUntilIdle()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
        coVerify(exactly = 0) { stationRepository.searchStations("B") }
    }

    @Test
    fun failedSearchShowsNoSuggestions() = runTest {
        coEvery { stationRepository.searchStations(any()) } returns
            SuggestionsResult.Failure(DataError.Network)
        val viewModel = viewModel()

        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
    }

    @Test
    fun clickingASuggestionLoadsItAndClosesTheList() = runTest {
        coEvery { departureRepository.getDepartures("Bern, Bahnhof") } returns
            DepartureResult.Success(Station(bernBahnhof.id, bernBahnhof.name), emptyList())
        val viewModel = viewModel()
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        viewModel.onSuggestionClick(bernBahnhof)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Bern, Bahnhof", state.query)
        assertEquals("Bern, Bahnhof", state.station)
        assertEquals(emptyList<StationSuggestion>(), state.suggestions)
        coVerify(exactly = 1) { departureRepository.getDepartures("Bern, Bahnhof") }
        // Der gesetzte Name darf keine neue Suche auslösen.
        coVerify(exactly = 0) { stationRepository.searchStations("Bern, Bahnhof") }
    }

    @Test
    fun searchStillRunningDoesNotReopenTheListAfterAClick() = runTest {
        // Anfrage dauert 100 ms – kürzer als der debounce.
        coEvery { stationRepository.searchStations("Bern") } coAnswers {
            delay(100)
            SuggestionsResult.Success(listOf(bern, bernBahnhof))
        }
        val viewModel = viewModel()

        viewModel.onQueryChange("Bern")
        advanceTimeBy(301) // debounce vorbei, Anfrage läuft
        viewModel.onSuggestionClick(bern)
        advanceTimeBy(150) // Anfrage wäre jetzt fertig
        runCurrent()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
    }

    @Test
    fun onSearchClosesTheList() = runTest {
        val viewModel = viewModel()
        viewModel.onQueryChange("Bern")
        advanceUntilIdle()

        viewModel.onSearch()
        advanceUntilIdle()

        assertEquals(emptyList<StationSuggestion>(), viewModel.uiState.value.suggestions)
    }
}
