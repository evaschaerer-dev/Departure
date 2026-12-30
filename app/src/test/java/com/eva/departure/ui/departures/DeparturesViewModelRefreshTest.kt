package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.Station
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.SuggestionsResult
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

/**
 * Pull-to-refresh. The repository's responses are held back here via a
 * [CompletableDeferred]: that way the state *during* loading can be checked
 * without depending on the exact order of emissions.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelRefreshTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val oldDeparture = Departure(
        id = "1",
        line = "S 4",
        destination = "Thun",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
    )
    private val newDeparture = Departure(
        id = "2",
        line = "IC 8",
        destination = "Brig",
        scheduledDeparture = Instant.ofEpochSecond(1797695400),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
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
    fun refreshKeepsTheBoardVisibleUntilNewDataArrives() = runTest {
        val refreshed = CompletableDeferred<DepartureResult>()
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(oldDeparture))

        val viewModel = viewModel()
        advanceUntilIdle()

        coEvery { departureRepository.getDepartures(any()) } coAnswers { refreshed.await() }
        viewModel.onRefresh()
        advanceUntilIdle()

        // While loading: indicator on, old board and star stay.
        val during = viewModel.uiState.value
        assertTrue(during.isRefreshing)
        assertEquals(DeparturesUiState.Content.Success(listOf(oldDeparture)), during.content)
        assertEquals(TEST_STATION, during.currentStation)

        refreshed.complete(DepartureResult.Success(TEST_STATION, listOf(newDeparture)))
        advanceUntilIdle()

        val after = viewModel.uiState.value
        assertFalse(after.isRefreshing)
        assertEquals(DeparturesUiState.Content.Success(listOf(newDeparture)), after.content)
    }

    @Test
    fun refreshAfterAnErrorLoadsTheStationAgain() = runTest {
        // After an error there is no currentStation – pulling should still
        // reload the last chosen stop.
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Failure(DataError.Network)

        val viewModel = viewModel()
        advanceUntilIdle()

        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(newDeparture))
        viewModel.onRefresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals(DeparturesUiState.Content.Success(listOf(newDeparture)), state.content)
    }

    @Test
    fun switchingStationDuringRefreshStopsTheIndicator() = runTest {
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, listOf(oldDeparture))
        val viewModel = viewModel()
        advanceUntilIdle()

        // The refresh never returns – it is cancelled by the switch.
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } coAnswers {
            CompletableDeferred<DepartureResult>().await()
        }
        coEvery { departureRepository.getDepartures("Thun") } returns
            DepartureResult.Success(Station("8507100", "Thun"), listOf(newDeparture))

        viewModel.onRefresh()
        advanceUntilIdle()
        // A favorite loads the same way as a choice in the search screen.
        viewModel.onFavoriteClick(Station("8507100", "Thun"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals("Thun", state.station)
        assertEquals(DeparturesUiState.Content.Success(listOf(newDeparture)), state.content)
    }
}
