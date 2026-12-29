package com.eva.departure.ui.departures

import com.eva.departure.domain.DataError
import com.eva.departure.domain.Departure
import com.eva.departure.domain.DepartureRepository
import com.eva.departure.domain.DepartureResult
import com.eva.departure.domain.FavoritesRepository
import com.eva.departure.domain.Station
import com.eva.departure.domain.LocationProvider
import com.eva.departure.domain.LocationResult
import com.eva.departure.domain.NearbyStation
import com.eva.departure.domain.StationRepository
import com.eva.departure.domain.StationResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Instant

/** Deckt den Weg Standort -> nächste Haltestelle -> Abfahrten ab. */
@OptIn(ExperimentalCoroutinesApi::class)
class DeparturesViewModelLocationTest {

    private val departureRepository: DepartureRepository = mockk()
    private val stationRepository: StationRepository = mockk()
    private val favoritesRepository: FavoritesRepository = mockk()
    private val locationProvider: LocationProvider = mockk()

    private val departure = Departure(
        id = "1",
        line = "Tram 9",
        destination = "Wabern",
        scheduledDeparture = Instant.ofEpochSecond(1797694920),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { favoritesRepository.observeFavorites() } returns MutableStateFlow(emptyList<Station>())
        // Startladen beim init des ViewModels.
        coEvery { departureRepository.getDepartures(DEFAULT_STATION) } returns
            DepartureResult.Success(TEST_STATION, emptyList())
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
    fun loadsDeparturesOfTheNearestStation() = runTest {
        coEvery { locationProvider.currentLocation() } returns
            LocationResult.Success(latitude = 46.947, longitude = 7.444)
        coEvery { stationRepository.findNearestStation(46.947, 7.444) } returns
            StationResult.Success(
                NearbyStation(id = "8590048", name = "Bern, Bundesplatz", distanceMeters = 8),
            )
        coEvery { departureRepository.getDepartures("Bern, Bundesplatz") } returns
            DepartureResult.Success(Station("8590048", "Bern, Bundesplatz"), listOf(departure))

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.useCurrentLocation()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        // Die Suchleiste zeigt die gefundene Haltestelle.
        assertEquals("Bern, Bundesplatz", state.station)
        assertNull(state.locationProblem)
        assertFalse(state.isLocating)
        assertEquals(
            DeparturesUiState.Content.Success(listOf(departure)),
            state.content,
        )
    }

    @Test
    fun reportsPermissionDeniedAndKeepsPreviousStation() = runTest {
        coEvery { locationProvider.currentLocation() } returns LocationResult.PermissionDenied

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.useCurrentLocation()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(LocationProblem.PermissionDenied, state.locationProblem)
        assertFalse(state.isLocating)
        // Die bisherige Tafel bleibt stehen - kein leerer Screen.
        assertEquals(DEFAULT_STATION, state.station)
    }

    @Test
    fun reportsMissingFixAsNoLocation() = runTest {
        coEvery { locationProvider.currentLocation() } returns LocationResult.Unavailable

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.useCurrentLocation()
        advanceUntilIdle()

        assertEquals(LocationProblem.NoLocation, viewModel.uiState.value.locationProblem)
    }

    @Test
    fun reportsWhenNoStationIsNearby() = runTest {
        coEvery { locationProvider.currentLocation() } returns
            LocationResult.Success(latitude = 37.422, longitude = -122.084)
        coEvery { stationRepository.findNearestStation(any(), any()) } returns
            StationResult.Failure(DataError.NotFound)

        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.useCurrentLocation()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(
            LocationProblem.NoStationFound(DataError.NotFound),
            state.locationProblem,
        )
        assertFalse(state.isLocating)
    }

    @Test
    fun dismissClearsTheProblem() = runTest {
        coEvery { locationProvider.currentLocation() } returns LocationResult.PermissionDenied

        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.useCurrentLocation()
        advanceUntilIdle()

        viewModel.dismissLocationProblem()

        assertNull(viewModel.uiState.value.locationProblem)
    }
}
