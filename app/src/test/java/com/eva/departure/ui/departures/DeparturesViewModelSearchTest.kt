package com.eva.departure.ui.departures

import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.Station
import com.eva.departure.domain.StationRepository
import com.eva.departure.ui.search.StationSelection
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Before
import org.junit.Test

/** The board loads whatever was chosen in the search screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelSearchTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()
    private val stationSelection = StationSelection()

    private val thun = Station(id = "8507100", name = "Thun")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        coEvery { departureRepository.getDepartures(any()) } returns
            DepartureResult.Success(TEST_STATION, emptyList())
        coEvery { departureRepository.getDepartures("Thun") } returns
            DepartureResult.Success(thun, emptyList())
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
        stationSelection = stationSelection,
    )

    @Test
    fun loadsTheStationChosenInTheSearch() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        stationSelection.select("Thun")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Thun", state.station)
        assertEquals(thun, state.currentStation)
        coVerify(exactly = 1) { departureRepository.getDepartures("Thun") }
    }

    @Test
    fun choosingTheSameStationAgainReloadsIt() = runTest {
        viewModel()
        advanceUntilIdle()

        stationSelection.select("Thun")
        advanceUntilIdle()
        stationSelection.select("Thun")
        advanceUntilIdle()

        coVerify(exactly = 2) { departureRepository.getDepartures("Thun") }
    }
}
